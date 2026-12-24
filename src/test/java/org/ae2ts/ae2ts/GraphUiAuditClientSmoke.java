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
public final class GraphUiAuditClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static int sounds;
    @SubscribeEvent public static void sound(net.neoforged.neoforge.client.event.sound.PlaySoundEvent event){if(event.getName().equals("ui.button.click"))sounds++;}
    private static CycleGraphScreen screen;private static CraftConfirmMenu menu;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static IPatternDetails pattern(net.minecraft.world.item.Item input,long count,long output){
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(input),count)),List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),output))),Minecraft.getInstance().level);
    }
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.graphUiAuditSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            check(System.nanoTime()<deadline,"Client deadline");if(++frames<25)return;frames=0;
            if(stage==0){mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();stage++;return;}
            if(stage==1){
                var block=appeng.core.definitions.AEBlocks.INTERFACE.block();var host=(appeng.blockentity.misc.InterfaceBlockEntity)block.newBlockEntity(BlockPos.ZERO,block.defaultBlockState());
                menu=new CraftConfirmMenu(83,mc.player.getInventory(),host);mc.player.containerMenu=menu;
                var ore=pattern(Items.IRON_ORE,1,1);var nuggets=pattern(Items.IRON_ORE,2,1);var blocks=pattern(Items.IRON_BLOCK,1,9);
                var iron=AEItemKey.of(Items.IRON_INGOT);var plan=new ExactCraftingPlan(iron,ExactCount.of(64722374),ExactCount.of(128),Map.of(AEItemKey.of(Items.IRON_ORE),ExactCount.of(18)),Map.of(),Map.of(),Map.of(ore,ExactCount.of(64722374)),Map.of(),false);
                var graph=PlanCycleGraph.from(plan,key->List.of(ore,nuggets,blocks));menu.setPlan(ExactPlanSummary.from(plan,"18",graph).asTimePlan());
                var parent=new CraftConfirmScreen(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json"));mc.setScreen(parent);
                screen=new CycleGraphScreen(parent,graph);parent.switchToScreen(screen);stage++;return;
            }
            if(stage==2){
                capture("three-iron-branches");
                var edgeCache=CycleGraphScreen.class.getDeclaredField("edgeText");edgeCache.setAccessible(true);
                check(((Map<?,?>)edgeCache.get(screen)).values().stream().map(v->(String[])v).anyMatch(v->v[0].contains("64.72M")&&v[1].contains("64722374")),"Compact quantities retain full hover digits");
                int soundBefore=sounds;screen.mouseClicked(screen.graphWidth()-90,5,0);check(sounds==soundBefore,"Header outside actual button is silent");
                screen.mouseClicked(screen.graphWidth()-90,20,0);check(sounds==soundBefore+1,"Fit click emits exactly one native sound");
                screen.mouseClicked(10,100,0);screen.mouseDragged(12,102,0,2,2);screen.mouseReleased(12,102,0);check(sounds==soundBefore+1,"Pan remains silent");var labels=CycleGraphScreen.class.getDeclaredField("amountLabels");labels.setAccessible(true);
                var values=(List<?>)labels.get(screen);check(values.size()==3,"Every recipe has a distinct editable output label");
                Object label=null;for(var value:values){var m=value.getClass().getDeclaredMethod("recipe");m.setAccessible(true);if(((PlanCycleGraph.Recipe)m.invoke(value)).executions().equals("0")){label=value;break;}}
                check(label!=null,"Unused route label exists");var x=label.getClass().getDeclaredMethod("x");var y=label.getClass().getDeclaredMethod("y");x.setAccessible(true);y.setAccessible(true);
                int soundsBeforeLabel=sounds;check(screen.mouseClicked((int)x.invoke(label)+1,(int)y.invoke(label)+1,0),"Unused branch amount opens editor");
                var box=CycleGraphScreen.class.getDeclaredField("branchAmount");box.setAccessible(true);var edit=(net.minecraft.client.gui.components.EditBox)box.get(screen);
                check(sounds==soundsBeforeLabel+1,"Branch click plays exactly once");check(edit.getValue().equals("0"),"Unused branch starts at zero instead of invalid quantity");edit.setValue("9");stage++;return;
            }
            if(stage==3){capture("unused-branch-editor");screen.keyPressed(256,0,0);
                var iron=AEItemKey.of(Items.IRON_INGOT);var editor=screen.patternEditor();editor.openAt(iron);
                var active=CycleGraphScreen.class.getDeclaredField("editing");active.setAccessible(true);active.setBoolean(screen,true);
                var selected=pattern(Items.GOLD_INGOT,12000,64).getDefinition().toStack();
                PlanningPatternClient.select(screen.getParent(),iron);
                PlanningPatternClient.receive(new PlanningPatternNetwork.Response(menu.containerId,new PlanningPatterns.View(1,iron,false,0,0,2,0,List.of(new PlanningPatterns.Entry(0,selected,"Provider1"),new PlanningPatterns.Entry(1,pattern(Items.DIAMOND,2,64).getDefinition().toStack(),"Provider2")),List.of(),false)));
                stage++;return;
            }
            if(stage==4){
                var editor=screen.patternEditor();check(editor.ready(),"Response displays first readable pattern");
                var origin=GraphPatternEditor.class.getDeclaredMethod("origin");origin.setAccessible(true);var at=(double[])origin.invoke(editor);
                check(at[2]>=.8,"Editor remains readable at fit zoom");capture("readable-editor");
                int before=sounds;
                editor.click(at[0]+55*at[2],at[1]+76*at[2],0);check(sounds==before,"Blank pagination area stays silent");
                var selected=GraphPatternEditor.class.getDeclaredField("selected");selected.setAccessible(true);check(((PlanningPatterns.Entry)selected.get(editor)).handle()==0,"Blank pagination does not switch pattern");
                editor.click(at[0]+115*at[2],at[1]+76*at[2],0);check(sounds==before+1&&((PlanningPatterns.Entry)selected.get(editor)).handle()==1,"Next button selects once with one sound");
                editor.click(at[0]+7*at[2],at[1]+76*at[2],0);check(((PlanningPatterns.Entry)selected.get(editor)).handle()==0,"Previous works after refreshed entries");
                editor.click(at[0]+54*at[2],at[1]+13*at[2],0);
                var inputs=GraphPatternEditor.class.getDeclaredField("inputs");inputs.setAccessible(true);var slots=(List<net.minecraft.world.item.ItemStack>)inputs.get(editor);
                check(GenericStack.fromItemStack(slots.getFirst()).amount()==12000,"Selecting third slot never clears input due to overlapping clear icon");
                editor.click(at[0]+134*at[2],at[1]+62*at[2],0);check(((List<net.minecraft.world.item.ItemStack>)inputs.get(editor)).stream().allMatch(net.minecraft.world.item.ItemStack::isEmpty),"Dedicated clear button clears ghost slots only");
                stage++;return;
            }
            if(stage==5){capture("cleared-editor");screen.keyPressed(256,0,0);screen.resize(mc,480,300);stage++;return;}
            if(stage==6){capture("small-branches");screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());screen.onClose();check(mc.player.containerMenu==menu,"Closing graph preserves menu");Files.writeString(Path.of("result.txt"),"PASS native click sound one per action / silent drag and empty header / parallel direct arrows and compact full labels / readable editor / next previous precise hitboxes / clear outside inputs / small resize\n");done=true;mc.stop();}
        }catch(Throwable failure){failure.printStackTrace();Files.writeString(Path.of("result.txt"),"FAIL stage="+stage+" "+failure);done=true;mc.stop();}
    }
}
