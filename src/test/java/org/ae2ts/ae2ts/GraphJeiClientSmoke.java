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
public final class GraphJeiClientSmoke {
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
        if(done||!Boolean.getBoolean("ae2ts.graphJeiSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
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
                check(screen.graphWidth()<screen.width,"Reserved right JEI list area");
                var field=CycleGraphScreen.class.getDeclaredField("recipes");field.setAccessible(true);var browser=(org.ae2ts.ae2ts.integration.jei.GraphRecipesJeiPlugin.Browser)field.get(screen);check(browser!=null,"Optional integration active");
                browser.show(AEItemKey.of(Items.IRON_INGOT),false);stage++;return;
            }
            if(stage==3){var screen=(CycleGraphScreen)mc.screen;
                var field=CycleGraphScreen.class.getDeclaredField("recipes");field.setAccessible(true);var browser=(org.ae2ts.ae2ts.integration.jei.GraphRecipesJeiPlugin.Browser)field.get(screen);
                var layoutsField=browser.getClass().getDeclaredField("layouts");layoutsField.setAccessible(true);var layouts=(List<mezz.jei.api.gui.IRecipeLayoutDrawable<?>>)layoutsField.get(browser);check(!layouts.isEmpty(),"JEI actual iron recipes loaded");
                var ed=screen.patternEditor();var method=GraphPatternEditor.class.getDeclaredMethod("load",PlanningPatterns.Entry.class);method.setAccessible(true);
                method.invoke(ed,new PlanningPatterns.Entry(1,PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.RAW_IRON,1)),List.of(s(Items.IRON_INGOT,1))),"fixture"));
                var editing=CycleGraphScreen.class.getDeclaredField("editing");editing.setAccessible(true);editing.setBoolean(screen,true);ed.openAt(AEItemKey.of(Items.DIAMOND));method.invoke(ed,new PlanningPatterns.Entry(1,PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.RAW_IRON,1)),List.of(s(Items.IRON_INGOT,1))),"fixture"));
                capture("graph-jei.png");stage++;return;
            }
            if(stage==4){var screen=(CycleGraphScreen)mc.screen;
                var field=CycleGraphScreen.class.getDeclaredField("recipes");field.setAccessible(true);var browser=(org.ae2ts.ae2ts.integration.jei.GraphRecipesJeiPlugin.Browser)field.get(screen);
                var lf=browser.getClass().getDeclaredField("layouts");lf.setAccessible(true);var layouts=(List<mezz.jei.api.gui.IRecipeLayoutDrawable<?>>)lf.get(browser);
                check(layouts.stream().noneMatch(l->l.getRecipeCategory().getRecipeType().equals(mezz.jei.api.constants.RecipeTypes.CRAFTING)),"Processing filters crafting recipes");
                var layout=layouts.stream().filter(l->l.getRecipeCategory().getRecipeType().equals(mezz.jei.api.constants.RecipeTypes.SMELTING)).findFirst().orElseThrow();browser.apply(layout);
                var in=GraphPatternEditor.class.getDeclaredField("inputs");in.setAccessible(true);check(((List<net.minecraft.world.item.ItemStack>)in.get(screen.patternEditor())).stream().anyMatch(i->!i.isEmpty()),"Plus fills actual JEI input converters");
                browser.show(AEItemKey.of(Items.IRON_INGOT),true);stage++;return;
            }
            if(stage==5){var screen=(CycleGraphScreen)mc.screen;capture("graph-jei-uses.png");
                var plugin=org.ae2ts.ae2ts.integration.jei.GraphRecipesJeiPlugin.class.getDeclaredField("runtime");plugin.setAccessible(true);var rt=(mezz.jei.api.runtime.IJeiRuntime)plugin.get(null);check(rt.getIngredientListOverlay().isListDisplayed()&&!rt.getIngredientListOverlay().getVisibleIngredients(mezz.jei.api.constants.VanillaTypes.ITEM_STACK).isEmpty(),"Actual JEI right ingredient list displayed with items");
                check(mc.player.containerMenu==menu,"Menu retained with recipe browser and editor");screen.onClose();check(mc.screen==parent,"Return parent");Files.writeString(Path.of("graph-jei-result.txt"),"PASSED real JEI runtime recipe lookup, processing category filter, converter plus fill, uses lookup, retained menu, overlay geometry. Editor response fixture; no actual server edit in client test.");done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("graph-jei-result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
