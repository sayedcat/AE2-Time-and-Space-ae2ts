package org.ae2ts.ae2ts;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.concurrent.CompletableFuture;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ChunkUnloadRetryGameTests {
    @GameTest(template="empty",batch="unload_retry",timeoutTicks=100)
    @SuppressWarnings("unchecked")
    public static void completedFutureWithGenerationReferenceDefersThenSaves(GameTestHelper h)throws Exception {
        var level=h.getLevel();var map=level.getChunkSource().chunkMap;var pos=new ChunkPos(12000,13000);
        var chunk=new LevelChunk(level,pos);chunk.setBlockState(new BlockPos(pos.getMinBlockX()+1,70,pos.getMinBlockZ()+1),Blocks.DIAMOND_BLOCK.defaultBlockState(),false);chunk.setUnsaved(true);
        var holder=new ChunkHolder(pos,45,level,level.getChunkSource().getLightEngine(),(p,old,n,change)->{},(p,b)->List.of()){
            @Override public ChunkAccess getLatestChunk(){return chunk;}
        };
        var pendingField=ChunkMap.class.getDeclaredField("pendingUnloads");pendingField.setAccessible(true);var pending=(Long2ObjectMap<ChunkHolder>)pendingField.get(map);pending.put(pos.toLong(),holder);
        var schedule=ChunkMap.class.getDeclaredMethod("scheduleUnload",long.class,ChunkHolder.class);schedule.setAccessible(true);
        var process=ChunkMap.class.getDeclaredMethod("processUnloads",BooleanSupplier.class);process.setAccessible(true);
        var queueField=ChunkMap.class.getDeclaredField("unloadQueue");queueField.setAccessible(true);var queue=(Queue<Runnable>)queueField.get(map);
        holder.increaseGenerationRefCount();h.assertTrue(holder.getSaveSyncFuture().isDone()&&!holder.isReadyForSaving(),"Exact busy-loop preconditions");
        long start=System.nanoTime();schedule.invoke(map,pos.toLong(),holder);process.invoke(map,(BooleanSupplier)()->true);
        h.assertTrue(System.nanoTime()-start<1_000_000_000L,"Shutdown-style unlimited queue drain returns instead of requeuing forever");
        h.assertTrue(pending.get(pos.toLong())==holder&&chunk.isUnsaved(),"Waiting chunk and dirty state remain authoritative");
        // A generation task can now release its reference on the server, after the drain returned.
        holder.decreaseGenerationRefCount();process.invoke(map,(BooleanSupplier)()->true);
        h.assertTrue(!pending.containsKey(pos.toLong()),"Ready holder runs native unload exactly once");
        h.assertTrue(!chunk.isUnsaved(),"Native chunk save consumed dirty state");
        var saved=map.read(pos).join();h.assertTrue(saved.isPresent()&&saved.get().getInt("xPos")==pos.x&&saved.get().contains("sections"),"Actual region IO retains native serialized chunk");
        process.invoke(map,(BooleanSupplier)()->true);h.assertTrue(!pending.containsKey(pos.toLong()),"Further passes cannot unload twice");
        h.succeed();
    }
}
