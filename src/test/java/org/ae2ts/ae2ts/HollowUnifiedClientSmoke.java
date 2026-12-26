package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.integration.jei.HollowStructureWidget;
import org.ae2ts.ae2ts.integration.jei.HollowJeiPlugin;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class HollowUnifiedClientSmoke implements IModPlugin {
 static IJeiRuntime jei;
 @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:hollow_unified_smoke");}
 @Override public void onRuntimeAvailable(IJeiRuntime runtime){jei=runtime;}
 static final BlockPos ORIGIN=new BlockPos(0,100,0);
 static boolean started,done;static int stage,frames;static long deadline,reloadCaptureAt;static CompletableFuture<Void> work;
 static final StringBuilder report=new StringBuilder();
 static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 static void visibility(boolean hidden,String label){
  var mc=Minecraft.getInstance();var cells=HollowBlueprint.open().pieces().stream().flatMap(java.util.List::stream).toList();
  check(cells.stream().allMatch(c->HollowRenderer.hides(c.at(ORIGIN,Direction.NORTH),c.block().defaultBlockState())==hidden),label+": every moving block");
  if(!hidden)return;
  var calls=new java.util.concurrent.atomic.AtomicInteger();
  var consumer=(com.mojang.blaze3d.vertex.VertexConsumer)java.lang.reflect.Proxy.newProxyInstance(HollowUnifiedClientSmoke.class.getClassLoader(),new Class<?>[]{com.mojang.blaze3d.vertex.VertexConsumer.class},(proxy,method,args)->{calls.incrementAndGet();return method.getReturnType()==com.mojang.blaze3d.vertex.VertexConsumer.class?proxy:null;});
  for(var c:cells)mc.getBlockRenderer().renderBatched(c.block().defaultBlockState(),c.at(ORIGIN,Direction.NORTH),mc.level,new com.mojang.blaze3d.vertex.PoseStack(),consumer,false,net.minecraft.util.RandomSource.create(42),net.neoforged.neoforge.client.model.data.ModelData.EMPTY,net.minecraft.client.renderer.RenderType.solid());
  check(calls.get()==0,label+": real terrain dispatcher emits no stationary vertices");
  if(net.neoforged.fml.ModList.get().isLoaded("sodium"))try{
   var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);var unsafe=(sun.misc.Unsafe)field.get(null);
   var type=Class.forName("net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer");var renderer=unsafe.allocateInstance(type);
   var render=type.getMethod("renderModel",net.minecraft.client.resources.model.BakedModel.class,net.minecraft.world.level.block.state.BlockState.class,BlockPos.class,BlockPos.class);
   // No build buffers: cancellation must happen before Sodium touches its terrain context.
   for(var c:cells)render.invoke(renderer,null,c.block().defaultBlockState(),c.at(ORIGIN,Direction.NORTH),BlockPos.ZERO);
   check(true,label+": actual Sodium terrain entry cancels every moving block");
  }catch(ReflectiveOperationException e){throw new AssertionError("Sodium suppression",e);}
  mc.getBlockRenderer().renderBatched(Blocks.QUARTZ_BLOCK.defaultBlockState(),ORIGIN,mc.level,new com.mojang.blaze3d.vertex.PoseStack(),consumer,false,net.minecraft.util.RandomSource.create(42),net.neoforged.neoforge.client.model.data.ModelData.EMPTY,net.minecraft.client.renderer.RenderType.solid());
  check(calls.get()>0,label+": ordinary terrain still renders");
 }
 static final class Preview extends Screen {
  final HollowStructureWidget widget=new HollowStructureWidget();
  Preview(){super(Component.literal("Unified Hollow JEI"));}
  @Override public void render(GuiGraphics g,int x,int y,float partial){g.fill(0,0,width,height,0xff202a38);g.pose().pushPose();float scale=Math.min(width/380f,height/260f);g.pose().scale(scale,scale,1);g.pose().translate(10,10,0);widget.drawWidget(g,0,0);g.pose().popPose();}
 }
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.hollowUnifiedSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+120_000_000_000L;mc.options.renderDistance().set(13);mc.options.simulationDistance().set(12);mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
   if(++frames<65)return;frames=0;
   if(stage==10){if(((HollowBlockEntity)mc.level.getBlockEntity(ORIGIN)).visualFormed())return;visibility(false,"Damaged structure restores terrain");capture("hollow-visibility-damaged");server(p->{var c=HollowBlueprint.open().pieces().get(1).getFirst();var l=p.serverLevel();l.setBlock(c.at(ORIGIN,Direction.NORTH),c.block().defaultBlockState(),3);var be=(HollowBlockEntity)l.getBlockEntity(ORIGIN);be.invalidate();check(be.formed(),"Repair forms real structure");});stage=11;return;}
   if(stage==11){if(!((HollowBlockEntity)mc.level.getBlockEntity(ORIGIN)).visualFormed())return;visibility(true,"Repair hides terrain again");work=mc.reloadResourcePacks();reloadCaptureAt=System.nanoTime()+12_000_000_000L;stage=12;return;}
   if(stage==12){if(System.nanoTime()<reloadCaptureAt)return;
    var frame=HollowBlueprint.open().pieces().get(1).getFirst();
    if(!HollowRenderer.hides(frame.at(ORIGIN,Direction.NORTH),frame.block().defaultBlockState()))return;visibility(true,"Resource reload preserves suppression");capture("hollow-visibility-reloaded");server(p->p.connection.teleport(1000,146,1000,0,0));stage=13;return;}
   if(stage==13){if(mc.level.getBlockEntity(ORIGIN)!=null)return;visibility(false,"Unloaded controller clears suppression");server(p->{var d=ORIGIN.offset(0,39,27).getCenter().subtract(32,161+1.62,-77).normalize();p.connection.teleport(32,161,-77,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.asin(d.y)));});stage=14;return;}
   if(stage==14){var be=(HollowBlockEntity)mc.level.getBlockEntity(ORIGIN);if(be==null||!be.visualFormed()||!HollowRenderer.hides(HollowBlueprint.open().pieces().get(1).getFirst().at(ORIGIN,Direction.NORTH),HollowBlueprint.open().pieces().get(1).getFirst().block().defaultBlockState()))return;visibility(true,"Chunk return hides terrain again");capture("hollow-visibility-returned");
    RendererPerformanceChecks.verifyHollow(report);
    Files.writeString(Path.of("hollow-unified-results.txt"),"PASSED\n"+report);done=true;mc.stop();return;}
   if(stage==0){mc.setScreen(null);server(p->{var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);
    for(int x=-3;x<=3;x++)for(int z=-1;z<=4;z++)l.getChunk(x,z);
    l.setBlock(ORIGIN,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState(),3);

    var be=(HollowBlockEntity)l.getBlockEntity(ORIGIN);check(HollowScheduler.build(p,be)&&be.formed(),"Actual scheduler builds one complete structure");
    check(!be.legacy()&&HollowStructure.cells().size()==36784&&HollowStructure.materials().get(ConstraintCubeRegistration.SPACETIME.get())==14593,"Merged model and materials");
    check(HollowStructure.materials().get(GeometricDeconstructionCubeRegistration.BLOCK.get())==1&&l.getBlockState(ORIGIN.offset(0,44,27)).is(HollowBlueprint.open().expected(0,44,27))&&l.getBlockEntity(ORIGIN.offset(0,44,27))==null,"Exactly one main core, central spatial crystal without controller entity");
    var d=ORIGIN.offset(0,39,27).getCenter().subtract(32,161+1.62,-77).normalize();p.connection.teleport(32,161,-77,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.asin(d.y)));
   });stage=1;return;}
   if(stage==1){mc.options.hideGui=true;var be=(HollowBlockEntity)mc.level.getBlockEntity(ORIGIN);if(be==null||!be.visualFormed())return;
    var first=HollowBlueprint.open().pieces().get(1).getFirst();
    if(!HollowRenderer.hides(first.at(ORIGIN,Direction.NORTH),first.block().defaultBlockState()))return;
    check(HollowBlueprint.open().pieces().stream().flatMap(java.util.List::stream).allMatch(c->{var pos=c.at(ORIGIN,Direction.NORTH);return HollowRenderer.hides(pos,mc.level.getBlockState(pos));}),"All 39 moving pieces hidden from the terrain mesh");capture("hollow-unified-world");stage=7;return;
   }
   if(stage==7){
    var controller=(HollowBlockEntity)mc.level.getBlockEntity(ORIGIN);
    double seconds=((mc.level.getGameTime()-controller.visualStart())%720)/20.0;
    if(seconds%9.0>1.4)return;
    capture("hollow-open-frontal");
    server(p->{p.connection.teleport(.5,101,-2,0,10);HollowBlock.open(p,(HollowBlockEntity)p.serverLevel().getBlockEntity(ORIGIN));});stage=2;return;
   }
   if(stage==2){mc.options.hideGui=false;if(!(mc.screen instanceof HollowScreen screen))return;
    var buttons=screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button).map(c->((net.minecraft.client.gui.components.Button)c).getMessage().getString()).toList();
    check(buttons.size()==1&&buttons.getFirst().equals(Component.translatable("gui.ae2ts.hollow.dismantle").getString()),"Controller has dismantle only, no second-tier build button");capture("hollow-unified-menu");server(p->p.closeContainer());stage=3;return;
   }
   if(stage==3){
    if(jei==null||mc.screen!=null)return;
    var manager=jei.getRecipeManager();
    var recipes=manager.createRecipeLookup(HollowJeiPlugin.TYPE).get().toList();
    check(recipes.size()==1,"JEI registered exactly one dimension cube structure");
    jei.getRecipesGui().showRecipes(manager.getRecipeCategory(HollowJeiPlugin.TYPE),recipes,java.util.List.of());
    stage=8;return;
   }
   if(stage==8){
    check(mc.screen instanceof mezz.jei.api.runtime.IRecipesGui,"Real JEI recipe screen opened");
    capture("hollow-jei-category");
    var panel=HollowStructureWidget.forJei();
    var area=panel.getArea();
    float ratio=(float)area.width()/HollowStructureWidget.WIDTH;
    check(area.height()+120<=mc.getWindow().getGuiScaledHeight(),"Complete JEI controls fit within GUI height");
    check(panel.mouseClicked(121*ratio,215*ratio,0)&&panel.mouseClicked(50*ratio,215*ratio,0),
          "Scaled layer and cutaway buttons accept clicks");
    check(panel.mouseDragged(105*ratio,100*ratio,0,7,-3)&&panel.mouseScrolled(100*ratio,80*ratio,0,1)
          &&!panel.mouseScrolled(250*ratio,80*ratio,0,1),"Scaled model drag and scroll leave materials alone");
    var preview=new Preview();
    check(!preview.widget.mouseClicked(170,10,0),"Old tier selector no longer clickable");
    mc.setScreen(preview);stage=4;return;
   }
   if(stage==4){capture("hollow-unified-jei");var preview=(Preview)mc.screen;
    check(Component.translatable("jei.ae2ts.hollow.materials").getString().contains("36,784")&&Component.translatable("jei.ae2ts.hollow.materials").getString().contains("14,593"),"JEI merged material instructions");
    check(preview.widget.mouseClicked(121,215,0),"Previous layer wraps to Y 67");
    stage=5;return;
   }
   if(stage==5){capture("hollow-open-layer-67");var preview=(Preview)mc.screen;
    check(preview.widget.mouseClicked(50,215,0),"Cutaway view");stage=6;return;}
   capture("hollow-open-cutaway");mc.setScreen(null);mc.options.hideGui=true;visibility(true,"Initial formed structure");server(p->{var l=p.serverLevel();var d=ORIGIN.offset(0,39,27).getCenter().subtract(32,161+1.62,-77).normalize();p.connection.teleport(32,161,-77,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.asin(d.y)));l.removeBlock(HollowBlueprint.open().pieces().get(1).getFirst().at(ORIGIN,Direction.NORTH),false);var be=(HollowBlockEntity)l.getBlockEntity(ORIGIN);be.invalidate();check(!be.formed(),"Damage stops real structure");});stage=10;
  }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("hollow-unified-results.txt"),"FAILED stage="+stage+" "+e+"\n"+report);done=true;mc.stop();}
 }
}
