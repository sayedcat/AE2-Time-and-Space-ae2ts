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
public final class CycleGraphClientSmoke {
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
        if(done||!Boolean.getBoolean("ae2ts.cycleGraphSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(++frames<15)return;frames=0;
            if(stage==0){
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,AEBlocks.INTERFACE.block().defaultBlockState());
                menu=new CraftConfirmMenu(71,mc.player.getInventory(),host);mc.player.containerMenu=menu;((TimePlanningMenu)menu).ae2ts$planningState(2);
                summary=summary();menu.setPlan(summary);parent=new CraftConfirmScreen(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json"));mc.setScreen(parent);stage++;return;
            }
            if(stage==1){capture("confirm.png");int x=parent.getGuiLeft()+parent.getXSize()-140,y=parent.getGuiTop()+parent.getYSize()-20;
                check(parent.mouseClicked(x,y,0),"Cycle button click handled");check(mc.screen instanceof CycleGraphScreen,"Button opens separate full-screen graph");check(mc.player.containerMenu==menu,"Opening graph preserves menu");stage++;return;}
            if(stage==2){var screen=(CycleGraphScreen)mc.screen;check(screen.getXSize()==screen.width&&screen.getYSize()==screen.height,"Full-window graph bounds");
                check(screen.getExclusionZones().getFirst().getWidth()==screen.width,"Full-screen JEI exclusion");capture("graph.png");
                screen.mouseClicked(120,120,0);screen.mouseDragged(180,155,0,60,35);screen.mouseReleased(180,155,0);
                check(screen.panX()==60&&screen.panY()==35,"Left-drag pans canvas exactly");screen.mouseScrolled(180,150,0,2);stage++;return;}
            if(stage==3){capture("dragged.png");var graph=(CycleGraphScreen)mc.screen;graph.resize(mc,640,360);check(graph.getXSize()==640&&graph.getYSize()==360,"Resize remains fullscreen");graph.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());graph.onClose();check(mc.screen==parent&&mc.player.containerMenu==menu,"Back preserves confirmation and order");stage++;return;}
            if(stage==4){capture("returned.png");
                var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.IRON_INGOT,2)),List.of(s(Items.DIAMOND,1))),mc.level);
                var used=new KeyCounter();used.add(AEItemKey.of(Items.IRON_INGOT),2);
                var ordinary=new appeng.menu.me.crafting.CraftingPlanSummary(32,false,List.of());
                ((PlanRelationships)ordinary).ae2ts$relationships(PlanCycleGraph.from(new appeng.crafting.CraftingPlan(s(Items.DIAMOND,1),32,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(p,1L))));
                menu.setPlan(ordinary);((TimePlanningMenu)menu).ae2ts$planningState(0);stage++;return;}
            if(stage==5){capture("ordinary-confirm.png");check(Component.translatable("gui.ae2ts.cycles.open").getString().equals("关联合成"),"Chinese related crafting label");
                parent.mouseClicked(parent.getGuiLeft()+parent.getXSize()-110,parent.getGuiTop()+parent.getYSize()-16,0);check(mc.screen==parent,"Ordinary native plan cannot open relationships");
                menu.setPlan(new ExactPlanSummary(ExactCount.ONE,"1",false,List.of()).withCycles(PlanRelationships.graph(menu.getPlan())));stage++;return;}
            if(stage==6){parent.mouseClicked(parent.getGuiLeft()+parent.getXSize()-110,parent.getGuiTop()+parent.getYSize()-16,0);check(mc.screen==parent,"Ordinary exact plan cannot open relationships");
                menu.setPlan(((ExactPlanSummary)menu.getPlan()).asTimePlan());stage++;return;}
            if(stage==7){parent.mouseClicked(parent.getGuiLeft()+parent.getXSize()-140,parent.getGuiTop()+parent.getYSize()-20,0);check(mc.screen instanceof CycleGraphScreen,"Acyclic time plan can open relationships");stage++;return;}
            if(stage==8){capture("time-acyclic-graph.png");var graph=(CycleGraphScreen)mc.screen;
                var hover=CycleGraphScreen.class.getDeclaredField("hover");hover.setAccessible(true);hover.setInt(graph,0);
                graph.mouseClicked(80,100,1);check(graph.mouseClicked(90,110,0),"Right-click Modify Pattern opens side panel");
                var p=PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.IRON_INGOT,2)),List.of(s(Items.DIAMOND,1)));
                PlanningPatternClient.receive(new PlanningPatternNetwork.Response(menu.containerId,new PlanningPatterns.View(1,PlanRelationships.graph(menu.getPlan()).materials().getFirst(),false,0,0,1,0,List.of(new PlanningPatterns.Entry(0,p,"Test provider")),List.of(),false)));
                stage++;return;}
            if(stage==9){var graph=(CycleGraphScreen)mc.screen;
                var ef=CycleGraphScreen.class.getDeclaredField("editor");ef.setAccessible(true);var editor=(GraphPatternEditor)ef.get(graph);
                var xf=GraphPatternEditor.class.getDeclaredMethod("x");xf.setAccessible(true);var yf=GraphPatternEditor.class.getDeclaredMethod("y");yf.setAccessible(true);
                int ex=(int)xf.invoke(editor),ey=(int)yf.invoke(editor);
                check(editor.width()==0,"Floating native editor does not reserve a sidebar");
                var originMethod=GraphPatternEditor.class.getDeclaredMethod("origin");originMethod.setAccessible(true);
                var before=((double[])originMethod.invoke(editor)).clone();
                graph.mouseClicked(12,graph.height-35,0);graph.mouseDragged(32,graph.height-25,0,20,10);graph.mouseReleased(32,graph.height-25,0);
                var moved=(double[])originMethod.invoke(editor);check(Math.abs(moved[0]-before[0]-20)<.01&&Math.abs(moved[1]-before[1]-10)<.01,"Editor follows selected node pan exactly");
                graph.mouseScrolled(20,65,0,-1);var scaled=(double[])originMethod.invoke(editor);
                check(Math.abs(scaled[2]/before[2]-1/1.12)<.00001,"Editor uses the graph zoom exactly");
                // Left midpoint is level with the node's item icon center at every zoom.
                var positions=CycleGraphScreen.class.getDeclaredField("positions");positions.setAccessible(true);var ps=(Map<Integer,double[]>)positions.get(graph);
                var sym=CycleGraphScreen.class.getDeclaredMethod("sy",double.class);sym.setAccessible(true);
                double center=(int)sym.invoke(graph,ps.get(0)[1])-10*scaled[2];
                check(Math.abs(scaled[1]+33*scaled[2]-center)<.01,"Panel left midpoint aligns with selected item center");
                // Verify clicks use the same inverse transform as rendering.
                check(graph.mouseClicked(scaled[0]+20*scaled[2],scaled[1]+12*scaled[2],1),"Scaled ingredient click handled");
                stage++;return;}
            if(stage==10){capture("graph-pattern-editor.png");var graph=(CycleGraphScreen)mc.screen;
                var editorField=CycleGraphScreen.class.getDeclaredField("editor");editorField.setAccessible(true);var editor=(GraphPatternEditor)editorField.get(graph);
                var load=GraphPatternEditor.class.getDeclaredMethod("load",PlanningPatterns.Entry.class);load.setAccessible(true);
                var grid=new ArrayList<net.minecraft.world.item.ItemStack>(Collections.nCopies(9,net.minecraft.world.item.ItemStack.EMPTY));for(int i=6;i<9;i++)grid.set(i,new net.minecraft.world.item.ItemStack(Items.OAK_PLANKS));
                var input=net.minecraft.world.item.crafting.CraftingInput.ofPositioned(3,3,grid).input();var recipe=mc.level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,mc.level).orElseThrow();
                var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,grid.toArray(net.minecraft.world.item.ItemStack[]::new),new net.minecraft.world.item.ItemStack(Items.OAK_SLAB,6),false,false);
                load.invoke(editor,new PlanningPatterns.Entry(1,encoded,"Crafting provider"));stage++;return;}
            if(stage==11){capture("graph-crafting-editor.png");var graph=(CycleGraphScreen)mc.screen;
                var field=CycleGraphScreen.class.getDeclaredField("editing");field.setAccessible(true);check(field.getBoolean(graph),"Editor remains beside graph");
                graph.onClose();check(mc.screen==parent&&mc.player.containerMenu==menu,"Return keeps time plan");
                report+="PASS time-only graph, right-click Modify Pattern, native AE editor follows item pan/zoom and center alignment, actual pattern response, cyclic/acyclic graph and menu preserved\n";stage++;return;}
            if(stage==12&&net.neoforged.fml.ModList.get().isLoaded("ae2ct")){
                var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(Items.IRON_INGOT,2)),List.of(s(Items.DIAMOND,1))),mc.level);
                var target=AEItemKey.of(Items.DIAMOND);var iron=AEItemKey.of(Items.IRON_INGOT);
                var plan=new ExactCraftingPlan(target,ExactCount.of(10),ExactCount.of(128),Map.of(iron,ExactCount.of(20)),Map.of(),Map.of(),Map.of(pattern,ExactCount.of(10)),Map.of(),false);
                var used=new KeyCounter();used.add(iron,20);
                var nativePlan=new appeng.crafting.CraftingPlan(s(Items.DIAMOND,10),128,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,10L));
                var nativeSummary=new appeng.menu.me.crafting.CraftingPlanSummary(128,false,List.of());
                var av0=Class.forName("com.neuvillette.ae2ct.api.ICraftingPlanSummary");var rh=Class.forName("com.neuvillette.ae2ct.api.RecipeHelper");av0.getMethod("setJob",rh).invoke(nativeSummary,rh.getMethod("fromCraftingPlan",appeng.crafting.CraftingPlan.class).invoke(null,nativePlan));
                var nb=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),mc.level.registryAccess());
                try{nativeSummary.write(nb);var restored=appeng.menu.me.crafting.CraftingPlanSummary.read(nb);var av=Class.forName("com.neuvillette.ae2ct.api.ICraftingPlanSummary");check(av.getMethod("getJob").invoke(restored)!=null&&nb.readableBytes()==0,"Native AE2CT summary wire payload retained");}finally{nb.release();}
                var original=ExactPlanSummary.from(plan,"2*5").asTimePlan();
                var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),mc.level.registryAccess());
                try{original.write(buffer);menu.setPlan(appeng.menu.me.crafting.CraftingPlanSummary.read(buffer));check(buffer.readableBytes()==0,"AE2CT exact packet fully consumed");}finally{buffer.release();}
                var api=Class.forName("com.neuvillette.ae2ct.api.ICraftingPlanSummary");var data=api.getMethod("getJob").invoke(menu.getPlan());check(data!=null,"Actual AE2CT recipe data attached after network roundtrip");
                var out=(GenericStack)data.getClass().getField("output").get(data);check(out.amount()==10&&out.what().equals(target),"Expression quantity and target preserved in actual AE2CT data");
                var tree=(appeng.client.gui.AEBaseScreen<?>)Class.forName("com.neuvillette.ae2ct.gui.CraftingTreeScreen").getConstructor(CraftConfirmScreen.class).newInstance(parent);parent.switchToScreen(tree);
                check(mc.screen==tree,"Acyclic exact time plan opens actual AE2CT screen");stage++;return;
            }
            if(stage==13){capture("ae2ct-native.png");check(mc.screen.getClass().getName().equals("com.neuvillette.ae2ct.gui.CraftingTreeScreen"),"Actual AE2CT rendered without null data crash");
                mc.screen.onClose();mc.player.containerMenu=menu;mc.setScreen(parent);menu.setPlan(summary());
                var tree=(appeng.client.gui.AEBaseScreen<?>)Class.forName("com.neuvillette.ae2ct.gui.CraftingTreeScreen").getConstructor(CraftConfirmScreen.class).newInstance(parent);parent.switchToScreen(tree);
                check(mc.screen instanceof CycleGraphScreen,"Cyclic time order redirects third-party button to bounded relationship graph");stage++;return;}
            if(stage==14){capture("ae2ct-cycle.png");((CycleGraphScreen)mc.screen).onClose();check(mc.player.containerMenu==menu,"Native and cyclic trees preserve confirmation menu");report+="PASS actual AE2CT 1.1.1 exact summary packet/data/native tree rendering and cyclic routing\n";stage++;return;}
            if(stage==12||stage==15){Files.writeString(Path.of("result.txt"),report);done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
