package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import guideme.*;
import guideme.indices.ItemIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.machine.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ParityWatchGuideClientSmoke {
    static boolean started,done,closing;static int stage,frames;static long deadline;static CompletableFuture<Void> work;
    static final StringBuilder report=new StringBuilder();
    static void check(boolean value,String label){if(!value)throw new AssertionError(label);report.append("PASS ").append(label).append('\n');}
    static long slots(guideme.document.block.LytNode node){long n=node instanceof guideme.document.block.LytSlot?1:0;for(var child:node.getChildren())n+=slots(child);return n;}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.parityWatchGuideSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;stage=-1;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.resizeDisplay();mc.reloadResourcePacks();return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(stage==-1&&mc.getOverlay()==null){stage=0;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("parity-watch-guide-results.txt"),"PASSED\n"+report);done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;}
            if(++frames<45)return;frames=0;
            var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));var pageId=ResourceLocation.parse("ae2ts:parity_pocket_watch.md");
            if(stage==0){
                var future=new CompletableFuture<Void>();work=future;
                mc.getSingleplayerServer().execute(()->{try{
                    var level=mc.getSingleplayerServer().overworld();var manager=level.getRecipeManager();
                    var watch=(BatchRecipe)manager.byKey(ResourceLocation.parse("ae2ts:progression/parity_pocket_watch")).orElseThrow().value();
                    check(watch.machine().equals("assembly")&&watch.result().is(Item.ModItem.PARITY_POCKET_WATCH.get())&&watch.result().getCount()==1,"Real loaded assembly recipe produces one watch");
                    String[] ids={"minecraft:clock","ae2ts:entropy","ae2ts:time_processor","ae2ts:time_ingot","ae2ts:spatial_crystal","ae2ts:time_storage_component_16m"};int[] counts={64,16,16,8,4,1};
                    check(watch.inputs().size()==6,"Six material types fit assembly input slots");
                    for(int i=0;i<6;i++){var ingredient=watch.inputs().get(i);var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse(ids[i]));check(ingredient.count()==counts[i]&&ingredient.ingredient().test(item.getDefaultInstance()),"Real recipe material "+ids[i]+" x "+counts[i]);}
                    check(watch.ticks()==1280&&watch.energy()==10485760&&watch.time()==256000,"Selected tool-stage cost and duration decoded");
                    var entropy=(BatchRecipe)manager.byKey(ResourceLocation.parse("ae2ts:progression/a01")).orElseThrow().value();
                    check(entropy.machine().equals("assembly")&&entropy.inputs().size()==2&&entropy.inputs().get(0).count()==8192&&entropy.inputs().get(0).ingredient().test(appeng.core.definitions.AEItems.SINGULARITY.stack()),"Entropy retains 8192 singularities");
                    check(entropy.inputs().get(1).count()==64&&entropy.inputs().get(1).ingredient().test(Items.CLOCK.getDefaultInstance()),"Entropy now requires exactly 64 clocks");
                    check(entropy.result().is(Item.ModItem.ENTROPY.get())&&entropy.result().getCount()==16&&entropy.ticks()==80&&entropy.energy()==655360&&entropy.time()==32000,"All entropy output and cost parameters retained");
                    var catalog=TierRecipeCatalog.find(level,ResourceLocation.parse("ae2ts:progression/parity_pocket_watch"));check(catalog.tier()==3&&TierRecipeCatalog.forTier(level,2).stream().noneMatch(e->e.id().equals(catalog.id()))&&TierRecipeCatalog.forTier(level,4).contains(catalog)&&TierRecipeCatalog.forTier(level,5).contains(catalog),"Assembly-tier recipe follows existing higher-tier inheritance");
                    future.complete(null);
                }catch(Throwable t){future.completeExceptionally(t);}});stage=1;return;
            }
            if(stage==1){
                var page=guide.getPage(pageId);check(page!=null,"Watch guide compiled");String text=page.document().getTextContent();
                check(!text.contains("Unhandled")&&!text.contains("Couldn't")&&!text.contains("Unsupported")&&!text.contains("Unknown item")&&!text.contains("should be")&&!text.contains("No page found"),"Guide has no compile diagnostics");
                check(slots(page.document())==7,"Native recipe renderer contains six counted materials and result");
                var binding=guide.getIndex(ItemIndex.class).get(ResourceLocation.parse("ae2ts:parity_pocket_watch"));check(binding!=null&&binding.pageId().equals(pageId),"Watch item opens its guide");
                check(guide.getPage(ResourceLocation.parse("ae2ts:index.md")).document().getTextContent().contains("宇称怀表"),"Guide index includes watch entry");
                check(text.contains("所有维度")&&text.contains("实体更新")&&text.contains("天气更新")&&text.contains("昼夜更替")&&text.contains("320"),"Shared scope and actual controls documented");
                GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(pageId,null));stage=2;return;
            }
            if(stage==2){check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Actual guide page opened");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("parity-watch-guide-top.png"));}
                ((guideme.internal.screen.GuideScreen)mc.screen).scaledMouseScrolled(260,210,0,-1000);stage=3;return;
            }
            if(stage==3){try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("parity-watch-guide-bottom.png"));}
                check(guide.getPage(ResourceLocation.parse("ae2ts:processing_machines.md"))!=null,"Assembly page link resolves");
                closing=true;mc.level.disconnect();mc.disconnect();}
        }catch(Throwable t){Files.writeString(Path.of("parity-watch-guide-results.txt"),"FAILED stage="+stage+" "+t+"\n"+report);t.printStackTrace();done=true;mc.stop();}
    }
}
