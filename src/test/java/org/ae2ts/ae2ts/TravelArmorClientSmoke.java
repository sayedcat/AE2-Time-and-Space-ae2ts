package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.ae2ts.ae2ts.equipment.travel.TravelArmorRegistration;

/** Test-only real client armor rendering; never included in the distributable. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TravelArmorClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    private static class Preview extends Screen {
        Preview(){super(Component.literal("超时空旅行甲胄 · 原版穿戴渲染"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void render(GuiGraphics g,int mx,int my,float dt){
            var mc=Minecraft.getInstance();var p=mc.player;
            g.fill(0,0,width,height,0xff292c2b);g.drawCenteredString(font,title,width/2,16,0xffd5f4ee);
            int scale=Math.min(85,(height-75)/2);
            p.yBodyRot=0;p.yBodyRotO=0;p.setYRot(0);p.yRotO=0;p.yHeadRot=0;p.yHeadRotO=0;p.setXRot(0);p.xRotO=0;
            InventoryScreen.renderEntityInInventoryFollowsAngle(g,width/4-48,42,width/4+48,height-40,scale,0,0,0,p);
            p.yBodyRot=0;p.yBodyRotO=0;p.setYRot(0);p.yRotO=0;p.yHeadRot=0;p.yHeadRotO=0;
            InventoryScreen.renderEntityInInventory(g,width*3/4,height-45,scale,new org.joml.Vector3f(),
                    new org.joml.Quaternionf().rotationZ((float)Math.PI).rotateY(.3F),null,p);
            g.pose().pushPose();g.pose().translate(width/2F-24,height/2F-24,0);g.pose().scale(3,3,1);
            g.renderItem(TravelArmorRegistration.CHESTPLATE.toStack(),0,0);g.pose().popPose();
            g.drawCenteredString(font,Component.literal("原版胸甲模型 · 铁与钻石材质 · 属性待定"),width/2,height-20,0xffc7ccc6);
        }
    }
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.travelArmorSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("ArmorCheck",mc::stop);return;}
            if(started)checkDeadline();
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<35)return;frames=0;
            if(stage==0){
                mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();
                var server=mc.getSingleplayerServer();var id=mc.player.getUUID();work=new CompletableFuture<>();
                server.execute(()->{try{
                    var p=server.getPlayerList().getPlayer(id);p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.setInvulnerable(true);p.setNoGravity(true);
                    for(var slot:EquipmentSlot.values())p.setItemSlot(slot,ItemStack.EMPTY);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,TravelArmorRegistration.CHESTPLATE.toStack());
                    var result=p.gameMode.useItem(p,p.serverLevel(),p.getMainHandItem(),net.minecraft.world.InteractionHand.MAIN_HAND);
                    check(result.consumesAction()&&p.getItemBySlot(EquipmentSlot.CHEST).is(TravelArmorRegistration.CHESTPLATE.get()),"Real integrated-server item use equips");
                    p.inventoryMenu.broadcastChanges();work.complete(null);
                }catch(Throwable t){work.completeExceptionally(t);}});stage=1;return;
            }
            if(stage==1){
                if(!mc.player.getItemBySlot(EquipmentSlot.CHEST).is(TravelArmorRegistration.CHESTPLATE.get()))return;
                check(true,"Chest equipment synchronized to actual client");
                var stack=TravelArmorRegistration.CHESTPLATE.toStack();var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
                check(model!=mc.getModelManager().getMissingModel()&&model.getParticleIcon().contents().name().toString().equals("ae2ts:item/hyperspacetime_travel_chestplate"),"Actual baked item sprite resolves");
                var texture=TravelArmorRegistration.MATERIAL.get().layers().getFirst().texture(false);
                check(texture.equals(ResourceLocation.parse("ae2ts:textures/models/armor/hyperspacetime_travel_layer_1.png"))
                        &&mc.getResourceManager().getResource(texture).isPresent(),"Native armor layer resolves installed custom texture");
                mc.getTextureManager().bindForSetup(texture);
                check(stack.getHoverName().getString().equals("超时空旅行甲胄"),"Chinese name resolves");
                CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(),true,mc.level.registryAccess());
                check(Ae2ts.EXAMPLE_TAB.get().getDisplayItems().stream().filter(s->s.is(stack.getItem())).count()==1,"Creative tab exposes chestplate exactly once");
                mc.setScreen(new Preview());stage=2;return;
            }
            if(stage==2){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("armor-client.png"));}
                Files.writeString(Path.of("result.txt"),report+"PASS native front/back armor render captured\n");done=true;mc.stop();
            }
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL stage="+stage+" "+t);done=true;mc.stop();}
    }
    private static void checkDeadline(){if(System.nanoTime()>deadline)throw new AssertionError("Client timeout stage "+stage);}
}
