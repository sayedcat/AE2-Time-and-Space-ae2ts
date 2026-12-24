package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class Java25ClientSmoke {
    static boolean started,done,closing;static long deadline;static CompletableFuture<Void> work;static int frames;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done)return;var mc=Minecraft.getInstance();
        try {
            if(closing){if(mc.screen instanceof TitleScreen&&mc.getSingleplayerServer()==null){Files.writeString(Path.of("java25-client-result.txt"),"PASSED: "+Runtime.version()+"; title, integrated world/player protected, client RNG unmarked, 120 rendered frames, normal world disconnect\n");done=true;mc.stop();}return;}
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("World timeout");
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null||mc.getSingleplayerServer()==null)return;
            if(work==null){work=CompletableFuture.runAsync(()->{
                if(Runtime.version().feature()!=25)throw new AssertionError("Wrong Java");
                var server=mc.getSingleplayerServer();var player=server.getPlayerList().getPlayers().getFirst();
                if(!Java25RandomGameTests.guarded(server.overworld().random)||!Java25RandomGameTests.guarded(player.getRandom()))throw new AssertionError("Server sources unguarded");
                for(int i=0;i<10000;i++){server.overworld().random.nextInt();player.getRandom().nextGaussian();}
            },mc.getSingleplayerServer());return;}
            if(!work.isDone())return;work.join();
            if(Java25RandomGameTests.guarded(mc.level.random)||Java25RandomGameTests.guarded(mc.player.getRandom()))throw new AssertionError("Client source incorrectly marked");
            mc.setScreen(null);if(++frames<120)return;
            closing=true;mc.level.disconnect();mc.disconnect(new TitleScreen());
        }catch(Throwable t){Files.writeString(Path.of("java25-client-result.txt"),"FAILED "+t);t.printStackTrace();done=true;mc.stop();}
    }
}
