package org.ae2ts.ae2ts;

import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
import appeng.core.definitions.AEBlocks;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.client.Minecraft;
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
public final class GraphAmountClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CraftConfirmScreen parent;private static CraftConfirmMenu menu;private static ExactPlanSummary summary;
    private static String report="";
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}}
    private static GenericStack s(net.minecraft.world.item.Item i,long n){return new GenericStack(AEItemKey.of(i),n);}
    private static ExactPlanSummary summary(){
        var mc=Minecraft.getInstance();var a=AEItemKey.of(Items.DIAMOND);var b=AEItemKey.of(Items.EMERALD);var c=AEItemKey.of(Items.AMETHYST_SHARD);var fuel=AEItemKey.of(Items.REDSTONE);
        var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.EMERALD,2))),mc.level);
        var q=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.EMERALD,2)),List.of(s(Items.AMETHYST_SHARD,1))),mc.level);
        var r=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.AMETHYST_SHARD,1)),List.of(s(Items.DIAMOND,2))),mc.level);
        var tasks=new LinkedHashMap<IPatternDetails,ExactCount>();tasks.put(p,ExactCount.of(10));tasks.put(q,ExactCount.of(10));tasks.put(r,ExactCount.of(10));
        var plan=new ExactCraftingPlan(a,ExactCount.of(10),ExactCount.of(128),Map.of(a,ExactCount.ONE,fuel,ExactCount.of(10)),Map.of(),Map.of(),tasks,Map.of(a,ExactCount.ONE),false,Map.of(),Set.of(),List.of(ExactSchedule.repeat(List.of(ExactSchedule.step(p,ExactCount.ONE),ExactSchedule.step(q,ExactCount.ONE),ExactSchedule.step(r,ExactCount.ONE)),ExactCount.of(10))));
        return ExactPlanSummary.from(plan,"10").asTimePlan();
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.graphAmountSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(++frames<15)return;frames=0;
            if(stage==0){mc.options.guiScale().set(2);mc.resizeDisplay();
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,AEBlocks.INTERFACE.block().defaultBlockState());
                menu=new CraftConfirmMenu(71,mc.player.getInventory(),host);mc.player.containerMenu=menu;((TimePlanningMenu)menu).ae2ts$planningState(2);
                summary=summary();menu.setPlan(summary);parent=new CraftConfirmScreen(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json"));mc.setScreen(parent);stage++;return;
            }
            if(stage==1){capture("confirm.png");int x=parent.getGuiLeft()+parent.getXSize()-140,y=parent.getGuiTop()+parent.getYSize()-20;
                check(parent.mouseClicked(x,y,0),"Cycle button click handled");check(mc.screen instanceof CycleGraphScreen,"Button opens separate full-screen graph");check(mc.player.containerMenu==menu,"Opening graph preserves menu");stage++;return;}
            if(stage==2){var screen=(CycleGraphScreen)mc.screen;
                var lf=CycleGraphScreen.class.getDeclaredField("amountLabels");lf.setAccessible(true);var labels=(List<?>)lf.get(screen);check(!labels.isEmpty(),"Real recipe totals have clickable labels");
                var label=labels.getFirst();var xf=label.getClass().getDeclaredMethod("x");xf.setAccessible(true);var yf=label.getClass().getDeclaredMethod("y");yf.setAccessible(true);int x=(int)xf.invoke(label),y=(int)yf.invoke(label);
                check(screen.mouseClicked(x+2,y+2,0),"Click edge quantity opens editor");var ef=CycleGraphScreen.class.getDeclaredField("amountEditing");ef.setAccessible(true);check(ef.get(screen)!=null,"Quantity editor remains alongside graph");stage=21;return;
            }
            if(stage==21){var screen=(CycleGraphScreen)mc.screen;var ef=CycleGraphScreen.class.getDeclaredField("amountEditing");ef.setAccessible(true);capture("graph-amount.png");
                screen.keyPressed(256,0,0);check(ef.get(screen)==null,"Escape cancels only amount edit");check(mc.screen==screen&&mc.player.containerMenu==menu,"Graph and menu retained");stage=3;return;
            }
            if(stage==3){var screen=(CycleGraphScreen)mc.screen;screen.onClose();check(mc.screen==parent,"Return to original order");Files.writeString(Path.of("graph-amount-result.txt"),"PASSED real graph labels, clickable amount editor, escape preserves graph/menu, parent return. Server submission tested separately.");done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("graph-amount-result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
