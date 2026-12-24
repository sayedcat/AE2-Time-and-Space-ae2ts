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
public final class OpticalGuideScenesClientSmoke {
 static final String[] PAGES={"lenses","lux_crystal","time_collapse"};
 static boolean opened,done;static int stage,index,frames;static long deadline;static final StringBuilder report=new StringBuilder();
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
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.opticalGuideScenes"))return;var mc=Minecraft.getInstance();
  try{
   if(!opened&&mc.screen!=null&&mc.getOverlay()==null){opened=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(opened&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
   if(mc.level==null||mc.getOverlay()!=null)return;if(++frames<45)return;frames=0;mc.getToasts().clear();
   var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));var id=ResourceLocation.parse("ae2ts:"+PAGES[index]+".md");
   if(stage==0){var page=guide.getPage(id);check(page!=null,"Page compiles "+id);var text=page.document().getTextContent();check(!text.contains("Unknown")&&!text.contains("should be")&&!text.contains("Couldn't")&&!text.contains("Unhandled"),"No guide diagnostics "+id);GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(id,null));stage=1;return;}
   if(stage==1){
    check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Actual guide screen "+id);
    var method=guideme.internal.screen.GuideScreen.class.getDeclaredMethod("getDocument");method.setAccessible(true);var doc=(LytNode)method.invoke(mc.screen);
    var images=new ArrayList<LytGuidebookScene>();scenes(doc,images);check(images.size()==(index==1?3:1),"Expected native scene count "+id+" got "+images.size());
    // Lux starts with one block scene and a flat crystal icon; verify its two new optical scenes.
    var optical=images.stream().filter(LytGuidebookScene::isInteractive).toList();check(optical.size()==(index==1?2:1),"Optical scenes are interactive");
    for(int i=0;i<optical.size();i++)verify(optical.get(i),i);
    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("optical-guide-page-"+PAGES[index]+".png"));}
    if(++index<PAGES.length){stage=0;return;}Files.writeString(Path.of("optical-guide-result.txt"),"PASSED\n"+report);done=true;mc.stop();
   }
  }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("optical-guide-result.txt"),"FAILED "+t+"\n"+report);done=true;mc.stop();}
 }
}
