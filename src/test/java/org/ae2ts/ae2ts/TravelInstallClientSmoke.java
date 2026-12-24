package org.ae2ts.ae2ts;

import Item.ModItem;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.equipment.travel.*;
import org.ae2ts.ae2ts.equipment.gravity.*;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TravelInstallClientSmoke {
    private static boolean started,done;private static int stage,frames,tier;private static long deadline;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> f){var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var id=mc.player.getUUID();work=new CompletableFuture<>();server.execute(()->{try{f.accept(server.getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    private static ItemStack armor(){return Minecraft.getInstance().player.getItemBySlot(EquipmentSlot.CHEST);}
    private static int count(Item item){var inv=Minecraft.getInstance().player.getInventory();int n=0;for(int i=0;i<inv.getContainerSize();i++)if(inv.getItem(i).is(item))n+=inv.getItem(i).getCount();return n;}
    private static void click(int index){
        var screen=(TravelArmorConfigScreen)Minecraft.getInstance().screen;var name=TravelArmorModules.module(index).getDefaultInstance().getHoverName().getString();
        for(var child:screen.children())if(child instanceof Button b&&b.getMessage().getString().equals(name)){
            check(b.active,"Module button enabled "+index);check(screen.mouseClicked(b.getX()+8,b.getY()+8,0),"Native mouse click accepted "+index);screen.mouseReleased(b.getX()+8,b.getY()+8,0);return;
        }throw new AssertionError("Button missing "+index);
    }
    private static void capture(String name)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.travelInstallSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("TravelInstallCheck",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage="+stage+" tier="+tier);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<30)return;frames=0;
            if(stage==0){
                mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();
                server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setInvulnerable(true);p.getInventory().clearContent();p.setItemSlot(EquipmentSlot.CHEST,TravelArmorRegistration.CHESTPLATE.toStack());
                    for(int i=0;i<6;i++)p.getInventory().setItem(i,new ItemStack(TravelArmorModules.module(i),2));
                    var probe=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(probe,1);p.getInventory().setItem(8,probe);
                    p.connection.teleport(p.getX(),230,p.getZ(),0,0);p.setNoGravity(true);p.inventoryMenu.broadcastChanges();});stage=1;return;
            }
            if(stage==1){
                if(!TravelArmorClient.wearingArmor()||count(ModItem.GRAVITY_PROBE.get())!=1)return;
                mc.setScreen(null);KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_H));TravelArmorClient.tick(new ClientTickEvent.Post());
                check(mc.screen instanceof TravelArmorConfigScreen,"H opens real installation UI");click(6);stage=2;return;
            }
            if(stage==2){
                if(!TravelArmorModules.hasProbe(armor()))return;
                check(count(ModItem.GRAVITY_PROBE.get())==0&&mc.player.getAbilities().mayfly,"Real UI packet consumes probe and grants synchronized flight");
                click(0);tier=0;stage=3;return;
            }
            if(stage==3){
                if(TravelArmorModules.tier(armor())!=tier)return;
                check(TravelArmorModules.hasProbe(armor())&&TravelArmorModules.gravity(armor())==1,"Probe retained while installing speed tier "+tier);
                for(int i=0;i<6;i++)check(count(TravelArmorModules.module(i))==(i==tier?1:2),"Synchronized material conservation "+tier+"/"+i);
                // Exercise the injected production player travel, not just the motion helper.
                var p=mc.player;p.getAbilities().flying=true;p.setOnGround(false);p.setYRot(0);p.setJumping(false);p.input.shiftKeyDown=false;
                var before=p.position();p.travel(new Vec3(1,0,1));
                check(Math.abs(p.position().distanceTo(before)-TravelArmorModules.flightSpeed(tier)/20)<1e-5,"Actual injected diagonal flight speed tier "+tier);
                before=p.position();p.travel(Vec3.ZERO);check(p.position().equals(before),"No residual flight momentum tier "+tier);
                if(tier<5){click(++tier);return;}
                capture("installed-modules");
                var screen=(TravelArmorConfigScreen)mc.screen;screen.resize(mc,360,200);stage=4;return;
            }
            if(stage==4){
                var screen=(TravelArmorConfigScreen)mc.screen;
                for(var child:screen.children())if(child instanceof Button b)check(b.getY()+b.getHeight()<=200,"Seven rows and controls fit small screen");
                capture("installed-modules-small");screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                for(var child:screen.children())if(child instanceof Button b&&b.getMessage().getString().equals("+")){
                    check(b.active,"Installed gravity adjustment enabled");screen.mouseClicked(b.getX()+4,b.getY()+4,0);screen.mouseReleased(b.getX()+4,b.getY()+4,0);break;
                }
                stage=5;return;
            }
            if(stage==5){
                if(TravelArmorModules.gravity(armor())!=2)return;
                check(!mc.player.getAbilities().mayfly,"Actual gravity control packet disables owned flight above level one");
                server(p->{p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});stage=6;return;
            }
            if(stage==6){
                if(TravelArmorClient.wearingArmor())return;check(mc.screen==null,"Removing armor closes installation UI");
                Files.writeString(Path.of("result.txt"),report+"PASS completed\n");done=true;mc.stop();
            }
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL stage="+stage+" tier="+tier+" "+t);done=true;mc.stop();}
    }
}
