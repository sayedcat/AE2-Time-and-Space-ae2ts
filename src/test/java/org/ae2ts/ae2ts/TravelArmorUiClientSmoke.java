package org.ae2ts.ae2ts;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.equipment.travel.*;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TravelArmorUiClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    private static void capture(String name)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    private static void key(int code){KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(code));TravelArmorClient.tick(new ClientTickEvent.Post());}
    private static void equip(boolean value){var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var id=mc.player.getUUID();work=new CompletableFuture<>();
        server.execute(()->{try{var p=server.getPlayerList().getPlayer(id);p.closeContainer();
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setInvulnerable(true);p.setNoGravity(true);
            p.setItemSlot(EquipmentSlot.CHEST,value?TravelArmorRegistration.CHESTPLATE.toStack():ItemStack.EMPTY);
            p.inventoryMenu.broadcastChanges();work.complete(null);
        }catch(Throwable t){work.completeExceptionally(t);}});
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.travelArmorUiSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("ArmorUiCheck",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<35)return;frames=0;
            if(stage==0){
                mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();
                equip(true);stage=1;return;
            }
            if(stage==1){
                if(!TravelArmorClient.wearingArmor())return;mc.setScreen(null);
                check(java.util.Arrays.stream(mc.options.keyMappings).anyMatch(k->k==TravelArmorClient.OPEN_CONFIG),"Key mapping registered in controls");
                check(TravelArmorClient.OPEN_CONFIG.getDefaultKey().getValue()==GLFW.GLFW_KEY_H,"Default H binding");
                key(GLFW.GLFW_KEY_H);check(mc.screen instanceof TravelArmorConfigScreen,"Native key click opens worn chestplate configuration");
                var screen=(TravelArmorConfigScreen)mc.screen;
                check(!screen.isPauseScreen()&&screen.getTitle().getString().equals("超时空旅行甲胄配置"),"Localized non-pausing configuration screen");
                check(screen.children().stream().filter(c->c instanceof Button).count()==10,"Seven module rows, gravity controls and close button");
                stage=2;return;
            }
            if(stage==2){
                var screen=(TravelArmorConfigScreen)mc.screen;
                capture("armor-config");
                for(var child:screen.children())if(child instanceof Button b&&b.getMessage().getString().equals("超光速模块"))b.onPress();
                screen.resize(mc,360,200);stage=3;return;
            }
            if(stage==3){
                var screen=(TravelArmorConfigScreen)mc.screen;
                for(var child:screen.children())if(child instanceof Button b)check(b.getX()>=0&&b.getY()>=0&&b.getX()+b.getWidth()<=screen.width&&b.getY()+b.getHeight()<=screen.height,"Button fits smaller screen");
                capture("armor-config-small");screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                screen.keyPressed(GLFW.GLFW_KEY_H,0,0);check(mc.screen==null,"H closes configuration");
                mc.setScreen(new ChatScreen(""));key(GLFW.GLFW_KEY_H);check(mc.screen instanceof ChatScreen,"Chat is not replaced by armor hotkey");mc.setScreen(null);
                TravelArmorClient.OPEN_CONFIG.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_J));KeyMapping.resetMapping();
                key(GLFW.GLFW_KEY_H);check(mc.screen==null,"Old H key stops opening after remap");key(GLFW.GLFW_KEY_J);check(mc.screen instanceof TravelArmorConfigScreen,"Remapped J opens configuration");
                mc.screen.keyPressed(GLFW.GLFW_KEY_J,0,0);check(mc.screen==null,"Remapped J also closes");
                TravelArmorClient.OPEN_CONFIG.setKey(TravelArmorClient.OPEN_CONFIG.getDefaultKey());KeyMapping.resetMapping();
                key(GLFW.GLFW_KEY_H);equip(false);stage=4;return;
            }
            if(stage==4){
                if(TravelArmorClient.wearingArmor())return;
                check(mc.screen==null,"Removing chestplate closes open screen");key(GLFW.GLFW_KEY_H);check(mc.screen==null,"Without worn chestplate H does not open");
                check(mc.player.getArmorValue()==0,"UI does not add combat attributes");
                Files.writeString(Path.of("result.txt"),report+"PASS completed\n");done=true;mc.stop();
            }
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL stage="+stage+" "+t);done=true;mc.stop();}
    }
}
