package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VectorSharedFaceClientSmoke {
    static final BlockPos A=new BlockPos(200,180,200),B=A.offset(0,0,4),TARGET=A.offset(4,0,2);
    static boolean started,done;static int stage,frames;static long deadline;static CompletableFuture<Void> work;
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    static void mode(VectorConnections links,boolean input,boolean output){
        while(links.settings(1).inputEnabled()!=input)links.cyclePortMode(1,false);
        while(links.settings(1).outputEnabled()!=output)links.cyclePortMode(1,true);
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.sharedFaceSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"timeout stage="+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<12)return;frames=0;
            if(stage==0){mc.setScreen(null);server(p->{
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();
                p.connection.teleport(207,184,208,140,28);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
                var l=p.serverLevel();l.setDayTime(6000);
                for(int x=-2;x<=8;x++)for(int z=-2;z<=8;z++)for(int y=-1;y<=4;y++)l.setBlock(A.offset(x,y,z),(y==-1?Blocks.GRASS_BLOCK:Blocks.AIR).defaultBlockState(),3);
                for(var pos:java.util.List.of(A,B)){l.setBlock(pos,TimeTechInterfaceRegistration.TIME_BLOCK.get().defaultBlockState(),3);var c=((TimeTechInterfaceBlockEntity)l.getBlockEntity(pos)).vectorConnections();check(c.connect(c.reserve(Direction.EAST),TARGET,Direction.SOUTH),"Connect shared face");}
                l.setBlock(TARGET,Blocks.STONE.defaultBlockState(),3);
                mode(((TimeTechInterfaceBlockEntity)l.getBlockEntity(A)).vectorConnections(),true,false);
                mode(((TimeTechInterfaceBlockEntity)l.getBlockEntity(B)).vectorConnections(),false,true);
            });stage++;return;}
            if(!(mc.level.getBlockEntity(A) instanceof TimeTechInterfaceBlockEntity a)||!(mc.level.getBlockEntity(B) instanceof TimeTechInterfaceBlockEntity b)||a.vectorConnections().lines().isEmpty()||b.vectorConnections().lines().isEmpty())return;
            var field=VectorTargetFaceRenderer.class.getDeclaredField("faces");field.setAccessible(true);var faces=(java.util.Map<?,?>)field.get(null);
            if(faces.isEmpty())return;check(faces.size()==1,"Shared target rendered once");
            var draw=faces.values().iterator().next();var method=draw.getClass().getDeclaredMethod("directions");method.setAccessible(true);int directions=(int)method.invoke(draw);
            int expected=stage==1?3:stage==2?1:stage==3?2:0;
            check(directions==expected,"Merged directions "+directions+" expected "+expected);
            mc.options.hideGui=true;
            try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("shared-face-stage-"+stage+".png"));}
            if(stage==1){server(p->mode(((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(B)).vectorConnections(),true,false));stage++;return;}
            if(stage==2){server(p->{mode(((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(A)).vectorConnections(),false,true);mode(((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(B)).vectorConnections(),false,true);});stage++;return;}
            Files.writeString(Path.of("shared-face-results.txt"),"PASSED: two interfaces share one target face; mixed I/O draws one blue-white frame; two inputs draw once; two outputs draw once; live mode synchronization and real world screenshots.");done=true;mc.stop();
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("shared-face-results.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
