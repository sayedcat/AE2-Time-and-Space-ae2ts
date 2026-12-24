package org.ae2ts.ae2ts;

import guideme.*;
import guideme.indices.ItemIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.nio.file.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TxtGuideClientSmoke {
    static final String[] PAGES={"time_storage","time_injector","time_engraver","vector","time_interfaces","surpass_interface","cosmic_singularity_disc","yggdrasil","inventory_terminal","logic_gate","network_access","processing_machines","spatial_array","time_array","factory_nucleus","dimension_cube","conjugate_providers","time_collapse","gravity_slingshot","optical_fibers","molecular_scissors","cosmic_eye","structure_scheduler","lenses","lux_crystal","spatial_crystal","brain_interface","spacetime_io_port"};
    static int stage,frames,index;static boolean done;static long deadline;static final StringBuilder report=new StringBuilder();
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);report.append(message).append('\n');}
    static guideme.document.block.LytNode find(guideme.document.block.LytNode node,Class<?> type){
        if(type.isInstance(node))return node;for(var child:node.getChildren()){var found=find(child,type);if(found!=null)return found;}return null;
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.txtGuideSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(stage==0&&mc.screen!=null&&mc.getOverlay()==null){stage=1;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(stage>0&&System.nanoTime()>deadline)throw new AssertionError("Guide timeout");
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;if(++frames<35)return;frames=0;
            var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));
            if(stage==1){
                var id=ResourceLocation.parse("ae2ts:"+PAGES[index]+".md");var page=guide.getPage(id);check(page!=null,"Compiled "+id);
                var source=Files.readString(Path.of("../../src/main/resources/assets/ae2ts/ae2guide/"+PAGES[index]+".md"));
                var ids=java.util.regex.Pattern.compile("(?m)^  - (ae2ts:[a-z0-9_]+)$").matcher(source);
                while(ids.find()){
                    var item=ResourceLocation.parse(ids.group(1));check(net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(item),"Registered "+item);
                    var anchor=guide.getIndex(ItemIndex.class).get(item);check(anchor!=null&&anchor.pageId().equals(id),"Guide binding "+item);
                }
                var links=java.util.regex.Pattern.compile("\\]\\(([a-z0-9_]+\\.md)\\)").matcher(source);
                while(links.find())check(guide.getPage(ResourceLocation.parse("ae2ts:"+links.group(1)))!=null,"Guide link "+links.group(1));
                var text=page.document().getTextContent();check(!text.contains("Unhandled")&&!text.contains("Couldn't")&&!text.contains("Unsupported")&&!text.contains("No page found")&&!text.contains("should be")&&!text.contains("mdxJsxFlowElement")&&!text.contains("Unknown item"),"No compile errors "+id+": "+text);
                GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(id,null));stage=2;return;
            }
            if(stage==2){
                check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Rendered "+PAGES[index]);
                var getter=guideme.internal.screen.GuideScreen.class.getDeclaredMethod("getDocument");getter.setAccessible(true);
                var document=(guideme.document.block.LytNode)getter.invoke(mc.screen);
                if(PAGES[index].equals("spatial_array")||PAGES[index].equals("time_array")){
                    var screen=(guideme.internal.screen.GuideScreen)mc.screen;screen.scaledMouseMoved(280,200);screen.scaledMouseScrolled(280,200,0,-11);
                }
                if(PAGES[index].equals("time_interfaces")){
                    var text=document.getTextContent();check(text.contains("150 B")&&text.contains("0.5 B/t")&&text.contains("每 10t"),"Interface cost tables compiled");
                    var screen=(guideme.internal.screen.GuideScreen)mc.screen;
                    screen.scaledMouseScrolled(250,200,0,-1000);
                }
                if(PAGES[index].equals("vector"))check(find(document,org.ae2ts.ae2ts.guide.GuideItemCompiler.Image.class)!=null,"Vector image present");
                var scene=(guideme.scene.LytGuidebookScene)find(document,guideme.scene.LytGuidebookScene.class);
                if(scene!=null&&(index<7)){
                    check(!scene.isInteractive(),"No scene controls "+PAGES[index]);
                    var viewport=scene.getChildren().getFirst();var bounds=viewport.getBounds();
                    var target=(guideme.document.interaction.InteractiveElement)viewport;
                    check(target.getTooltip(bounds.x()+bounds.width()/2f,bounds.y()+bounds.height()/2f).isPresent(),"Block hover tooltip "+PAGES[index]);
                    var screen=(guideme.internal.screen.GuideScreen)mc.screen;
                    var point=screen.getScreenPoint(new guideme.document.LytPoint(bounds.x()+bounds.width()/2f,bounds.y()+bounds.height()/2f));
                    var scale=guideme.internal.screen.GuideScreen.class.getSuperclass().getDeclaredMethod("calculateEffectiveScale");scale.setAccessible(true);
                    double factor=((Number)scale.invoke(screen)).doubleValue()/mc.getWindow().getGuiScale();
                    org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),point.x()*factor*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),point.y()*factor*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
                    screen.mouseMoved(point.x()*factor,point.y()*factor);
                }
                stage=3;return;
            }
            if(stage==3){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("guide-"+PAGES[index]+".png"));}
                if(++index<PAGES.length){stage=1;return;}
                for(var pair:new String[][]{{"time_injector","time_injector"},{"time_engraver","time_engraver"},{"vector","vector"},{"me_time_interface","time_interfaces"},{"me_catchup_interface","time_interfaces"},{"me_time_interface_part","time_interfaces"},{"me_catchup_interface_part","time_interfaces"}}){
                    var anchor=guide.getIndex(ItemIndex.class).get(ResourceLocation.parse("ae2ts:"+pair[0]));check(anchor!=null&&anchor.pageId().equals(ResourceLocation.parse("ae2ts:"+pair[1]+".md")),"Binding "+pair[0]);
                }
                for(var suffix:new String[]{"1k","4k","16k","64k","256k","1m","4m","16m","64m","256m","long_max"})check(guide.getIndex(ItemIndex.class).get(ResourceLocation.parse("ae2ts:time_storage_cell_"+suffix))!=null,"Cell binding "+suffix);
                Files.writeString(Path.of("txt-guide-result.txt"),"PASSED\n"+report);done=true;mc.stop();
            }
        }catch(Throwable e){Files.writeString(Path.of("txt-guide-result.txt"),"FAILED "+e+"\n"+report);e.printStackTrace();done=true;mc.stop();}
    }
}
