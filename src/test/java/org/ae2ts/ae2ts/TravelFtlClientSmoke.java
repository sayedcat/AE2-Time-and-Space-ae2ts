package org.ae2ts.ae2ts;

import Item.ModItem;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.equipment.travel.*;
import org.ae2ts.ae2ts.equipment.gravity.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TravelFtlClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> f){var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var id=mc.player.getUUID();work=new CompletableFuture<>();server.execute(()->{try{f.accept(server.getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    private static void capture(String s)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(s+".png"));}}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.ftlSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("FtlCheck",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;frames=0;
            if(stage==0){
                mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();mc.setScreen(null);
                server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getInventory().clearContent();p.setInvulnerable(true);p.setNoGravity(true);p.connection.teleport(p.getX(),230,p.getZ(),0,0);
                    p.setItemSlot(EquipmentSlot.CHEST,TravelArmorRegistration.CHESTPLATE.toStack());
                    p.getInventory().setItem(0,new ItemStack(TravelArmorModules.module(5)));var probe=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(probe,1);p.getInventory().setItem(1,probe);
                    TravelArmorModules.handle(p,5,p.getItemBySlot(EquipmentSlot.CHEST).copy());TravelArmorModules.handle(p,6,p.getItemBySlot(EquipmentSlot.CHEST).copy());
                    p.setOnGround(false);p.getAbilities().flying=true;p.onUpdateAbilities();for(int i=0;i<60;i++)TravelFtlFlight.advance(p);
                });stage=1;return;
            }
            if(stage==1){
                if(!TravelFtlFlight.active(mc.player)||TravelFtlClient.speed().intValue()<8)return;
                check(TravelFtlClient.speed().intValue()==8,"Real server speed payload reaches client after one fourfold interval");
                var p=mc.player;p.setOnGround(false);p.setJumping(false);p.input.shiftKeyDown=false;p.setYRot(0);
                var before=p.position();p.travel(new Vec3(0,0,1));check(Math.abs(p.position().distanceTo(before)-0.4)<1e-5,"Actual player travel uses quadrupled 8 blocks/s speed");
                server(sp->{for(int i=0;i<300;i++)TravelFtlFlight.advance(sp);});stage=2;return;
            }
            if(stage==2){
                if(TravelFtlFlight.warning(TravelFtlClient.speed())!=1)return;
                check(true,"Escape threshold state synchronized from real server");capture("ftl-escape-hud");
                server(sp->{for(int i=0;i<120;i++)TravelFtlFlight.advance(sp);});stage=3;return;
            }
            if(stage==3){
                if(TravelFtlFlight.warning(TravelFtlClient.speed())!=2)return;
                check(true,"Light threshold state synchronized and replaces previous warning");capture("ftl-light-hud");
                server(sp->{sp.getAbilities().flying=false;sp.onUpdateAbilities();TravelFtlFlight.advance(sp);});stage=4;return;
            }
            if(stage==4){
                if(mc.player.getAbilities().flying)return;
                check(TravelFtlClient.speed().intValue()==2&&TravelFtlFlight.warning(TravelFtlClient.speed())==0,"Stopping resets speed and clears warning");
                Files.writeString(Path.of("result.txt"),report+"PASS completed\n");done=true;mc.stop();
            }
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL stage="+stage+" "+t);done=true;mc.stop();}
    }
}
