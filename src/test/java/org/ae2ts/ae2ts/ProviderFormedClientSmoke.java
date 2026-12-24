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
public final class ProviderFormedClientSmoke {
    static final BlockPos POS=new BlockPos(150,100,150);
    static boolean started,done;static int stage,frames;static CompletableFuture<Void> work;static long deadline;
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    static void capture(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.providerFormedSmoke"))return;var mc=Minecraft.getInstance();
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
                var state=mc.level.getBlockState(POS.west());check(state.getValue(ConjugatePatternProviderBlock.SHELL)==(formed?1:0),"World shell state synchronized");
                var model=mc.getBlockRenderer().getBlockModel(state);check(model instanceof ProviderShellClient.ShellModel,"Wrapped model baked");
                var data=model.getModelData(mc.level,POS.west(),state,net.neoforged.neoforge.client.model.data.ModelData.EMPTY);
                var quads=model.getQuads(state,net.minecraft.core.Direction.NORTH,net.minecraft.util.RandomSource.create(42),data,net.minecraft.client.renderer.RenderType.solid());
                check(quads.size()==(formed?5:1),"Shell patches or unchanged original face");
                if(formed)check(quads.getFirst().getSprite().contents().name().getPath().contains("time_constraint_cube"),"Time shell atlas sprite");
                var mode=screen.children().stream().filter(c->c instanceof ConjugateProviderModeButton).map(c->(ConjugateProviderModeButton)c).findFirst().orElseThrow();
                check(mode.visible!=formed&&mode.active!=formed,"Mode button visibility and interaction at stage "+stage);
                var marker=menu.getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst();check(marker.isActive()!=formed,"Marker active at stage "+stage);check(!formed||marker.x<-1000,"Marker moved offscreen");
                capture("provider-formed-stage-"+stage);
                if(stage==1){server(p->{p.serverLevel().setBlock(POS.above(6),Blocks.AIR.defaultBlockState(),3);});stage++;return;}
                if(stage==2){server(p->{p.closeContainer();var l=p.serverLevel();l.setBlock(POS.above(6),ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);l.setBlock(POS.west(),ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(),3);});stage=20;return;}
                if(stage==3){server(p->p.serverLevel().setBlock(POS.above(6),Blocks.AIR.defaultBlockState(),3));stage++;return;}
                server(p->p.closeContainer());stage++;return;
            }
            if(stage==20){if(!(mc.level.getBlockEntity(POS.west()) instanceof ExtendedConjugatePatternProviderBlockEntity))return;server(p->{var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.serverLevel().getBlockEntity(POS.west());provider.openMenu(p,appeng.menu.locator.MenuLocators.forBlockEntity(provider));});stage=3;return;}
            if(stage==5){mc.setScreen(new ShellPreview());stage++;return;}
            capture("provider-formed-full-factory");Files.writeString(Path.of("provider-formed-result.txt"),"PASSED actual normal/extended server-client menus: formed hide mode and marker; live structural break restores both; default complete nucleus JEI rendered.");done=true;mc.stop();
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("provider-formed-result.txt"),"FAILED stage="+stage+" "+t);done=true;mc.stop();}
    }
    static final class ShellPreview extends net.minecraft.client.gui.screens.Screen {
        ShellPreview(){super(Component.empty());}
        @Override public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xff29354a);
            int col=0;
            for(int kind:new int[]{1,2})for(var block:new net.minecraft.world.level.block.Block[]{ConjugatePatternProviderRegistration.BLOCK.get(),ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get()}){
                var state=block.defaultBlockState().setValue(ConjugatePatternProviderBlock.SHELL,kind);var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
                var shell=ConjugatePatternProviderBlock.shell(state).defaultBlockState();
                var view=new net.minecraft.world.level.BlockGetter(){
                    public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){return p.equals(BlockPos.ZERO)?state:p.getY()==0?shell:Blocks.AIR.defaultBlockState();}
                    public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
                    public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}
                    public int getMinBuildHeight(){return -64;}public int getHeight(){return 384;}
                };
                var data=((ProviderShellClient.ShellModel)model).connections(view,BlockPos.ZERO,state,net.neoforged.neoforge.client.model.data.ModelData.EMPTY);
                check(data.get(ProviderShellClient.KIND)==kind,"Both shell kinds have model data");
                for(var face:net.minecraft.core.Direction.values()){
                    var qs=model.getQuads(state,face,net.minecraft.util.RandomSource.create(1),data,net.minecraft.client.renderer.RenderType.solid());check(qs.size()==5,"Five coplanar patches for every side");
                    check(qs.getFirst().getSprite().contents().name().getPath().contains(kind==1?"time_constraint_cube":"space_constraint_cube"),"Correct shell atlas");
                    check(qs.getLast().getSprite().contents().name().getPath().contains(block==ConjugatePatternProviderRegistration.BLOCK.get()?"conjugate_pattern_provider":"extended_conjugate_pattern_provider"),"Native core sprite preserved");
                }
                g.drawString(font,(kind==1?"TIME / ":"SPACE / ")+(block==ConjugatePatternProviderRegistration.BLOCK.get()?"NORMAL":"EXTENDED"),30+col*170,35,0xffe3edf8,false);
                g.pose().pushPose();g.pose().translate(100+col*170,180,200);g.pose().scale(80,-80,80);g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(25));g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(145));g.pose().translate(-.5,-.5,-.5);
                var type=net.minecraft.client.renderer.RenderType.entityCutoutNoCull(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
                for(var face:net.minecraft.core.Direction.values())for(var q:model.getQuads(state,face,net.minecraft.util.RandomSource.create(1),data,net.minecraft.client.renderer.RenderType.solid()))g.bufferSource().getBuffer(type).putBulkData(g.pose().last(),q,1,1,1,1,15728880,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                g.flush();g.pose().popPose();col++;
            }
        }
    }
}
