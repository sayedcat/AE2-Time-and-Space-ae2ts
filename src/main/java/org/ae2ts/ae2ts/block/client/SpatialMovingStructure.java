package org.ae2ts.ae2ts.block.client;

import java.util.*;
import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.spatial.SpatialStructure;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SpatialMovingStructure {
    private record Active(AccessPortBlockEntity port,boolean meshReady){}
    private static ClientLevel level;
    private static final Map<BlockPos,Active> ACTIVE=new HashMap<>();
    private record Visibility(Long2ObjectMap<Block> shell,LongSet core,LongSet ports,LongSet sections){}
    private static final Visibility EMPTY=new Visibility(Long2ObjectMaps.emptyMap(),LongSets.emptySet(),LongSets.emptySet(),LongSets.emptySet());
    private static volatile Visibility visibility=EMPTY;
    private static final ArrayDeque<Long> DIRTY=new ArrayDeque<>();
    private static final Set<Long> QUEUED=new HashSet<>();
    @SubscribeEvent public static void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event){SpatialStructureRenderer.beginFrame();TimeCubeAnimationRenderer.beginFrame();}
    private static boolean visible(AccessPortBlockEntity port){return false;}
    private static void reset(ClientLevel next){level=next;ACTIVE.clear();visibility=EMPTY;DIRTY.clear();QUEUED.clear();}
    public static boolean showsPort(BlockPos pos){return visibility.ports.contains(pos.asLong());}
    public static boolean hides(BlockPos pos,BlockState state){
        var snapshot=visibility;
        if(!snapshot.sections.contains(SectionPos.asLong(pos)))return false;
        long key=pos.asLong();return snapshot.core.contains(key)||snapshot.shell.get(key)==state.getBlock();
    }
    public static void track(AccessPortBlockEntity port,boolean ready){
        var current=Minecraft.getInstance().level;if(current!=level)reset(current);
        if(port.getLevel()!=level)return;
        var old=ACTIVE.get(port.getBlockPos());
        if(visible(port)){
            if(old==null||old.port()!=port||old.meshReady()!=ready){ACTIVE.put(port.getBlockPos(),new Active(port,ready));rebuild();}
        }else if(ACTIVE.remove(port.getBlockPos())!=null)rebuild();
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();if(mc.level!=level){reset(mc.level);return;}if(level==null)return;
        if(ACTIVE.entrySet().removeIf(e->!level.hasChunkAt(e.getKey())||level.getBlockEntity(e.getKey())!=e.getValue().port()||!visible(e.getValue().port())))rebuild();
        for(int i=0;i<4&&!DIRTY.isEmpty();i++){
            long key=DIRTY.removeFirst();QUEUED.remove(key);var section=SectionPos.of(key);
            mc.levelRenderer.setSectionDirty(section.x(),section.y(),section.z());
        }
    }
    private static void rebuild(){
        var shells=new Long2ObjectOpenHashMap<Block>();var cores=new LongOpenHashSet();var ports=new LongOpenHashSet();var sections=new LongOpenHashSet();
        for(var active:ACTIVE.values()){
            var origin=active.port().getBlockPos();
            ports.add(origin.asLong());
            if(active.meshReady())for(var cell:SpatialStructure.cells())shells.put(origin.offset(cell.offset()).asLong(),cell.block());
            for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)if(Math.abs(x)+Math.abs(y)+Math.abs(z)>1)cores.add(origin.offset(x,y,z).asLong());
        }
        for(long key:shells.keySet())sections.add(SectionPos.asLong(BlockPos.of(key)));
        for(long key:cores)sections.add(SectionPos.asLong(BlockPos.of(key)));
        for(long key:ports)sections.add(SectionPos.asLong(BlockPos.of(key)));
        var old=visibility;visibility=new Visibility(Long2ObjectMaps.unmodifiable(shells),LongSets.unmodifiable(cores),LongSets.unmodifiable(ports),LongSets.unmodifiable(new LongOpenHashSet(sections)));
        sections.addAll(old.sections());for(long section:sections)if(QUEUED.add(section))DIRTY.addLast(section);
    }
    private SpatialMovingStructure(){}
}
