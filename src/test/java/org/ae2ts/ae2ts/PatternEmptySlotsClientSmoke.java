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
public final class PatternEmptySlotsClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CycleGraphScreen screen;private static CraftConfirmMenu menu;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static IPatternDetails pattern(net.minecraft.world.item.Item input,long count,long output){
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(input),count)),List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),output))),Minecraft.getInstance().level);
    }
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.patternEmptySlotsSmoke"))return;var mc=Minecraft.getInstance();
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
                var editor=screen.patternEditor();var iron=AEItemKey.of(Items.IRON_INGOT);
                editor.openAt(iron);var active=CycleGraphScreen.class.getDeclaredField("editing");active.setAccessible(true);active.setBoolean(screen,true);
                var in=new ArrayList<GenericStack>(Collections.nCopies(81,null));var out=new ArrayList<GenericStack>(Collections.nCopies(27,null));
                in.set(0,new GenericStack(AEItemKey.of(appeng.core.definitions.AEItems.CERTUS_QUARTZ_CRYSTAL.asItem()),16));
                in.set(1,new GenericStack(AEItemKey.of(appeng.core.definitions.AEItems.CERTUS_QUARTZ_DUST.asItem()),16));
                in.set(2,new GenericStack(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),5000));
                out.set(0,new GenericStack(iron,64));
                var encoded=PatternDetailsHelper.encodeProcessingPattern(in,out);
                var load=GraphPatternEditor.class.getDeclaredMethod("load",PlanningPatterns.Entry.class);load.setAccessible(true);
                load.invoke(editor,new PlanningPatterns.Entry(0,encoded,"Padded terminal pattern"));
                check(editor.ready()&&!editor.isCrafting(),"81/27 stored slots with only3/1 occupied open correctly");
                var inputs=GraphPatternEditor.class.getDeclaredField("inputs");var outputs=GraphPatternEditor.class.getDeclaredField("outputs");inputs.setAccessible(true);outputs.setAccessible(true);
                var displayedIn=(List<net.minecraft.world.item.ItemStack>)inputs.get(editor);var displayedOut=(List<net.minecraft.world.item.ItemStack>)outputs.get(editor);
                for(int i=0;i<3;i++)check(GenericStack.fromItemStack(displayedIn.get(i)).equals(in.get(i)),"Input and fluid quantities preserved "+i);
                check(GenericStack.fromItemStack(displayedOut.getFirst()).equals(out.getFirst()),"Output64 preserved");
                var saved=PlanningPatternEdit.encode(encoded,displayedIn,displayedOut,false,false,mc.level);
                var decoded=PatternDetailsHelper.decodePattern(saved,mc.level);
                check(decoded!=null&&decoded.getOutputs().getFirst().amount()==64&&decoded.getInputs().length==3,"Save re-encodes actual padded recipe without losing inputs");
                stage++;return;
            }
            if(stage==3){capture("padded-pattern-editor");
                var editor=screen.patternEditor();var load=GraphPatternEditor.class.getDeclaredMethod("load",PlanningPatterns.Entry.class);load.setAccessible(true);
                var in=new ArrayList<GenericStack>(Collections.nCopies(81,null));var out=new ArrayList<GenericStack>(Collections.nCopies(27,null));
                in.set(0,new GenericStack(AEItemKey.of(Items.IRON_INGOT),1));in.set(9,new GenericStack(AEItemKey.of(Items.GOLD_INGOT),2));out.set(0,new GenericStack(AEItemKey.of(Items.DIAMOND),1));
                load.invoke(editor,new PlanningPatterns.Entry(1,PatternDetailsHelper.encodeProcessingPattern(in,out),"Actually occupied tenth slot"));
                check(!editor.ready(),"Actual tenth occupied input cannot silently disappear");
                in.set(9,null);out.set(3,new GenericStack(AEItemKey.of(Items.EMERALD),1));
                load.invoke(editor,new PlanningPatterns.Entry(2,PatternDetailsHelper.encodeProcessingPattern(in,out),"Actually occupied fourth output"));
                check(!editor.ready(),"Actual fourth output cannot silently disappear");
                out.set(3,null);in.set(8,new GenericStack(AEItemKey.of(Items.GOLD_INGOT),2));
                load.invoke(editor,new PlanningPatterns.Entry(3,PatternDetailsHelper.encodeProcessingPattern(in,out),"Sparse slot8"));
                var field=GraphPatternEditor.class.getDeclaredField("inputs");field.setAccessible(true);var slots=(List<net.minecraft.world.item.ItemStack>)field.get(editor);
                check(editor.ready()&&slots.get(1).isEmpty()&&GenericStack.fromItemStack(slots.get(8)).amount()==2,"Interior holes remain at original positions");
                Files.writeString(Path.of("result.txt"),"PASS padded81/27 actual3/1 item fluid quantities / save encode / true overlimit rejected / interior empty slots preserved\n");done=true;mc.stop();
            }
        }catch(Throwable failure){failure.printStackTrace();Files.writeString(Path.of("result.txt"),"FAIL stage="+stage+" "+failure);done=true;mc.stop();}
    }
}
