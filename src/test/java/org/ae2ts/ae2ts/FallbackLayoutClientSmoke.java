package org.ae2ts.ae2ts;

import appeng.api.stacks.AEItemKey;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
import appeng.core.definitions.AEBlocks;
import appeng.core.localization.GuiText;
import appeng.menu.me.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.nio.file.*;
import java.util.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class FallbackLayoutClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CraftConfirmMenu menu;private static CraftConfirmScreen screen;
    private static String report="";
    private static void check(boolean value,String text){if(!value)throw new AssertionError(text);}
    private static void capture(String name)throws Exception{
        var mc=Minecraft.getInstance();
        try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name));}
    }
    private static void nativePlan(boolean simulation){
        menu.setPlan(new CraftingPlanSummary(6032,simulation,List.of(
            new CraftingPlanSummaryEntry(AEItemKey.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),simulation?499:0,1,1000),
            new CraftingPlanSummaryEntry(AEItemKey.of(Items.DIAMOND),0,3500,0),
            new CraftingPlanSummaryEntry(AEItemKey.of(Items.NETHERRACK),0,500,0))));
    }
    private static void verifyNative(){
        check(!TimePlanningSkin.active(menu),"Native summary overrides stale pending state");
        check(screen.getXSize()==238&&screen.getYSize()==206,"Native panel size");
        var style=StyleManager.loadStyleDoc("/screens/craft_confirm.json");
        for(var id:List.of("start","selectCpu","cancel")){
            Button button=null;
            if(id.equals("cancel"))button=screen.children().stream().filter(x->x instanceof Button b&&b.getMessage().equals(GuiText.Cancel.text())).map(x->(Button)x).findFirst().orElseThrow();
            else try{var field=CraftConfirmScreen.class.getDeclaredField(id.equals("selectCpu")?"selectCPU":"start");field.setAccessible(true);button=(Button)field.get(screen);}catch(Exception e){throw new RuntimeException(e);}
            var s=style.getWidget(id);var pos=s.resolve(new net.minecraft.client.renderer.Rect2i(screen.getGuiLeft(),screen.getGuiTop(),238,206));
            check(button.getX()==pos.getX()&&button.getY()==pos.getY(),id+" original anchor");
            check(button.getWidth()==s.getWidth()&&button.getHeight()==s.getHeight(),id+" restored actual widget size");
            check(button.getX()+button.getWidth()<=screen.getGuiLeft()+238,id+" fits panel");
        }
        check(style.getWidget("selectCpu").getTop()==null,"Shared native style still uses bottom anchoring");
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.fallbackLayoutSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(++frames<15)return;frames=0;
            if(stage==0){
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,AEBlocks.INTERFACE.block().defaultBlockState());
                menu=new CraftConfirmMenu(70,mc.player.getInventory(),host);
                ((TimePlanningMenu)menu).ae2ts$planningState(2);mc.player.containerMenu=menu;
                screen=new CraftConfirmScreen(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json"));mc.setScreen(screen);stage++;return;
            }
            if(stage==1){check(TimePlanningSkin.active(menu),"Pending uses chronology");capture("pending.png");nativePlan(true);stage++;return;}
            if(stage==2){verifyNative();capture("fallback.png");report+="PASS pending chronology -> native simulation restores anchors, sizes, bounds\n";
                menu.setPlan(null);((TimePlanningMenu)menu).ae2ts$planningState(2);stage++;return;}
            if(stage==3){check(TimePlanningSkin.active(menu),"Chronology reentry");
                menu.setPlan(new ExactPlanSummary(ExactCount.of(32),"1",false,List.of(new ExactPlanSummary.Entry(AEItemKey.of(Items.DIAMOND),ExactCount.ONE,ExactCount.ZERO,ExactCount.ONE))).asTimePlan());stage++;return;}
            if(stage==4){check(TimePlanningSkin.active(menu),"Ready chronology");capture("chronology.png");nativePlan(false);stage++;return;}
            if(stage==5){verifyNative();capture("native-ready.png");
                screen.resize(mc,320,240);verifyNative();screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());verifyNative();
                report+="PASS ready chronology -> native ready, repeated switch and resize\n";stage++;return;}
            if(stage==6){Files.writeString(Path.of("result.txt"),report);done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
