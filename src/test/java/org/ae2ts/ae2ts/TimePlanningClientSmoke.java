package org.ae2ts.ae2ts;

import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.nio.file.*;
import java.util.concurrent.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimePlanningClientSmoke {
    private static boolean started,done;
    private static int stage,frames;
    private static long deadline;
    private static CompletableFuture<Void> work;
    private static java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan> plan;
    private static CraftConfirmMenu preview;
    private static long wall;
    private static String report="";
    private static volatile long menuStarted;
    private static long clockCaptureTime;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.timePlanningSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayTimePlanningSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try {
            check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;
            if(stage==0) {
                if(mc.screen!=null)return;
                work=new CompletableFuture<>();var uuid=mc.player.getUUID();
                mc.getSingleplayerServer().execute(()->{try {
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=player.serverLevel();
                    for(int x=-6;x<=2;x++)for(int z=-3;z<=3;z++)level.setChunkForced(x,z,true);
                    player.teleportTo(-54.5,-57,-11.5);work.complete(null);
                }catch(Throwable e){work.completeExceptionally(e);}});stage=1;return;
            }
            if(stage==1) {
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)appeng.core.definitions.AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState());
                preview=new CraftConfirmMenu(70,mc.player.getInventory(),host);
                ((TimePlanningMenu)preview).ae2ts$planningState(2);mc.player.containerMenu=preview;
                mc.setScreen(new CraftConfirmScreen(preview,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json")));
                stage=2;return;
            }
            if(stage==2) {
                try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("time-planning-pending.png"));}
                work=new CompletableFuture<>();var uuid=mc.player.getUUID();
                mc.getSingleplayerServer().execute(()->{try {
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=player.serverLevel();
                    var port=(AccessPortBlockEntity)level.getBlockEntity(new BlockPos(-55,-59,-12));
                    port.refreshCubeAnimation();check(port.deviceOnline(),"Copied actual array offline");
                    var grid=port.mainNode().getGrid();var key=appeng.api.stacks.AEItemKey.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:supremium_block")));
                    check(!grid.getCraftingService().getCraftingFor(key).isEmpty(),"Actual saved pattern missing");
                    wall=System.nanoTime();plan=grid.getCraftingService().beginCraftingCalculation(level,()->new appeng.me.helpers.MachineSource(port),key,1_000_000,appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS);
                    work.complete(null);
                }catch(Throwable e){work.completeExceptionally(e);}});stage=3;return;
            }
            if(stage==3) {
                if(!plan.isDone())return;
                var result=plan.get();check(result instanceof TimePlan,"Actual saved network fell back to native planner");
                report="PASSED actual saved EAEP network: 1000000 supremium blocks, endToEndMs="+(System.nanoTime()-wall)/1_000_000+", patterns="+result.patternTimes().size()+", missing="+result.missingItems()+"\n";
                preview.setPlan(ExactPlanSummary.from(((TimePlan)result).exact(),"1000000").asTimePlan());stage=4;return;
            }
            if(stage==4) {
                try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("time-planning-ready.png"));}
                mc.player.closeContainer();work=new CompletableFuture<>();var uuid=mc.player.getUUID();
                mc.getSingleplayerServer().execute(()->{try {
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=player.serverLevel();
                    var at=new BlockPos(-53,-57,-12);
                    level.setBlock(at,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState(),3);
                    work.complete(null);
                }catch(Throwable e){work.completeExceptionally(e);}});stage=5;return;
            }
            if(stage==5) {
                work=new CompletableFuture<>();var uuid=mc.player.getUUID();
                mc.getSingleplayerServer().execute(()->{try {
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=player.serverLevel();
                    var port=(AccessPortBlockEntity)level.getBlockEntity(new BlockPos(-55,-59,-12));
                    var at=new BlockPos(-53,-57,-12);
                    var host=(appeng.blockentity.misc.InterfaceBlockEntity)level.getBlockEntity(at);
                    check(host.getMainNode().isReady(),"AE interface naturally initialized");
                    if(host.getMainNode().getGrid()!=port.mainNode().getGrid())
                        appeng.api.networking.GridHelper.createConnection(host.getMainNode().getNode(),port.mainNode().getNode());
                    check(appeng.menu.MenuOpener.open(CraftConfirmMenu.TYPE,player,appeng.menu.locator.MenuLocators.forBlockEntity(host)),"Real confirmation menu opens");
                    var menu=(CraftConfirmMenu)player.containerMenu;
                    var key=appeng.api.stacks.AEItemKey.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:supremium_block")));
                    menuStarted=System.nanoTime();
                    check(menu.planJob(key,1_000_000,appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS),"Real menu starts normal order");
                    work.complete(null);
                }catch(Throwable e){work.completeExceptionally(e);}});stage=6;return;
            }
            if(stage==6) {
                if(!(mc.screen instanceof CraftConfirmScreen screen))return;
                var menu=screen.getMenu();
                check(((TimePlanningMenu)menu).ae2ts$planningState()>0,"Real menu received planning state packet");
                if(menu.getPlan()==null)return;
                check(menu.getPlan() instanceof ExactPlanSummary exact&&exact.timePlanning(),"Real menu received time plan summary packet");
                report+="PASSED real server/client CraftConfirmMenu: state="+((TimePlanningMenu)menu).ae2ts$planningState()+", receivedPlanMs="+(System.nanoTime()-menuStarted)/1_000_000+"\n";
                stage=7;frames=0;return;
            }
            if(stage==7) {
                var screen=(CraftConfirmScreen)mc.screen;
                check(screen.getXSize()==262&&screen.getYSize()==229,"Expanded layout dimensions");
                check(screen.getGuiLeft()<(screen.width-screen.getXSize())/2,"Layout shifted left");
                check(StyleManager.loadStyleDoc("/screens/craft_confirm.json").getWidget("selectCpu").getWidth()==180,"Shared AE style unchanged");
                var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());
                for(int column=0;column<3;column++) {
                    int x=screen.getGuiLeft()+12+column*76,y=screen.getGuiTop()+25;
                    screen.drawFG(graphics,screen.getGuiLeft(),screen.getGuiTop(),x,y);
                    check(screen.getStackUnderMouse(x,y)!=null,"Material hover column "+column);
                }
                screen.resize(mc,280,230);check(screen.getXSize()==238&&screen.getYSize()==206,"Small window fallback");
                screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                check(screen.children().stream().anyMatch(w->w instanceof net.minecraft.client.gui.components.Button b&&b.getWidth()==204),"CPU button follows expanded width");
                report+="PASSED enlarged layout, left offset, three-column hover bounds, small-window fallback, unchanged shared AE style\n";
                stage=8;frames=0;return;
            }
            if(stage==8) {
                try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("time-planning-real-menu.png"));}
                clockCaptureTime=System.nanoTime();stage=9;frames=0;return;
            }
            if(stage==9) {
                if(System.nanoTime()-clockCaptureTime<1_000_000_000L)return;
                try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("time-planning-clock-next.png"));}
                Files.writeString(Path.of("time-planning-client-result.txt"),report);done=true;mc.stop();
            }
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("time-planning-client-result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
