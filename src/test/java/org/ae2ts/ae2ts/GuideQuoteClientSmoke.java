package org.ae2ts.ae2ts;

import guideme.*;
import guideme.indices.ItemIndex;
import guideme.document.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.nio.file.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class GuideQuoteClientSmoke {
    static int stage,frames;static long deadline;static boolean done;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.guideQuoteSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(stage==0&&mc.screen!=null&&mc.getOverlay()==null){stage=1;deadline=System.nanoTime()+180_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(stage>0&&System.nanoTime()>deadline)throw new AssertionError("Guide timeout");
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(++frames<40)return;frames=0;
            if(stage==1){
                var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));check(guide!=null,"AE guide loaded");
                var id=ResourceLocation.parse("ae2ts:time_crystal.md");
                for(var item:new String[]{"time_crystal","entropy_reduced_flawed_time_crystal_mother_rock","entropy_reduced_cracked_time_crystal_mother_rock","entropy_reduced_damaged_time_crystal_mother_rock","entropy_increased_flawless_time_crystal_mother_rock","time_crystal_spore","time_crystal_sprout","time_crystal_plant","time_crystal_cluster","time_crystal_dust"}){
                    var anchor=guide.getIndex(ItemIndex.class).get(ResourceLocation.parse("ae2ts:"+item));check(anchor!=null&&anchor.pageId().equals(id),"Guide binding "+item);
                }
                var page=guide.getPage(id);check(page!=null,"Page compiled");
                GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(id,null));stage=2;return;
            }
            if(stage==2){
                check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Guide screen visible");
                var page=Guides.getById(ResourceLocation.parse("ae2:guide")).getPage(ResourceLocation.parse("ae2ts:time_crystal.md"));
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("guide-quote.png"));}
                Files.writeString(Path.of("guide-quote-nodes.txt"),page.document().getChildren().stream().map(n->n.getClass().getName()+" "+n.getStyle()).collect(java.util.stream.Collectors.joining("\n")));
                var quote=page.document().getChildren().stream().filter(n->n instanceof LytVBox&&n.resolveStyle().fontScale()==2f).map(n->(LytVBox)n).findFirst().orElseThrow();
                check(quote.resolveStyle().color()==guideme.color.SymbolicColor.GRAY,"Gray quote");
                check(quote.getChildren().size()==2,"Quote and separate author");
                var author=quote.getChildren().get(1);check(author.resolveStyle().alignment()==guideme.style.TextAlignment.RIGHT,"Author right aligned");
                check(author.resolveStyle().fontScale()==2f,"Author uniformly doubled");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("guide-quote.png"));}
                Files.writeString(Path.of("guide-quote-result.txt"),"PASSED: 10 item bindings, page compile, gray 2x text, right author, actual GuideScreen screenshot\n");done=true;mc.stop();
            }
        }catch(Throwable e){Files.writeString(Path.of("guide-quote-result.txt"),"FAILED stage="+stage+" "+e);e.printStackTrace();done=true;mc.stop();}
    }
}
