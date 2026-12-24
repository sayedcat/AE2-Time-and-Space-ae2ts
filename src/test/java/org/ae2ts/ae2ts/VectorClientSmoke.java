package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import Item.ModItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;

/** One disposable client run: actual right-click event, endpoint sync, prism rendering and reload. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VectorClientSmoke {
    private static final BlockPos ORIGIN = new BlockPos(0,180,0);
    private static boolean started, done;
    private static int stage, frames;
    private static long deadline;
    private static CompletableFuture<Void> work;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void server(java.util.function.Consumer<ServerPlayer> action) {
        work=new CompletableFuture<>();var mc=Minecraft.getInstance();var id=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable error){work.completeExceptionally(error);}});
    }
    private static void click(ServerPlayer p,BlockPos pos,Direction face,boolean shift) {
        p.setShiftKeyDown(shift);
        var result=p.gameMode.useItemOn(p,p.serverLevel(),p.getMainHandItem(),InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(),face,pos,false));
        check(result.consumesAction(),"Real right-click refused "+pos+" shift="+shift+" result="+result);
    }
    private static void prepare(ServerPlayer p) {
        var level=p.serverLevel();p.closeContainer();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);
        p.getAbilities().flying=true;p.onUpdateAbilities();
        p.connection.teleport(12,186,15,140,23);
        level.setDayTime(6000);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false,level.getServer());
        for(int x=-3;x<=10;x++)for(int z=-3;z<=9;z++)for(int y=-1;y<=5;y++)
            level.setBlock(ORIGIN.offset(x,y,z),(y==-1?Blocks.SMOOTH_STONE:Blocks.AIR).defaultBlockState(),3);
        var blocks=new TimeTechInterfaceBlock[]{TimeTechInterfaceRegistration.TIME_BLOCK.get(),
                TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(),TimeTechInterfaceRegistration.SURPASS_BLOCK.get()};
        p.setItemInHand(InteractionHand.MAIN_HAND,ModItem.VECTOR.get().getDefaultInstance());
        var target=ORIGIN.offset(7,0,3);level.setBlock(target,Blocks.BARREL.defaultBlockState(),3);
        var target2=ORIGIN.offset(7,0,7);level.setBlock(target2,Blocks.CHEST.defaultBlockState(),3);
        for(int i=0;i<3;i++) {
            var pos=ORIGIN.offset(0,0,i*3);level.setBlock(pos,blocks[i].defaultBlockState(),3);
            click(p,pos,Direction.EAST,true);click(p,target,Direction.WEST,true);
            var links=((TimeTechInterfaceBlockEntity)level.getBlockEntity(pos)).vectorConnections();
            check(links.get(1).connected()&&links.get(2)==null,"Actual click ends selection after one face pair");
            check(p.gameMode.useItemOn(p,level,p.getMainHandItem(),InteractionHand.MAIN_HAND,new BlockHitResult(pos.getCenter(),Direction.EAST,pos,false))==net.minecraft.world.InteractionResult.FAIL,"Occupied source face rejects actual click");
            if(i==0){click(p,pos,Direction.SOUTH,true);click(p,target2,Direction.WEST,true);check(links.get(2).connected()&&links.get(2).face()==Direction.SOUTH&&links.get(3)==null,"Second source face links independently");}
            click(p,pos,Direction.NORTH,true);int pending=links.ports().getLast().number();
            var cancel=p.gameMode.useItem(p,level,p.getMainHandItem(),InteractionHand.MAIN_HAND);
            check(cancel.consumesAction()&&links.get(pending)==null,"Real shift air removes only next unpaired endpoint");
        }
        check(p.containerMenu==p.inventoryMenu,"Tool never opens target menus");
        var firstLinks=((TimeTechInterfaceBlockEntity)level.getBlockEntity(ORIGIN)).vectorConnections();
        click(p,ORIGIN,Direction.UP,true);
        int pending=firstLinks.ports().getLast().number();
        click(p,ORIGIN.offset(0,0,3),Direction.UP,true);
        check(firstLinks.get(pending)==null&&firstLinks.ports().size()==2,"Click another interface ends continuous session without another link");
        p.setShiftKeyDown(false);
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.vectorSmoke"))return;
        if(Boolean.getBoolean("ae2ts.vectorModeSmoke")&&!VectorModeClientSmoke.completed())return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try {
            if(!started&&Boolean.getBoolean("ae2ts.vectorModeSmoke")&&mc.player!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;}
            if(!started&&mc.getOverlay()==null&&mc.screen!=null) {
                started=true;deadline=System.nanoTime()+180_000_000_000L;
                mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);
            }
            if(started)check(System.nanoTime()<deadline,"Client smoke timeout stage="+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen){mc.player.respawn();mc.setScreen(null);return;}
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<40)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(VectorClientSmoke::prepare);return;}
            mc.options.hideGui=true;
            var host=mc.level.getBlockEntity(ORIGIN);
            if(!(host instanceof TimeTechInterfaceBlockEntity first)||first.vectorConnections().lines().size()!=(stage==12?3:2))return;
            for(int i=0;i<3;i++) {
                var other=mc.level.getBlockEntity(ORIGIN.offset(0,0,i*3));
                if(!(other instanceof TimeTechInterfaceBlockEntity port)||port.vectorConnections().lines().isEmpty())return;
                check(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher.class!=null,"Dispatcher loaded");
                check(mc.getBlockEntityRenderDispatcher().getRenderer(port)!=null,"Connection renderer registered");
                check(!port.vectorConnections().faceMarks().isEmpty(),"Borderless face geometry synchronized");
                for(var mark:port.vectorConnections().faceMarks()){check(mark.surface().length==12,"Filled single quad without frame");check(!mark.position().equals(port.getBlockPos()),"Source never has input/output coverage");}
                for(var mark:port.vectorConnections().faceMarks())check(mark.blueFrame().length==48&&mark.whiteFrame().length==48,"Blue/white target frames synchronized");
                check(port.vectorConnections().get(1).target().equals(ORIGIN.offset(7,0,3)),"Live target sync");
            }
            if(stage==1) {
                for(var mark:first.vectorConnections().faceMarks())check(org.ae2ts.ae2ts.vector.VectorFaceGeometry.directions(mark,first.vectorConnections()::settings,first.vectorConnections()::hasVisibleTarget)==1,"Input-only blue face sync");
                try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-arrows-input.png"));}
                stage=2;server(p->{for(int i=0;i<3;i++){
                    var links=((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(ORIGIN.offset(0,0,i*3))).vectorConnections();
                    links.cycleMode(false);links.cycleMode(false);links.cycleMode(false);
                    links.cycleMode(true);links.cycleMode(true);links.cycleMode(true);links.cycleMode(true);
                    for(var port:links.ports())if(port.connected()){
                        while(links.settings(port).input()!=org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS)links.cyclePortMode(port.number(),false);
                        do{links.cyclePortMode(port.number(),true);}while(links.settings(port).output()!=org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH||!links.settings(port).outputEnabled());
                    }
                }});return;
            }
            if(stage==2){
                for(int i=0;i<3;i++){
                    var links=((TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(0,0,i*3))).vectorConnections();
                    if(!links.outputEnabled()||!links.inputEnabled())return;
                    check(links.inputMode()==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS&&links.outputMode()==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH,"Input items and output both synchronized");
                }
                check(first.vectorConnections().lines().getFirst().arrow(true)==first.vectorConnections().lines().getFirst().outputArrow(),"Output selects cached target arrow");
                for(var mark:first.vectorConnections().faceMarks())check(org.ae2ts.ae2ts.vector.VectorFaceGeometry.directions(mark,first.vectorConnections()::settings,first.vectorConnections()::hasVisibleTarget)==3,"Dual blue/white half-face sync");
                try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-independent-links.png"));}
                stage=3;server(p->{var links=((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(ORIGIN)).vectorConnections();links.cycleMode(false);for(var port:links.ports())while(links.settings(port).input()!=org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH)links.cyclePortMode(port.number(),false);});return;
            }
            if(stage==3){
                if(first.vectorConnections().inputMode()!=org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH)return;
                check(((TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(0,0,3))).vectorConnections().output(),"Independent input and output colors coexist");
                try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-arrows-mixed.png"));}
                stage=4;server(p->{
                    var port=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(ORIGIN);
                    var saved=port.saveWithFullMetadata(p.registryAccess());
                    p.serverLevel().removeBlockEntity(ORIGIN);
                    var restored=new TimeTechInterfaceBlockEntity(ORIGIN,port.getBlockState());
                    restored.loadWithComponents(saved,p.registryAccess());
                    p.serverLevel().setBlockEntity(restored);restored.markForClientUpdate();
                });return;
            }
            if(stage==4){
                check(first.vectorConnections().ports().size()==2,"Reload endpoint count");
                check(first.vectorConnections().inputEnabled()&&first.vectorConnections().outputEnabled()&&first.vectorConnections().inputMode()==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH&&first.vectorConnections().outputMode()==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH,"Reload preserves overlapping input/output both");
                stage=5;server(p->p.connection.teleport(5.5,181.5,6,-158,20));return;
            }
            if(stage==5){
                try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-soft-arrow-output.png"));}
                stage=6;server(p->p.connection.teleport(2.3,181.4,2.5,142,35));return;
            }
            if(stage==6){
                try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-soft-arrow-input.png"));}
                stage=7;server(p->{for(int i=0;i<3;i++){
                    var links=((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(ORIGIN.offset(0,0,i*3))).vectorConnections();
                    while(links.inputMode()!=org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT)links.cycleMode(false);
                    links.cycleMode(true);
                    for(var port:links.ports())if(port.connected()){
                        while(links.settings(port).inputEnabled())links.cyclePortMode(port.number(),false);
                        while(links.settings(port).outputEnabled())links.cyclePortMode(port.number(),true);
                    }
                }});return;
            }
            if(stage==7){for(int i=0;i<3;i++){
                var links=((TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(0,0,i*3))).vectorConnections();
                if(links.inputEnabled()||links.outputEnabled())return;
                check(!links.lines().isEmpty(),"Reject retains cached connections for resume");
                for(var mark:links.faceMarks())check(org.ae2ts.ae2ts.vector.VectorFaceGeometry.directions(mark,links::settings,links::hasVisibleTarget)==0,"Rejected mode hides surface");
            }
            try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-reject-no-lines.png"));}
            stage=8;server(p->{for(int i=0;i<3;i++){var links=((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(ORIGIN.offset(0,0,i*3))).vectorConnections();links.cycleMode(true);for(var port:links.ports())if(port.connected())while(!links.settings(port).outputEnabled())links.cyclePortMode(port.number(),true);}});return;
            }
            if(stage==8){for(int i=0;i<3;i++){
                var links=((TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(0,0,i*3))).vectorConnections();
                if(links.inputEnabled()||!links.outputEnabled())return;
                for(var mark:links.faceMarks())check(org.ae2ts.ae2ts.vector.VectorFaceGeometry.directions(mark,links::settings,links::hasVisibleTarget)==2,"Output-only white face sync");
            }
            try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-flat-white-output.png"));}
            stage=9;server(p->p.connection.teleport(2.5,182.2,2.5,135,45));return;
            }
            mc.options.hideGui=false;
            if(!(mc.hitResult instanceof BlockHitResult hit)||!hit.getBlockPos().equals(ORIGIN)||hit.getDirection()!=Direction.UP)return;
            if(frames<90)return;
            try(var scratch=new com.mojang.blaze3d.vertex.ByteBufferBuilder(4096)){
            var source=net.minecraft.client.renderer.MultiBufferSource.immediate(scratch);
            var preview=new net.neoforged.neoforge.client.event.RenderHighlightEvent.Block(mc.levelRenderer,mc.gameRenderer.getMainCamera(),hit,mc.getTimer(),new com.mojang.blaze3d.vertex.PoseStack(),source);
            org.ae2ts.ae2ts.vector.VectorSelectionHighlight.highlight(preview);
            check(preview.isCanceled()==(stage==10),"Only pending vector replaces native outline");
            if(stage==10){
                var main=mc.player.getMainHandItem();var off=mc.player.getOffhandItem();
                mc.player.setItemInHand(InteractionHand.MAIN_HAND,ModItem.VECTOR.get().getDefaultInstance());
                mc.player.setItemInHand(InteractionHand.OFF_HAND,main);
                var offPreview=new net.neoforged.neoforge.client.event.RenderHighlightEvent.Block(mc.levelRenderer,mc.gameRenderer.getMainCamera(),hit,mc.getTimer(),new com.mojang.blaze3d.vertex.PoseStack(),source);
                org.ae2ts.ae2ts.vector.VectorSelectionHighlight.highlight(offPreview);check(offPreview.isCanceled(),"Pending offhand works beside idle mainhand");
                mc.player.setItemInHand(InteractionHand.MAIN_HAND,main);mc.player.setItemInHand(InteractionHand.OFF_HAND,off);
            }
            var held=mc.player.getMainHandItem();mc.player.setItemInHand(InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
            var emptyPreview=new net.neoforged.neoforge.client.event.RenderHighlightEvent.Block(mc.levelRenderer,mc.gameRenderer.getMainCamera(),hit,mc.getTimer(),new com.mojang.blaze3d.vertex.PoseStack(),source);
            org.ae2ts.ae2ts.vector.VectorSelectionHighlight.highlight(emptyPreview);check(!emptyPreview.isCanceled(),"Empty hand keeps native outline");mc.player.setItemInHand(InteractionHand.MAIN_HAND,held);
            }
            try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("vector-hover-stage-"+stage+".png"));}
            if(stage==9){frames=0;stage=10;server(p->click(p,ORIGIN,Direction.UP,true));return;}
            if(stage==10){frames=0;stage=11;server(p->{p.setShiftKeyDown(true);org.ae2ts.ae2ts.vector.VectorItem.cancel(p,p.getMainHandItem());p.setShiftKeyDown(false);});return;}
            if(stage==11){frames=0;stage=12;server(p->{click(p,ORIGIN,Direction.UP,true);click(p,ORIGIN.offset(7,0,3),Direction.DOWN,true);p.setShiftKeyDown(false);});return;}
                Files.writeString(Path.of("vector-master-slave-result.txt"),"PASSED: three-interface interactions, source face ownership/shared target, sync/reload and target styles; idle vector keeps native outline; real source selection enables hover in main/offhand; cancel and successful connection restore idle native outline; empty hand retains native outline.");
            done=true;mc.stop();
        }catch(Throwable error){error.printStackTrace();Files.writeString(Path.of("vector-master-slave-result.txt"),"FAILED stage="+stage+" "+error);done=true;mc.stop();}
    }
}
