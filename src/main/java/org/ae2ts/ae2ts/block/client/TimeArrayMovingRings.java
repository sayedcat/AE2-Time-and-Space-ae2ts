package org.ae2ts.ae2ts.block.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.ArrayDeque;
import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint;
import org.ae2ts.ae2ts.block.TimeCoreAssembly;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeArrayMovingRings {
    private static ClientLevel level;
    private static final Map<BlockPos,AccessPortBlockEntity> ACTIVE=new HashMap<>();
    private record Visibility(Long2ObjectMap<BlockState> blocks,LongSet head,LongSet sections){}
    private static final Visibility EMPTY=new Visibility(Long2ObjectMaps.emptyMap(),LongSets.emptySet(),LongSets.emptySet());
    private static volatile Visibility visibility=EMPTY;
    private static final ArrayDeque<Long> DIRTY=new ArrayDeque<>();
    private static final Set<Long> DIRTY_SET=new HashSet<>();
    public static boolean upperRingY(int y){return y>=TimeCoreAssembly.CENTER_Y-1&&y<=TimeCoreAssembly.CENTER_Y+1;}
    public static boolean ringY(int y){return y>=13&&y<=15||upperRingY(y);}
    public static boolean hides(BlockPos pos,BlockState state){
        var snapshot=visibility;
        long section=SectionPos.asLong(SectionPos.blockToSectionCoord(pos.getX()),SectionPos.blockToSectionCoord(pos.getY()),SectionPos.blockToSectionCoord(pos.getZ()));
        if(!snapshot.sections.contains(section))return false;
        long key=pos.asLong();return snapshot.head.contains(key)||state.equals(snapshot.blocks.get(key));
    }
    public static void track(AccessPortBlockEntity port,boolean meshesReady){
        var mc=Minecraft.getInstance();
        if(mc.level!=level){level=mc.level;ACTIVE.clear();visibility=EMPTY;DIRTY.clear();DIRTY_SET.clear();}
        if(port.getLevel()!=level)return;
        boolean visible=meshesReady&&TimeCubeAnimationRenderer.visible(port);
        boolean known=ACTIVE.containsKey(port.getBlockPos());
        if(visible&&!known){ACTIVE.put(port.getBlockPos(),port);rebuild();}
        else if(!visible&&known){ACTIVE.remove(port.getBlockPos());rebuild();}
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.level!=level){level=mc.level;ACTIVE.clear();visibility=EMPTY;DIRTY.clear();DIRTY_SET.clear();return;}
        if(level==null)return;
        boolean changed=ACTIVE.entrySet().removeIf(e->!level.hasChunkAt(e.getKey())||level.getBlockEntity(e.getKey())!=e.getValue()||!TimeCubeAnimationRenderer.visible(e.getValue()));
        if(changed)rebuild();
        // Only exact changed sections need rebuilding; do not dirty their 26 neighbors.
        var renderer=mc.levelRenderer;
        for(int i=0;i<64&&!DIRTY.isEmpty();i++){
            long packed=DIRTY.removeFirst();DIRTY_SET.remove(packed);var section=SectionPos.of(packed);
            var center=section.origin().offset(8,8,8);
            // Public renderer path also reaches Sodium's rebuild scheduler. Bit 8 requests priority.
            renderer.blockChanged(level,center,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                    net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),8);
        }
    }
    private static void rebuild(){
        var next=new Long2ObjectOpenHashMap<BlockState>();
        for(var port:ACTIVE.values())for(var cell:TimeArrayV6Renderer.handCells()){
            var offset=RecursiveTimeEntropyBlueprint.orient(cell.offset(),port.getBlockState().getValue(org.ae2ts.ae2ts.block.AccessPortBlock.FACING));
            next.put(port.getBlockPos().offset(offset).asLong(),cell.block().defaultBlockState());
        }
        var heads=new LongOpenHashSet();
        var affected=new LongOpenHashSet(visibility.blocks.keySet());affected.addAll(next.keySet());
        var sections=new LongOpenHashSet();
        for(long packed:affected){var p=BlockPos.of(packed);sections.add(SectionPos.asLong(p));}
        var currentSections=new LongOpenHashSet();
        for(long packed:next.keySet())currentSections.add(SectionPos.asLong(BlockPos.of(packed)));
        visibility=new Visibility(Long2ObjectMaps.unmodifiable(next),LongSets.unmodifiable(heads),LongSets.unmodifiable(currentSections));
        for(long packed:sections)if(DIRTY_SET.add(packed))DIRTY.addLast(packed);
    }
    private TimeArrayMovingRings(){}
}
