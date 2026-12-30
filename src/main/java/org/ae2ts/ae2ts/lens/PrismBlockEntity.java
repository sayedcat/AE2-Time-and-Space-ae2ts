package org.ae2ts.ae2ts.lens;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class PrismBlockEntity extends BlockEntity {
    private List<PrismSpectrum.Segment> beams=List.of();
    public PrismBlockEntity(BlockPos pos,BlockState state){super(LensRegistration.PRISM_ENTITY.get(),pos,state);}
    protected PrismBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    @Override public void onLoad(){super.onLoad();if(level!=null&&!level.isClientSide)SpectrumNetwork.add(level,worldPosition);}
    @Override public void setRemoved(){if(level!=null&&!level.isClientSide)SpectrumNetwork.remove(level,worldPosition);super.setRemoved();}
    @Override public void onChunkUnloaded(){if(level!=null&&!level.isClientSide)SpectrumNetwork.remove(level,worldPosition);super.onChunkUnloaded();}
    public void beams(List<PrismSpectrum.Segment> next){if(!beams.equals(next)){beams=List.copyOf(next);level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}}
    public List<PrismSpectrum.Segment> beams(){return beams;}
    public static void tick(Level level,BlockPos pos,BlockState state,PrismBlockEntity prism){
        if(level.getGameTime()%5!=0)return;
        SpectrumNetwork.update(level);
    }
    // Beam paths are transient and recomputed on load; only synchronization carries them.
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){
        var tag=super.getUpdateTag(registries);var list=new ListTag();
        for(var beam:beams){var t=new CompoundTag();put(t,"A",beam.from().subtract(Vec3.atLowerCornerOf(worldPosition)));put(t,"B",beam.to().subtract(Vec3.atLowerCornerOf(worldPosition)));t.putInt("Color",beam.color());t.putInt("Strength",beam.strength());list.add(t);}tag.put("Spectrum",list);return tag;
    }
    private static void put(CompoundTag t,String key,Vec3 p){var list=new ListTag();list.add(DoubleTag.valueOf(p.x));list.add(DoubleTag.valueOf(p.y));list.add(DoubleTag.valueOf(p.z));t.put(key,list);}
    private Vec3 point(CompoundTag t,String key){var a=t.getList(key,Tag.TAG_DOUBLE);return new Vec3(a.getDouble(0),a.getDouble(1),a.getDouble(2)).add(Vec3.atLowerCornerOf(worldPosition));}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);var list=new ArrayList<PrismSpectrum.Segment>();
        for(var raw:tag.getList("Spectrum",Tag.TAG_COMPOUND)){var t=(CompoundTag)raw;int color=t.getInt("Color"),strength=t.getInt("Strength");if(color>=0&&color<PrismSpectrum.COLORS.length&&strength>0)list.add(new PrismSpectrum.Segment(point(t,"A"),point(t,"B"),color,strength));}beams=List.copyOf(list);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}

