package org.ae2ts.ae2ts.lens;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class LensBlockEntity extends BlockEntity {
    @Override public void onLoad(){super.onLoad();org.ae2ts.ae2ts.dimension.CollapseLight.lens(level,worldPosition,true);}
    @Override public void onChunkUnloaded(){if(level!=null)org.ae2ts.ae2ts.dimension.CollapseLight.lens(level,worldPosition,false);super.onChunkUnloaded();}
    @Override public void setRemoved(){if(level!=null)org.ae2ts.ae2ts.dimension.CollapseLight.lens(level,worldPosition,false);super.setRemoved();}
    private final int[] powers=new int[6],lengths=new int[6];
    private final boolean[] relays=new boolean[6];
    public int power(Direction d){return powers[d.ordinal()];}
    public int length(Direction d){return lengths[d.ordinal()];}
    public boolean relay(Direction d){return relays[d.ordinal()];}
    private int length;
    private boolean relay;
    public LensBlockEntity(BlockPos p,BlockState s){super(LensRegistration.ENTITY.get(),p,s);}
    public int brightness(){return getBlockState().getValue(GravitationalLensBlock.LIGHT);}
    public int length(){return length;}
    public boolean relay(){return relay;}
    public static void tick(Level l,BlockPos p,BlockState s,LensBlockEntity lens){
        if(l.getGameTime()%5!=0)return;
        if(!s.canSurvive(l,p)){
            if(s.getValue(GravitationalLensBlock.MOUNTED)){
                net.minecraft.world.level.block.Block.popResource(l,p,new net.minecraft.world.item.ItemStack(s.getBlock().asItem()));
                l.setBlock(p,org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
            }else l.destroyBlock(p,true);
            return;
        }
        int input=0;boolean changed=false;
        for(var direction:Direction.values()){
            int power=LensBeam.emitted(l,p,direction),length=0;boolean relay=false;
            int index=direction.ordinal();
            for(int d=1;d<power;d++) {
                var q=p.relative(direction,d);
                if(!l.isInWorldBounds(q)||!l.hasChunkAt(q))break;
                var target=l.getBlockState(q);
                if(LensBeam.sameLens(s,target)) {
                    length=d;
                    relay=true;
                    break;
                }
                if(!LensBeam.pass(l,q,s)) {
                    if(l instanceof net.minecraft.server.level.ServerLevel server)
                        LuxSeedGrowth.illuminatedFace(server,p,s,direction,d,power);
                    break;
                }
                length=d;
                LensBeam.illuminate(l,q,LensBeam.lightAt(l,q));
                if(s.getValue(GravitationalLensBlock.MOUNTED)) {
                    var other=LensBeam.partner(q,s);
                    LensBeam.illuminate(l,other,LensBeam.lightAt(l,other));
                }
            }
            // Only the former tail needs cleanup. Re-evaluate crossing beams on
            // both columns, so losing one source cannot erase or over-light another.
            for(int d=length+1;d<=lens.lengths[index];d++) {
                var q=p.relative(direction,d);
                if(!l.isInWorldBounds(q)||!l.hasChunkAt(q))break;
                LensBeam.clearCell(l,q);
                if(s.getValue(GravitationalLensBlock.MOUNTED)) {
                    var other=LensBeam.partner(q,s);
                    if(l.hasChunkAt(other))LensBeam.clearCell(l,other);
                }
            }
            changed|=lens.powers[index]!=power||lens.lengths[index]!=length||lens.relays[index]!=relay;
            lens.powers[index]=power;lens.lengths[index]=length;lens.relays[index]=relay;
            input=Math.max(input,power);
        }
        input=Math.min(15,input);
        var primary=LensBeam.output(s);lens.length=lens.length(primary);lens.relay=lens.relay(primary);
        if(s.getValue(GravitationalLensBlock.LIGHT)!=input){l.setBlock(p,s.setValue(GravitationalLensBlock.LIGHT,input),3);changed=true;}
        if(changed){lens.setChanged();l.sendBlockUpdated(p,l.getBlockState(p),l.getBlockState(p),2);}
    }
    @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider r){super.saveAdditional(t,r);t.putInt("BeamLength",length);t.putBoolean("Relay",relay);t.putIntArray("Powers",powers);t.putIntArray("Lengths",lengths);int bits=0;for(int i=0;i<6;i++)if(relays[i])bits|=1<<i;t.putInt("Relays",bits);}
    @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider r){super.loadAdditional(t,r);length=Math.clamp(t.getInt("BeamLength"),0,LensBeam.RANGE);relay=t.getBoolean("Relay");var power=t.getIntArray("Powers");var len=t.getIntArray("Lengths");for(int i=0;i<6;i++){powers[i]=power.length==6?Math.clamp(power[i],0,LensBeam.INITIAL_STRENGTH):0;lengths[i]=len.length==6?Math.clamp(len[i],0,LensBeam.RANGE):0;relays[i]=(t.getInt("Relays")&(1<<i))!=0;}}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
