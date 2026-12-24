package org.ae2ts.ae2ts;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.core.definitions.AEBlocks;
import appeng.menu.me.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class PlanningPatternClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CompletableFuture<Void> work;private static String report="";
    private static final BlockPos POS=new BlockPos(30,190,0);
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT),DIAMOND=AEItemKey.of(Items.DIAMOND);
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();var g=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());mc.screen.render(g,0,0,0);g.flush();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.planningPatternSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<25)return;
            if(stage==0){if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;
                server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(30.5,191,3.5,180,10);
                    p.serverLevel().setBlock(POS,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                    p.serverLevel().setBlock(POS.east(),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
                    p.serverLevel().setBlock(POS.east(2),AEBlocks.INTERFACE.block().defaultBlockState(),3);});stage=1;return;}
            if(stage==1){server(p->{try{
                var level=p.serverLevel();var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(POS.east());
                var stack=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(GOLD,1)),List.of(new GenericStack(IRON,1)));
                var retained=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(GOLD,1)),List.of(new GenericStack(DIAMOND,1)));
                provider.getLogic().getPatternInv().setItemDirect(0,stack);provider.getLogic().getPatternInv().setItemDirect(1,retained);
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)level.getBlockEntity(POS.east(2));check(host.getMainNode().isActive(),"Powered host");
                check(appeng.menu.MenuOpener.open(CraftConfirmMenu.TYPE,p,appeng.menu.locator.MenuLocators.forBlockEntity(host)),"Open real menu");
                var menu=(CraftConfirmMenu)p.containerMenu;((TimePlanningMenu)menu).ae2ts$planningState(2);
                var a=PatternDetailsHelper.decodePattern(stack,level);var b=PatternDetailsHelper.decodePattern(retained,level);
                var used=new KeyCounter();used.add(GOLD,2);
                var plan=new appeng.crafting.CraftingPlan(new GenericStack(IRON,1),10,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(a,1L,b,1L));
                var field=CraftConfirmMenu.class.getDeclaredField("result");field.setAccessible(true);field.set(menu,plan);
                field=CraftConfirmMenu.class.getDeclaredField("whatToCraft");field.setAccessible(true);field.set(menu,IRON);
                field=CraftConfirmMenu.class.getDeclaredField("amount");field.setAccessible(true);field.setInt(menu,1);
                var summary=new ExactPlanSummary(ExactCount.of(10),"1",false,List.of(new ExactPlanSummary.Entry(IRON,ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(1)),new ExactPlanSummary.Entry(GOLD,ExactCount.ZERO,ExactCount.of(2),ExactCount.ZERO),new ExactPlanSummary.Entry(DIAMOND,ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(1)))).asTimePlan();
                summary.withTarget(IRON);menu.setPlan(summary);net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,new appeng.core.network.clientbound.CraftConfirmPlanPacket(summary));
            }catch(Exception e){throw new RuntimeException(e);}});stage=2;return;}
            if(!(mc.screen instanceof CraftConfirmScreen screen))return;
            if(stage==2){if(screen.getMenu().getPlan()==null||!TimePlanningSkin.active(screen.getMenu()))return;
                var layout=new ChronologyLayout(screen.getXSize(),screen.getYSize());
                check(Component.translatable("gui.ae2ts.chronology.ready").getString().equals("递归时间阵列已随时为您待命"),"Corrected centered motto");
                var visual=new ChronologyView();
                var ordinary=new CraftingPlanSummaryEntry(GOLD,0,1,0);var missing=new ExactPlanSummary.Entry(DIAMOND,ExactCount.of(2),ExactCount.ZERO,ExactCount.ZERO);
                var sorted=visual.entries(new ExactPlanSummary(ExactCount.ONE,"1",true,List.of(ordinary,missing)).asTimePlan());
                check(sorted.getFirst()==missing,"Missing first without mutating authoritative plan");
                check(StyleManagerSafe.originalCpuWidth()==180,"Shared AE style remains unchanged");
                mc.options.guiScale().set(2);mc.resizeDisplay();stage=21;frames=0;return;}
            if(stage==21){
                capture("chronology-main.png");var layout=new ChronologyLayout(screen.getXSize(),screen.getYSize());
                for(int col=0;col<3;col++)check(screen.getStackUnderMouse(screen.getGuiLeft()+layout.gridX()+col*layout.cellWidth()+5,screen.getGuiTop()+layout.gridY()+5)!=null,"All three column hover bounds");
                var b=screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button button&&button.getMessage().getString().contains("开始")).findFirst();
                check(b.isPresent()&&!((net.minecraft.client.gui.components.Button)b.get()).active,"No CPU keeps start disabled");
                int x=screen.getGuiLeft()+layout.gridX()+4,y=screen.getGuiTop()+layout.gridY()+5;
                check(screen.mouseClicked(x,y,0),"Select table material via actual mouse click");stage=3;frames=0;return;}
            var view=((PlanningPatternMenu)screen.getMenu()).ae2ts$patternView();
            if(stage==3){if(view==null||view.scanning())return;check(view.outputCount()==1&&view.inputCount()==0,"Real server response categories");
                var bounds=PlanningPatternClient.layout(screen).bounds();check(screen.getExclusionZones().stream().anyMatch(r->r.getX()==bounds.getX()&&r.getY()==bounds.getY()&&r.getWidth()==bounds.getWidth()&&r.getHeight()==bounds.getHeight()),"JEI exclusion panel bounds");
                capture("planning-pattern-panel.png");screen.resize(mc,280,230);var small=PlanningPatternClient.layout(screen).bounds();check(small.getX()>=0&&small.getY()>=0&&small.getX()+small.getWidth()<=280&&small.getY()+small.getHeight()<=230,"Small window panel stays visible");
                screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                var l=PlanningPatternClient.layout(screen);double x=l.x()+20*l.scale(),y=l.y()+170*l.scale();
                check(screen.mouseClicked(x,y,0),"Left click consumed without taking");
                check(PlanningPatternClient.click(screen,x,y,1,true),"Shift right consumed without taking");
                check(screen.mouseClicked(x,y,1),"Plain right click consumed without taking");
                server(p->{var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.serverLevel().getBlockEntity(POS.east());check(!provider.getLogic().getPatternInv().getStackInSlot(0).isEmpty(),"Left, Shift right and plain right preserve actual supplier pattern");
                    var menu=(CraftConfirmMenu)p.containerMenu;var bridge=(PlanningPatternMenu)menu;
                    PlanningPatternNetwork.handle(p,new PlanningPatternNetwork.Request(menu.containerId,bridge.ae2ts$patternView().revision(),2,null,bridge.ae2ts$patternView().outputs().getFirst().handle(),false));
                    check(menu.getCarried().isEmpty()&&!provider.getLogic().getPatternInv().getStackInSlot(0).isEmpty(),"Old cursor transfer request rejected by server");});stage=31;return;}
            if(stage==31){var l=PlanningPatternClient.layout(screen);
                check(screen.getMenu().getCarried().isEmpty(),"Ordinary clicks never place pattern on cursor");
                check(PlanningPatternClient.click(screen,l.x()+20*l.scale(),l.y()+170*l.scale(),0,true),"Shift left gesture dispatched");stage=4;frames=0;return;}
            if(stage==4){if(view==null||view.outputCount()!=0)return;
                check(screen.getMenu().getCarried().isEmpty(),"Shift left keeps cursor empty");
                check(screen.getMenu().getPlan().getEntries().stream().noneMatch(e->e.getWhat().equals(IRON)),"Removed recipe output disappears on client");
                check(screen.getMenu().getPlan().getEntries().stream().anyMatch(e->e.getWhat().equals(GOLD)),"Shared recipe input remains on client");
                capture("planning-pattern-removed.png");server(p->{var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.serverLevel().getBlockEntity(POS.east());check(provider.getLogic().getPatternInv().getStackInSlot(0).isEmpty(),"Actual supplier slot empty");check(!provider.getLogic().getPatternInv().getStackInSlot(1).isEmpty(),"Other pattern remains");check(p.getInventory().countItem(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())>=1,"Real encoded pattern in inventory");});stage=5;return;}
            if(stage==5){var l=PlanningPatternClient.layout(screen);check(screen.mouseClicked(l.x()+490*l.scale(),l.y()+23*l.scale(),0),"Close button uses matching bounds");check(!PlanningPatternClient.open(screen),"Closed panel");
                var menu=screen.getMenu();
                ((TimePlanningMenu)menu).ae2ts$planningState(2);
                menu.setPlan(new CraftingPlanSummary(10,false,List.of(new CraftingPlanSummaryEntry(GOLD,0,2,0))));
                check(!TimePlanningSkin.active(menu),"Ordinary planner keeps native layout despite stale time state");
                PlanningPatternClient.select(screen,GOLD);
                check(!PlanningPatternClient.open(screen)&&!PlanningPatternClient.click(screen,l.x()+20*l.scale(),l.y()+55*l.scale(),0,true),"Other planner cannot open or interact with related pattern panel");
                menu.setPlan(new ExactPlanSummary(ExactCount.of(10),"1",false,List.of(new CraftingPlanSummaryEntry(GOLD,0,2,0))));
                PlanningPatternClient.select(screen,GOLD);check(!PlanningPatternClient.open(screen),"Non-time exact planner also disabled");
                report="PASSED actual client/server menu: material click, categories, left/Shift-right/plain-right no extraction, legacy cursor request rejected, Shift-left gesture transfers real encoded pattern to inventory, cursor empty, supplier removal, dependent plan row disappearance, shared material retention, small-window scaling, JEI bounds, close button.\n";
                Files.writeString(Path.of("planning-pattern-client-result.txt"),report);done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("planning-pattern-client-result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
    private static final class StyleManagerSafe {static int originalCpuWidth(){return appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/craft_confirm.json").getWidget("selectCpu").getWidth();}}
}
