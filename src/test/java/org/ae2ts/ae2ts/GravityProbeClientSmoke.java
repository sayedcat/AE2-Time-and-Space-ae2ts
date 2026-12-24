package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import Item.ModItem;
import guideme.*;
import guideme.indices.ItemIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.equipment.gravity.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class GravityProbeClientSmoke {
    static int stage=-2,frames;static long deadline;static boolean done,closing;static CompletableFuture<Void> work;
    static StringBuilder report=new StringBuilder();
    static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){
        var mc=Minecraft.getInstance();var future=new CompletableFuture<Void>();work=future;
        mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));future.complete(null);}catch(Throwable t){future.completeExceptionally(t);}});
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.gravityProbeSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(stage==-2&&mc.screen!=null&&mc.getOverlay()==null){stage=-1;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.resizeDisplay();mc.reloadResourcePacks();return;}
            if(stage!=-2&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(stage==-1&&mc.getOverlay()==null){stage=0;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("gravity-probe-results.txt"),"PASSED\n"+report);done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;}
            if(++frames<45)return;frames=0;
            var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));var id=ResourceLocation.parse("ae2ts:gravity_probe.md");
            if(stage==0){server(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();var probe=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(probe,1);p.setItemInHand(InteractionHand.MAIN_HAND,probe);p.teleportTo(p.getX(),200,p.getZ());p.setXRot(-90);GravityProbeControl.update(p);p.getAbilities().flying=true;p.onUpdateAbilities();});stage=1;return;}
            if(stage==1){
                var p=mc.player;check(p.getAbilities().mayfly&&p.getMainHandItem().is(ModItem.GRAVITY_PROBE.get()),"Server-granted flight and item data reach real client");
                p.getAbilities().flying=true;p.setOnGround(false);p.setYRot(0);p.setDeltaMovement(0.4,0.3,-0.4);
                var before=p.position();p.travel(new Vec3(0,0,1));check(Math.abs(p.position().distanceTo(before)-1.6)<1e-5,"Actual local-player travel moves exactly 1.6 blocks");
                check(p.getDeltaMovement().lengthSqr()==0,"Actual flight leaves zero residual momentum");
                before=p.position();p.travel(Vec3.ZERO);check(p.position().equals(before),"Released movement input immediately stops actual flight");
                p.setJumping(true);before=p.position();p.travel(Vec3.ZERO);check(Math.abs(p.getY()-before.y-1.6)<1e-5,"Actual flight ascend is thirty-two blocks per second");p.setJumping(false);
                p.input.shiftKeyDown=true;before=p.position();p.travel(Vec3.ZERO);check(Math.abs(before.y-p.getY()-1.6)<1e-5,"Actual flight descend is thirty-two blocks per second");p.input.shiftKeyDown=false;
                p.setXRot(-90);GravityProbeClient.left(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty(p));stage=2;return;
            }
            if(stage==2){
                check(GravityProbeItem.gravity(mc.player.getMainHandItem())==2&&!mc.player.getAbilities().mayfly,"Actual left-air event packet increments level and revokes probe flight");
                mc.player.setXRot(-90);mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);stage=3;return;
            }
            if(stage==3){
                check(GravityProbeItem.gravity(mc.player.getMainHandItem())==1&&mc.player.getAbilities().mayfly,"Actual right-click item packet decrements level and grants flight");
                var page=guide.getPage(id);check(page!=null,"Guide compiles");var text=page.document().getTextContent();
                check(text.contains("大地也会松开")&&text.contains("32格")&&text.contains("4倍"),"Quote and requested mechanics in guide");
                check(!text.contains("Unhandled")&&!text.contains("Couldn't")&&!text.contains("Unknown item")&&!text.contains("should be"),"No guide diagnostics");
                check(guide.getIndex(ItemIndex.class).get(ResourceLocation.parse("ae2ts:gravity_probe")).pageId().equals(id),"Item opens probe guide");
                var model=mc.getItemRenderer().getModel(ModItem.GRAVITY_PROBE.toStack(),mc.level,mc.player,0);check(!model.getParticleIcon().contents().name().getPath().contains("missing"),"Real item model texture resolves");
                GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(id,null));stage=4;return;
            }
            if(stage==4){check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Actual guide screen opened");try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("gravity-probe-guide-top.png"));}((guideme.internal.screen.GuideScreen)mc.screen).scaledMouseScrolled(280,200,0,-1000);stage=5;return;}
            if(stage==5){try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("gravity-probe-guide-bottom.png"));}closing=true;mc.level.disconnect();mc.disconnect();}
        }catch(Throwable t){Files.writeString(Path.of("gravity-probe-results.txt"),"FAILED stage="+stage+" "+t+"\n"+report);t.printStackTrace();done=true;mc.stop();}
    }
}
