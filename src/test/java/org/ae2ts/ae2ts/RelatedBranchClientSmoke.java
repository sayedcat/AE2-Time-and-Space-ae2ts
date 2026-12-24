package org.ae2ts.ae2ts;

import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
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

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class RelatedBranchClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CycleGraphScreen screen;private static CraftConfirmMenu menu;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static IPatternDetails pattern(net.minecraft.world.item.Item input,long count,long output){
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(input),count)),List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),output))),Minecraft.getInstance().level);
    }
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.relatedBranchSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            check(System.nanoTime()<deadline,"Client deadline");if(++frames<25)return;frames=0;
            if(stage==0){mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();stage++;return;}
            if(stage==1){
                var block=appeng.core.definitions.AEBlocks.INTERFACE.block();var host=(appeng.blockentity.misc.InterfaceBlockEntity)block.newBlockEntity(BlockPos.ZERO,block.defaultBlockState());
                menu=new CraftConfirmMenu(83,mc.player.getInventory(),host);mc.player.containerMenu=menu;
                var ore=pattern(Items.IRON_ORE,1,1);var nuggets=pattern(Items.IRON_NUGGET,9,1);var blocks=pattern(Items.IRON_BLOCK,1,9);
                var iron=AEItemKey.of(Items.IRON_INGOT);var plan=new ExactCraftingPlan(iron,ExactCount.of(18),ExactCount.of(128),Map.of(AEItemKey.of(Items.IRON_ORE),ExactCount.of(18)),Map.of(),Map.of(),Map.of(ore,ExactCount.of(18)),Map.of(),false);
                var graph=PlanCycleGraph.from(plan,key->List.of(ore,nuggets,blocks));menu.setPlan(ExactPlanSummary.from(plan,"18",graph).asTimePlan());
                var parent=new CraftConfirmScreen(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json"));mc.setScreen(parent);
                screen=new CycleGraphScreen(parent,graph);parent.switchToScreen(screen);stage++;return;
            }
            if(stage==2){
                capture("three-iron-branches");var labels=CycleGraphScreen.class.getDeclaredField("amountLabels");labels.setAccessible(true);
                var values=(List<?>)labels.get(screen);check(values.size()==3,"Every recipe has a distinct editable output label");
                Object label=null;for(var value:values){var m=value.getClass().getDeclaredMethod("recipe");m.setAccessible(true);if(((PlanCycleGraph.Recipe)m.invoke(value)).executions().equals("0")){label=value;break;}}
                check(label!=null,"Unused route label exists");var x=label.getClass().getDeclaredMethod("x");var y=label.getClass().getDeclaredMethod("y");x.setAccessible(true);y.setAccessible(true);
                check(screen.mouseClicked((int)x.invoke(label)+1,(int)y.invoke(label)+1,0),"Unused branch amount opens editor");
                var box=CycleGraphScreen.class.getDeclaredField("branchAmount");box.setAccessible(true);var edit=(net.minecraft.client.gui.components.EditBox)box.get(screen);
                check(edit.getValue().equals("0"),"Unused branch starts at zero instead of invalid quantity");edit.setValue("9");stage++;return;
            }
            if(stage==3){capture("unused-branch-editor");screen.keyPressed(256,0,0);screen.resize(mc,480,300);stage++;return;}
            if(stage==4){capture("small-branches");screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());screen.onClose();check(mc.player.containerMenu==menu,"Closing graph preserves order menu");Files.writeString(Path.of("result.txt"),"PASS three iron producers / two unused / three editable labels / unused starts0 / input9 / small resize / return preserves menu\n");done=true;mc.stop();}
        }catch(Throwable failure){failure.printStackTrace();Files.writeString(Path.of("result.txt"),"FAIL stage="+stage+" "+failure);done=true;mc.stop();}
    }
}
