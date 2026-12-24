package org.ae2ts.ae2ts;

import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TickerStateClientChecks {
    private static boolean opened,done;private static long deadline;
    private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.tickerStateChecks"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!opened&&mc.screen!=null&&mc.getOverlay()==null){opened=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(opened&&System.nanoTime()>deadline)throw new AssertionError("Client timeout");
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            var level=mc.level;var pos=new BlockPos(2000000,100,2000000);
            var chunk=new LevelChunk(level,new ChunkPos(pos));var state=Blocks.CAMPFIRE.defaultBlockState();
            chunk.setBlockState(pos,state,false);var campfire=new CampfireBlockEntity(pos,state);campfire.setLevel(level);
            check(chunk.getBlockState(pos).is(Blocks.CAMPFIRE)&&level.getBlockState(pos).is(Blocks.VOID_AIR),"Detached local chunk has campfire while world lookup returns void air (reported mismatch)");
            boolean reproduced=false;
            for(int i=0;i<500&&!reproduced;i++)try{CampfireBlockEntity.particleTick(level,pos,level.getBlockState(pos),campfire);}catch(IllegalArgumentException ex){reproduced=ex.getMessage().contains("facing");}
            check(reproduced,"Old world-lookup argument reproduces exact campfire facing exception");
            var create=LevelChunk.class.getDeclaredMethod("createTicker",BlockEntity.class,BlockEntityTicker.class);create.setAccessible(true);
            int[] calls={0};
            BlockEntityTicker<CampfireBlockEntity> ticker=(l,p,s,be)->{
                check(s==state,"Actual bound ticker preserves native validated state");
                CampfireBlockEntity.particleTick(l,p,s,be);calls[0]++;
            };
            var bound=(TickingBlockEntity)create.invoke(chunk,campfire,ticker);
            for(int i=0;i<500;i++)bound.tick();
            check(calls[0]==500,"500 real transformed bound client ticks complete without crashing");
            chunk.setBlockState(pos,Blocks.AIR.defaultBlockState(),false);bound.tick();
            check(calls[0]==500,"Native invalid-state validation still skips removed campfire");
            done=true;Files.writeString(Path.of("ticker-state-results.txt"),"PASSED\n"+report);mc.stop();
        }catch(Throwable ex){done=true;ex.printStackTrace();Files.writeString(Path.of("ticker-state-results.txt"),"FAILED "+ex+"\n"+report);mc.stop();}
    }
}
