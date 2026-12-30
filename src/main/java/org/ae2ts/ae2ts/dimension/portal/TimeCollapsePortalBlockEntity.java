package org.ae2ts.ae2ts.dimension.portal;

import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;

public final class TimeCollapsePortalBlockEntity extends BlockEntity {
    public static final int FORMATION_TICKS = 160;
    public static final double RADIUS = 3.5;
    private int formationTicks;
    private boolean excited;
    public boolean isExcited(){return excited;}
    public void setExcited(boolean value){if(excited==value)return;excited=value;
        if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
    @Override public void onLoad(){super.onLoad();org.ae2ts.ae2ts.dimension.CollapseLight.field(level,worldPosition,true);}
    @Override public void onChunkUnloaded(){if(level!=null)org.ae2ts.ae2ts.dimension.CollapseLight.field(level,worldPosition,false);super.onChunkUnloaded();}
    @Override public void setRemoved(){if(level!=null)org.ae2ts.ae2ts.dimension.CollapseLight.field(level,worldPosition,false);super.setRemoved();}
    private final BitSet consumed = new BitSet();
    private boolean legacyLayout;
    public TimeCollapsePortalBlockEntity(BlockPos pos, BlockState state) {
        super(TimeCollapsePortalRegistration.ENTITY.get(), pos, state);
        consumed.set(TimeCollapsePortalStructure.CENTER_INDEX);
    }
    public int formationTicks() { return formationTicks; }
    public boolean isFormed() { return formationTicks >= FORMATION_TICKS; }
    public float growth(float partial) { float t=Math.min(1,(formationTicks+partial)/(float)FORMATION_TICKS); return t*t*(3-2*t); }
    public double radius(float partial) { return .08+(RADIUS-.08)*growth(partial); }
    public int consumedCount() { return consumed.cardinality(); }
    public boolean isConsumed(int index) { return consumed.get(index); }
    public static void tick(Level level, BlockPos pos, BlockState state, TimeCollapsePortalBlockEntity field) {
        if (level instanceof ServerLevel server) field.serverTick(server,pos);
        else if (!field.isFormed()) field.formationTicks++;
    }
    public AABB bounds() { Vec3 c=Vec3.atCenterOf(worldPosition); return new AABB(c,c).inflate(RADIUS); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { var tag=saveWithoutMetadata(registries);tag.putBoolean("Excited",excited);return tag; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    private void serverTick(ServerLevel level, BlockPos pos) {
        // Process closure before formation or player transfer, including when no destination is loaded.
        Vec3 center=Vec3.atCenterOf(pos);
        double currentRadius=radius(0);
        for(var item:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new AABB(center,center).inflate(currentRadius))) {
            if(!item.isAlive()||!item.getItem().is(appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.asItem())
                    ||item.getBoundingBox().distanceToSqr(center)>currentRadius*currentRadius)continue;
            if(level.removeBlock(pos,false)) {
                var drop=(org.ae2ts.ae2ts.entity.LargeDrop)item;
                drop.ae2ts$count(drop.ae2ts$count()-1);
                if(drop.ae2ts$count()==0)item.discard();
            }
            return;
        }
        if (!isFormed()) {
            var offsets = legacyLayout ? TimeCollapsePortalStructure.LEGACY_OFFSETS : TimeCollapsePortalStructure.OFFSETS;
            for (BlockPos offset : offsets) if (!level.hasChunkAt(pos.offset(offset))) return;
            formationTicks=Math.min(FORMATION_TICKS,formationTicks+1);
            double radius=radius(0);
            for (int i=0;i<offsets.size();i++) {
                if (consumed.get(i)) continue;
                BlockPos offset=offsets.get(i);
                if (Math.sqrt(offset.distSqr(BlockPos.ZERO))+.15>radius && formationTicks<FORMATION_TICKS) continue;
                BlockPos target=pos.offset(offset);
                if (!level.getBlockState(target).equals(TimeCollapsePortalStructure.expected(offset))) { level.removeBlock(pos,false); return; }
                level.removeBlock(target,false); consumed.set(i);
            }
            setChanged();
            if (formationTicks%4==0 || isFormed()) level.sendBlockUpdated(pos,getBlockState(),getBlockState(),2);
        }
        if (!isFormed()) return;
        ServerLevel destination=level.getServer().getLevel(TimeCollapseDimension.KEY); if (destination==null) return;
        AABB bounds=new AABB(center,center).inflate(RADIUS);
        for (ServerPlayer player:level.getEntitiesOfClass(ServerPlayer.class,bounds)) {
            if (player.isAlive()&&!player.isSpectator()&&!player.isPassenger()&&!player.isVehicle()&&!player.isOnPortalCooldown()
                    &&player.getBoundingBox().distanceToSqr(center)<=RADIUS*RADIUS) {
                player.teleportTo(destination,0,0,0,player.getYRot(),player.getXRot()); player.setDeltaMovement(Vec3.ZERO); player.fallDistance=0; player.setPortalCooldown();
            }
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag,registries); tag.putInt("FormationTicks",formationTicks); tag.putLongArray("Consumed",consumed.toLongArray());
        tag.putBoolean("KnotLayout", !legacyLayout);
    }
    @Override protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries); excited=tag.getBoolean("Excited"); formationTicks=Math.max(0,Math.min(FORMATION_TICKS,tag.getInt("FormationTicks"))); consumed.clear(); consumed.or(BitSet.valueOf(tag.getLongArray("Consumed"))); consumed.set(TimeCollapsePortalStructure.CENTER_INDEX);
        legacyLayout = tag.contains("Consumed") && !tag.getBoolean("KnotLayout");
    }
}

