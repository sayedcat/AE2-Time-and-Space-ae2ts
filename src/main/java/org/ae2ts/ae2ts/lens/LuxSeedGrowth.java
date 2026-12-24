package org.ae2ts.ae2ts.lens;

import java.util.*;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;

public final class LuxSeedGrowth extends SavedData {
    private final Map<Long,Long> last=new HashMap<>();
    private final Map<Long,Integer> work=new HashMap<>();
    private final Map<Long,Integer> stages=new HashMap<>();
    private static final Factory<LuxSeedGrowth> FACTORY=new Factory<>(LuxSeedGrowth::new,LuxSeedGrowth::load,null);
    public static LuxSeedGrowth get(ServerLevel l){return l.getDataStorage().computeIfAbsent(FACTORY,"ae2ts_lux_seeds");}
    private static int stage(ServerLevel level,BlockPos pos){
        var state=level.getBlockState(pos);
        if(state.is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()))return 1;
        return level.dimension().equals(TimeCollapseDimension.KEY)&&state.is(LuxMotherRockRegistration.SPARKLING.block().get())?2:0;
    }
    /** Called only at a live optical path's first blocking face. Ambient light never calls this. */
    public static boolean illuminate(ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos))return false;
        int stage=stage(level,pos);if(stage==0)return false;
        get(level).advance(level,pos,stage);return true;
    }
    private void advance(ServerLevel level,BlockPos pos,int stage){
        long key=pos.asLong(),now=level.getGameTime(),previous=last.getOrDefault(key,now);
        if(stages.getOrDefault(key,0)!=stage){last.remove(key);work.remove(key);previous=now;stages.put(key,stage);}
        if(previous==now&&last.containsKey(key))return;
        // Interrupted/unloaded paths pause accumulated exposure; offline time adds none.
        int n=work.getOrDefault(key,0)+(now-previous==5?5:0);
        last.put(key,now);work.put(key,n);setDirty();
        if(n>=100){level.setBlock(pos,(stage==1?LuxMotherRockRegistration.SPARKLING.block().get():SpatialCrystalRegistration.MOTHER_ROCK.get()).defaultBlockState(),3);last.remove(key);work.remove(key);stages.remove(key);}
    }
    public static boolean illuminatedFace(ServerLevel level,BlockPos lens,net.minecraft.world.level.block.state.BlockState state,Direction direction,int distance,int power){
        if(power<=distance||distance<1)return false;
        var target=lens.relative(direction,distance);if(!level.hasChunkAt(target))return false;
        boolean hit=false;
        hit=illuminate(level,target);
        if(state.getValue(GravitationalLensBlock.MOUNTED)){
            var other=LensBeam.partner(target,state);
            hit=illuminate(level,other)||hit;
        }
        return hit;
    }
    private static LuxSeedGrowth load(CompoundTag tag,HolderLookup.Provider r){var data=new LuxSeedGrowth();for(var raw:tag.getList("Seeds",Tag.TAG_COMPOUND)){var t=(CompoundTag)raw;int stage=t.getInt("Stage");if(stage<1||stage>2)continue;long key=t.getLong("Pos");data.last.put(key,t.getLong("Last"));data.work.put(key,Math.clamp(t.getInt("Work"),0,100));data.stages.put(key,stage);}return data;}
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider r){var list=new ListTag();for(var e:last.entrySet()){var t=new CompoundTag();t.putLong("Pos",e.getKey());t.putLong("Last",e.getValue());t.putInt("Work",work.getOrDefault(e.getKey(),0));t.putInt("Stage",stages.getOrDefault(e.getKey(),0));list.add(t);}tag.put("Seeds",list);return tag;}
}
