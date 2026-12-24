package org.ae2ts.ae2ts;

import java.nio.file.*;
import guideme.*;
import guideme.indices.ItemIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class WirelessSchedulerClientSmoke {
    static int stage,frames;static long deadline;static boolean done;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.wirelessSchedulerSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(stage==0&&mc.screen!=null&&mc.getOverlay()==null){stage=1;deadline=System.nanoTime()+180_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(stage>0&&System.nanoTime()>deadline)throw new AssertionError("Guide timeout");
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;if(++frames<40)return;frames=0;
            var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));var id=ResourceLocation.parse("ae2ts:structure_scheduler.md");
            if(stage==1){
                var page=guide.getPage(id);check(page!=null,"Scheduler guide compiled");var text=page.document().getTextContent();
                check(text.contains("绑定输入槽")&&text.contains("剩余材料优先退回网络"),"Wireless instructions compiled");
                check(!text.contains("should be")&&!text.contains("Unknown item")&&!text.contains("Unhandled")&&!text.contains("Couldn't"),"No guide compilation diagnostics");
                check(guide.getIndex(ItemIndex.class).get(ResourceLocation.parse("ae2ts:structure_scheduler")).pageId().equals(id),"Scheduler guide item binding");
                for(var target:new String[]{"spatial_array","time_array","factory_nucleus","dimension_cube","cosmic_eye"})check(guide.getPage(ResourceLocation.parse("ae2ts:"+target+".md"))!=null,"Linked guide exists "+target);
                var stack=Item.ModItem.STRUCTURE_SCHEDULER.toStack();check(appeng.api.features.GridLinkables.get(stack.getItem()).canLink(stack),"Client native wireless linking registration");
                GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(id,null));stage=2;return;
            }
            check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Actual GuideScreen rendered");
            if(stage==2){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("wireless-scheduler-guide.png"));}
                ((guideme.internal.screen.GuideScreen)mc.screen).scaledMouseScrolled(280,200,0,-10);stage=3;return;
            }
            try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("wireless-scheduler-guide-bottom.png"));}
            Files.writeString(Path.of("wireless-scheduler-client-result.txt"),"PASSED: actual client native link registration, guide compilation, item binding, five target links and GuideScreen screenshot\n");done=true;mc.stop();
        }catch(Throwable e){Files.writeString(Path.of("wireless-scheduler-client-result.txt"),"FAILED stage="+stage+" "+e);e.printStackTrace();done=true;mc.stop();}
    }
}
