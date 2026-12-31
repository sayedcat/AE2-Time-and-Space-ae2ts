package org.ae2ts.ae2ts.lens;

import java.util.*;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.ae2ts.ae2ts.dimension.CollapseLight;

@EventBusSubscriber(modid="ae2ts")
public final class OpticalQueryCache {
    static final int LIMIT=16384;
    private static final Map<Level,Frame> FRAMES=Collections.synchronizedMap(new WeakHashMap<>());
    public static final class Frame {
        final boolean sun;
        boolean spectrumReady;
        final Long2ObjectOpenHashMap<List<PrismSpectrum.Hit>> white=new Long2ObjectOpenHashMap<>();
        final LongOpenHashSet chunks=new LongOpenHashSet();
        boolean allChunks;
        final Long2ObjectOpenHashMap<int[]> emitted=new Long2ObjectOpenHashMap<>();
        final Long2IntOpenHashMap light=new Long2IntOpenHashMap(),receivers=new Long2IntOpenHashMap();
        final Map<CollapseLight.Ray,Integer> blockers=new HashMap<>();
        Frame(Level level){sun=level.isDay();light.defaultReturnValue(-1);receivers.defaultReturnValue(-1);}
        public void watch(BlockPos p,int radius){
            if(allChunks)return;
            for(int x=(p.getX()-radius)>>4;x<=(p.getX()+radius)>>4;x++)for(int z=(p.getZ()-radius)>>4;z<=(p.getZ()+radius)>>4;z++)
                chunks.add(net.minecraft.world.level.ChunkPos.asLong(x,z));
            if(chunks.size()>4096){allChunks=true;chunks.clear();}
        }
        public int emitted(BlockPos p,Direction d,int budget){var powers=emitted.get(p.asLong());return powers==null?-1:powers[budget*6+d.ordinal()]-1;}
        public void emitted(BlockPos p,Direction d,int budget,int power){
            if(emitted.size()>=LIMIT)return;
            emitted.computeIfAbsent(p.asLong(),key->new int[(LensBeam.INITIAL_STRENGTH+1)*6])[budget*6+d.ordinal()]=power+1;
        }
        public int light(BlockPos p,boolean receiver){return (receiver?receivers:light).get(p.asLong());}
        public void light(BlockPos p,boolean receiver,int power){var values=receiver?receivers:light;if(values.size()<LIMIT)values.put(p.asLong(),power);}
        public Integer blocker(CollapseLight.Ray ray){return blockers.get(ray);}
        public void blocker(CollapseLight.Ray ray,int distance){if(blockers.size()<18)blockers.put(ray,distance);}
    }
    public static Frame frame(Level level){
        var frame=FRAMES.get(level);
        if(frame==null||frame.sun!=level.isDay()){
            frame=new Frame(level);FRAMES.put(level,frame);
        }
        return frame;
    }
    public static void invalidate(Level level){FRAMES.remove(level);}
    public static void invalidate(Level level,BlockPos p){
        var frame=FRAMES.get(level);
        if(frame!=null&&(frame.allChunks||frame.chunks.contains(net.minecraft.world.level.ChunkPos.asLong(p))))FRAMES.remove(level);
    }
    /** Optical light levels and private air markers do not alter optical geometry. */
    public static boolean equivalent(BlockState a,BlockState b){
        if(a==b)return true;
        if((a.isAir()||a.is(LensRegistration.LIGHT.get()))&&(b.isAir()||b.is(LensRegistration.LIGHT.get())))return true;
        return a.is(b.getBlock())&&(LensBeam.lens(a)||LensBeam.post(a))
                &&a.setValue(GravitationalLensBlock.LIGHT,0)==b.setValue(GravitationalLensBlock.LIGHT,0);
    }
    @SubscribeEvent public static void chunkLoad(ChunkEvent.Load event){if(event.getLevel() instanceof Level level)invalidate(level);}
    @SubscribeEvent public static void chunkUnload(ChunkEvent.Unload event){if(event.getLevel() instanceof Level level)invalidate(level);}
    private OpticalQueryCache(){}
}
