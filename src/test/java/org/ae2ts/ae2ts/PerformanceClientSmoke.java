package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import guideme.*;
import guideme.scene.*;
import guideme.document.block.LytNode;
import guideme.document.interaction.InteractiveElement;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class PerformanceClientSmoke {
 static final String[] PAGES={"lenses","lux_crystal","time_collapse"};
 static java.util.concurrent.CompletableFuture<Void> reload;static Object oldFaces;static Preview preview;static boolean opened,done;static int stage,index,frames;static long deadline;static final StringBuilder report=new StringBuilder();
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 static void scenes(LytNode node,List<LytGuidebookScene> out){if(node instanceof LytGuidebookScene s)out.add(s);for(var child:node.getChildren())scenes(child,out);}
 static void verify(LytGuidebookScene image,int sceneIndex)throws Exception{
  check(image.isInteractive()&&image.isFullWidth(),"Native interactive toolbar "+PAGES[index]+"/"+sceneIndex);
  check(image.getChildren().size()==2,"Viewport and native toolbar present");
  var scene=image.getScene();check(scene.getInWorldAnnotations().size()==(index==0?16:8),"Eight strands per optical segment");
  var viewport=image.getChildren().getFirst();var bounds=viewport.getBounds();var target=(InteractiveElement)viewport;
  var found=new HashSet<String>();int hovers=0;
  for(int y=bounds.y();y<bounds.bottom();y+=2)for(int x=bounds.x();x<bounds.right();x+=2){
   var hit=scene.pickBlock(new guideme.document.LytPoint(x,y),bounds);
   if(hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK)continue;
   var state=scene.getLevel().getBlockState(hit.getBlockPos());
   if(target.getTooltip(x,y).isPresent()){hovers++;found.add(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());}
  }
  check(hovers>0,"Actual viewport hover tooltips "+PAGES[index]+"/"+sceneIndex);
  if(index<2){
   check(found.contains("ae2ts:shimmering_support")&&found.contains("ae2ts:gravitational_lens"),"Support and gravity lens individually pickable");
   if(index==0)check(found.contains("ae2ts:shimmering_lens"),"Tilted lens individually pickable");
   if(index==1)check(found.contains(sceneIndex==0?"ae2:flawless_budding_quartz":"ae2ts:sparkling_lux_mother_rock"),"Mother rock individually pickable");
  }else{
   check(found.contains("ae2:cable_bus")&&found.contains("ae2ts:field_shell")&&!found.contains("ae2ts:black_hole_nucleon"),"Optical fiber and shell individually pickable, no nucleon");
   check(scene.getLevel().getBlockState(new net.minecraft.core.BlockPos(0,1,0)).is(appeng.core.definitions.AEBlocks.CABLE_BUS.block()),"Fiber directly above shell base");
   var part=appeng.api.parts.PartHelper.getPart(scene.getLevel(),new net.minecraft.core.BlockPos(0,1,0),null);
   check(part!=null&&part.getPartItem().asItem()==Item.ModItem.OPTICAL_FIBER.get(),"Actual optical fiber part in scene");
  }
  target.getTooltip(-10000,-10000);
  Files.write(Path.of("optical-guide-"+PAGES[index]+"-"+sceneIndex+".png"),image.exportAsPng(3,false));
 }
 static void verifyRings()throws Exception{
  var renderer=new org.ae2ts.ae2ts.block.client.TimeCubeAnimationRenderer(null);
  var mc=Minecraft.getInstance();var portState=org.ae2ts.ae2ts.block.AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState();
  var port=org.ae2ts.ae2ts.block.AccessPortRegistration.ENTITY.get().create(new net.minecraft.core.BlockPos(500,100,500),portState);port.setLevel(mc.level);
  var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("ShellBuilt",true);tag.putLong("CubeAnimationStart",0);port.loadWithComponents(tag,mc.level.registryAccess());
  var at=port.getBlockPos().offset(org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint.cells().stream().filter(c->org.ae2ts.ae2ts.block.client.TimeArrayMovingRings.ringY(c.offset().getY())).findFirst().orElseThrow().offset());
  var ringState=org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint.cells().stream().filter(c->org.ae2ts.ae2ts.block.client.TimeArrayMovingRings.ringY(c.offset().getY())).findFirst().orElseThrow().block().defaultBlockState();
  check(org.ae2ts.ae2ts.block.client.TimeCubeAnimationRenderer.visible(port),"Client formation snapshot active");
  renderer.render(port,0,new com.mojang.blaze3d.vertex.PoseStack(),mc.renderBuffers().bufferSource(),15728880,0);
  check(!org.ae2ts.ae2ts.block.client.TimeArrayMovingRings.hides(at,ringState),"Cold renderer keeps physical rings visible");
  var prepare=renderer.getClass().getDeclaredMethod("prepareRings");prepare.setAccessible(true);
  var pending=renderer.getClass().getDeclaredField("pendingRings");pending.setAccessible(true);
  int frames=0;do{org.ae2ts.ae2ts.block.client.TimeCubeAnimationRenderer.beginFrame();prepare.invoke(renderer);if(++frames>10000)throw new AssertionError("Ring preparation stalled");}while(((Iterator<?>)pending.get(renderer)).hasNext());
  var upload=renderer.getClass().getDeclaredField("pendingUpload");upload.setAccessible(true);
  for(int i=0;i<12;i++){org.ae2ts.ae2ts.block.client.TimeCubeAnimationRenderer.beginFrame();prepare.invoke(renderer);}
  check(upload.getInt(renderer)==12,"All twelve GPU direction meshes prepared");
  org.ae2ts.ae2ts.block.client.TimeArrayMovingRings.track(port,true);
  check(org.ae2ts.ae2ts.block.client.TimeArrayMovingRings.hides(at,ringState),"Ready renderer hides physical rings");
  var sentinel=renderer.getClass().getDeclaredField("modelManager");sentinel.setAccessible(true);sentinel.set(renderer,null);
  renderer.render(port,0,new com.mojang.blaze3d.vertex.PoseStack(),mc.renderBuffers().bufferSource(),15728880,0);
  check(!org.ae2ts.ae2ts.block.client.TimeArrayMovingRings.hides(at,ringState),"Invalidated GPU meshes restore physical rings while rebuilding");
  frames=0;do{org.ae2ts.ae2ts.block.client.TimeCubeAnimationRenderer.beginFrame();prepare.invoke(renderer);if(++frames>10000)throw new AssertionError("Rebuild stalled");}while(((Iterator<?>)pending.get(renderer)).hasNext());
  for(int i=0;i<12;i++){org.ae2ts.ae2ts.block.client.TimeCubeAnimationRenderer.beginFrame();prepare.invoke(renderer);}
  var blocks=new HashMap<net.minecraft.core.BlockPos,net.minecraft.world.level.block.state.BlockState>();
  for(var cell:org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint.cells())if(org.ae2ts.ae2ts.block.client.TimeArrayMovingRings.ringY(cell.offset().getY()))blocks.put(cell.offset(),cell.block().defaultBlockState());
  var view=new net.minecraft.world.level.BlockGetter(){
   public net.minecraft.world.level.block.state.BlockState getBlockState(net.minecraft.core.BlockPos pos){return blocks.getOrDefault(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());}
   public net.minecraft.world.level.material.FluidState getFluidState(net.minecraft.core.BlockPos pos){return getBlockState(pos).getFluidState();}
   public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(net.minecraft.core.BlockPos pos){return null;}
   public int getMinBuildHeight(){return 0;}public int getHeight(){return 30;}
  };
  int total=0,joined=0,rim=0,full=0;
  for(String name:new String[]{"upper","lower"}){
   var field=renderer.getClass().getDeclaredField(name);field.setAccessible(true);
   for(Object face:(List<?>)field.get(renderer)){
    var offset=face.getClass().getDeclaredMethod("offset");offset.setAccessible(true);
    var quadMethod=face.getClass().getDeclaredMethod("quad");quadMethod.setAccessible(true);
    var pos=(net.minecraft.core.BlockPos)offset.invoke(face);var quad=(net.minecraft.client.renderer.block.model.BakedQuad)quadMethod.invoke(face);
    var state=view.getBlockState(pos);var block=state.getBlock();
    if(block!=org.ae2ts.ae2ts.block.ConstraintCubeRegistration.TIME.get()&&block!=org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACE.get())continue;
    var dir=quad.getDirection();int mask=org.ae2ts.ae2ts.block.ConstraintCubeConnections.mask(view,pos,state,dir);
    var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
    var expected=ResourceLocation.parse("ae2ts:block/connected/"+id.getPath()+"_"+mask);
    if(!quad.getSprite().contents().name().equals(expected))throw new AssertionError("Actual moving ring sprite mismatch "+pos+"/"+dir+" expected "+expected+" got "+quad.getSprite().contents().name());
    total++;if(mask!=0)joined++;else rim++;if(mask==255)full++;
   }
  }
  check(total>0&&joined>0&&rim>0&&full>0,"Actual moving ring mesh: "+total+" faces, "+joined+" joined, "+rim+" independent rims, "+full+" complete interiors");
 }
 static final class Preview extends net.minecraft.client.gui.screens.Screen {
  final org.ae2ts.ae2ts.integration.jei.IshtarGateStructureWidget widget=new org.ae2ts.ae2ts.integration.jei.IshtarGateStructureWidget();
  Preview(){super(net.minecraft.network.chat.Component.literal("Self audit"));}
  public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){g.fill(0,0,width,height,0xff202a38);g.pose().pushPose();float scale=Math.min(width/380f,height/260f);g.pose().scale(scale,scale,1);g.pose().translate(10,10,0);widget.drawWidget(g,0,0);g.pose().popPose();}
 }
 static Object faces()throws Exception{var field=preview.widget.getClass().getDeclaredField("faces");field.setAccessible(true);return field.get(preview.widget);}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.renderPerformance"))return;var mc=Minecraft.getInstance();
  try{
   if(!opened&&mc.screen!=null&&mc.getOverlay()==null){opened=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(opened&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
   if(mc.level==null||mc.getOverlay()!=null)return;if(++frames<45)return;frames=0;mc.getToasts().clear();
   var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));var id=ResourceLocation.parse("ae2ts:"+PAGES[Math.min(index,PAGES.length-1)]+".md");
   if(stage==0){if(index==0){verifyRings();RendererPerformanceChecks.run(report);}var page=guide.getPage(id);check(page!=null,"Page compiles "+id);var text=page.document().getTextContent();check(!text.contains("Unknown")&&!text.contains("should be")&&!text.contains("Couldn't")&&!text.contains("Unhandled"),"No guide diagnostics "+id);GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(id,null));stage=1;return;}
   if(stage==1){
    check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Actual guide screen "+id);
    var method=guideme.internal.screen.GuideScreen.class.getDeclaredMethod("getDocument");method.setAccessible(true);var doc=(LytNode)method.invoke(mc.screen);
    var images=new ArrayList<LytGuidebookScene>();scenes(doc,images);check(images.size()==(index==1?3:1),"Expected native scene count "+id+" got "+images.size());
    // Lux starts with one block scene and a flat crystal icon; verify its two new optical scenes.
    var optical=images.stream().filter(LytGuidebookScene::isInteractive).toList();check(optical.size()==(index==1?2:1),"Optical scenes are interactive");
    for(int i=0;i<optical.size();i++)verify(optical.get(i),i);
    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("optical-guide-page-"+PAGES[index]+".png"));}
    if(++index<PAGES.length){stage=0;return;}preview=new Preview();mc.setScreen(preview);stage=2;return;
   }
   if(stage==2){oldFaces=faces();check(oldFaces instanceof List<?> list&&!list.isEmpty(),"JEI gate cached mesh prepared");reload=mc.reloadResourcePacks();stage=3;return;}
   if(stage==3){if(!reload.isDone())return;reload.join();RendererPerformanceChecks.afterReload(report);mc.setScreen(preview);stage=4;return;}
   if(stage==4){check(faces()!=oldFaces,"Actual resource reload rebuilt existing JEI widget mesh");try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("gate-after-reload.png"));}Files.writeString(Path.of("optical-guide-result.txt"),"PASSED\n"+report);done=true;mc.stop();
   }
  }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("optical-guide-result.txt"),"FAILED "+t+"\n"+report);done=true;mc.stop();}
 }
}
