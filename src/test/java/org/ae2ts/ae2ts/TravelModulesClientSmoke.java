package org.ae2ts.ae2ts;

import Item.ModItem;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Isolated resource/creative-tab smoke check; excluded from production. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TravelModulesClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static final StringBuilder report=new StringBuilder();
    private static final String[] NAMES={"第一宇宙速度模块","第二宇宙速度模块","第三宇宙速度模块",
            "最大逃逸速度模块","光子超越模块","超光速模块"};
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    private static class Preview extends Screen {
        Preview(){super(Component.literal("盔甲速度模块 · 实际游戏图标"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void render(GuiGraphics g,int mx,int my,float dt){
            g.fill(0,0,width,height,0xff25292f);g.drawCenteredString(font,title,width/2,18,0xffd4eaf4);
            for(int i=0;i<6;i++){
                int x=(i%3)*width/3+width/6;int y=75+(i/3)*155;
                g.pose().pushPose();g.pose().translate(x-40,y,0);g.pose().scale(5,5,1);
                g.renderItem(ModItem.TRAVEL_ARMOR_MODULES.get(i).toStack(),0,0);g.pose().popPose();
                g.drawCenteredString(font,ModItem.TRAVEL_ARMOR_MODULES.get(i).toStack().getHoverName(),x,y+88,0xffe6edf4);
            }
            g.drawCenteredString(font,Component.literal("冰蓝白细纹 · 银色边框 · 蓝色触点 · 功能待定"),width/2,height-24,0xffafc3d2);
        }
    }
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.travelModulesSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("ModuleCheck",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Client timeout stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;if(++frames<40)return;frames=0;
            if(stage==0){mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();stage=1;return;}
            if(stage==1){
                CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(),true,mc.level.registryAccess());
                check(ModItem.TRAVEL_ARMOR_MODULES.size()==6,"Six module registrations available without AAE loaded");
                for(int i=0;i<6;i++){
                    var item=ModItem.TRAVEL_ARMOR_MODULES.get(i).get();var stack=item.getDefaultInstance();
                    var id=BuiltInRegistries.ITEM.getKey(item);var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
                    check(model!=mc.getModelManager().getMissingModel()&&model.getParticleIcon().contents().name().toString().equals("ae2ts:item/"+id.getPath()),"Actual baked sprite "+id);
                    check(stack.getHoverName().getString().equals(NAMES[i]),"Localized name "+id);
                    check(Ae2ts.EXAMPLE_TAB.get().getDisplayItems().stream().filter(s->s.is(item)).count()==1,"Creative tab contains module once "+id);
                    check(item.getClass()==Item.class&&stack.getMaxStackSize()==64&&!stack.isDamageableItem(),"Plain stackable item "+id);
                }
                mc.setScreen(new Preview());stage=2;return;
            }
            if(stage==2){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("modules-client.png"));}
                Files.writeString(Path.of("result.txt"),report+"PASS six native item renders captured\n");done=true;mc.stop();
            }
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL "+t);done=true;mc.stop();}
    }
}
