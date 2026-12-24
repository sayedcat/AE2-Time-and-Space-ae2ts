package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.provider.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ProviderControlsClientSmoke {
    static final BlockPos POS=new BlockPos(150,100,150);
    static boolean started,done;static int stage,frames;static CompletableFuture<Void> work;static long deadline;
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    static void capture(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.providerControlsSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.guiScale().set(2);mc.options.hideGui=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<12)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);for(var c:FactoryStructure.cells())l.setBlock(c.at(POS,net.minecraft.core.Direction.NORTH),c.block().defaultBlockState(),3);p.connection.teleport(150,101,148,0,0);});stage=10;return;}
            if(stage==10){if(!(mc.level.getBlockEntity(POS.west()) instanceof ConjugatePatternProviderBlockEntity))return;server(p->{var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.serverLevel().getBlockEntity(POS.west());provider.openMenu(p,appeng.menu.locator.MenuLocators.forBlockEntity(provider));});stage=1;return;}
            if(stage>=1&&stage<=4){
                if(!(mc.screen instanceof MachineMarkedProviderScreen<?> screen))return;
                boolean formed=stage==1||stage==3;var menu=(ConjugatePatternProviderMenu)mc.player.containerMenu;
                check(menu.isStructureInlet()==formed,"Structure mode synchronized at stage "+stage);
                var mode=screen.children().stream().filter(c->c instanceof ConjugateProviderModeButton).map(c->(ConjugateProviderModeButton)c).findFirst().orElseThrow();
                check(mode.visible!=formed&&mode.active!=formed,"Mode button visibility and interaction at stage "+stage);
                var marker=menu.getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst();check(marker.isActive()!=formed,"Marker active at stage "+stage);check(!formed||marker.x<-1000,"Marker moved offscreen");
                capture("provider-controls-stage-"+stage);
                if(stage==1){server(p->{p.serverLevel().setBlock(POS.above(6),Blocks.AIR.defaultBlockState(),3);});stage++;return;}
                if(stage==2){server(p->{p.closeContainer();var l=p.serverLevel();l.setBlock(POS.above(6),ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);l.setBlock(POS.west(),ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(),3);});stage=20;return;}
                if(stage==3){server(p->p.serverLevel().setBlock(POS.above(6),Blocks.AIR.defaultBlockState(),3));stage++;return;}
                server(p->p.closeContainer());stage++;return;
            }
            if(stage==20){if(!(mc.level.getBlockEntity(POS.west()) instanceof ExtendedConjugatePatternProviderBlockEntity))return;server(p->{var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.serverLevel().getBlockEntity(POS.west());provider.openMenu(p,appeng.menu.locator.MenuLocators.forBlockEntity(provider));});stage=3;return;}
            if(stage==5){mc.setScreen(new net.minecraft.client.gui.screens.Screen(Component.empty()){
                final org.ae2ts.ae2ts.integration.jei.FactoryStructureWidget widget=new org.ae2ts.ae2ts.integration.jei.FactoryStructureWidget();
                @Override public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float pt){g.fill(0,0,width,height,0xff29354a);g.pose().pushPose();g.pose().translate(30,30,0);widget.drawWidget(g,0,0);g.pose().popPose();}
            });stage++;return;}
            capture("provider-controls-full-factory");Files.writeString(Path.of("provider-controls-result.txt"),"PASSED actual normal/extended server-client menus: formed hide mode and marker; live structural break restores both; default complete nucleus JEI rendered.");done=true;mc.stop();
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("provider-controls-result.txt"),"FAILED stage="+stage+" "+t);done=true;mc.stop();}
    }
}
