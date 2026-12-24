package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.*;
import appeng.client.gui.me.common.*;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.me.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Real EAEP world-pick packets and AE owner notifications in an isolated client world. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TerminalPickPinClientSmoke {
    static boolean started,done,closing;static int stage,frames,variant;static long deadline,readyTick;
    static CompletableFuture<Void> work;static final StringBuilder report=new StringBuilder();
    static final BlockPos POS=new BlockPos(320,180,320), TARGET=POS.south(4);
    static appeng.parts.reporting.ItemTerminalPart terminal;
    static appeng.blockentity.networking.WirelessAccessPointBlockEntity ap;
    static appeng.me.cluster.implementations.CraftingCPUCluster cpu;
    static IPatternDetails pattern;
    static int pushes;
    static int guard;
    static long beforePick;
    static org.ae2ts.ae2ts.block.AccessPortBlockEntity spatial;
    static org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity spatialPatterns;
    static final BlockPos SPATIAL=POS.offset(70,0,0);
    static final AEItemKey STONE=AEItemKey.of(Items.STONE), DIAMOND=AEItemKey.of(Items.DIAMOND);
    static void check(boolean ok,String message){report.append(ok?"PASS ":"FAIL ").append(message).append('\n');if(!ok)throw new AssertionError(message);}
    static void observe(boolean ok,String message){report.append(ok?"PASS ":"FAIL ").append(message).append('\n');}
    static void server(java.util.function.Consumer<ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    static Object call(Object target,String name,Object...args){return org.ae2ts.ae2ts.crafting.MachineReflection.call(target,name,args);}
    static Object located(ServerPlayer p)throws Exception{return Class.forName("com.extendedae_plus.util.wireless.WirelessTerminalLocator").getMethod("find",net.minecraft.world.entity.player.Player.class).invoke(null,p);}
    static IGrid connected(ServerPlayer p,Object located)throws Exception{return (IGrid)Class.forName("com.extendedae_plus.util.wireless.WirelessTerminalLocator").getMethod("getConnectedGrid",net.minecraft.world.entity.player.Player.class,located.getClass()).invoke(null,p,located);}
    static void setup(ServerPlayer p){
        p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getInventory().clearContent();p.setNoGravity(true);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(320.5,181,322,180,0);
        var l=p.serverLevel();l.getChunkAt(POS);l.setBlock(POS,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        l.setBlock(POS.east(),AEBlocks.DRIVE.block().defaultBlockState(),3);l.setBlock(POS.west(),AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
        l.setBlock(POS.above(),AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState(),3);ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)l.getBlockEntity(POS.above());
        PartHelper.setPart(l,POS.south(),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));terminal=PartHelper.setPart(l,POS.south(),Direction.SOUTH,null,AEParts.TERMINAL.get());
        var cell=AEItems.ITEM_CELL_256K.stack();var storage=appeng.api.storage.StorageCells.getCellInventory(cell,null);storage.insert(STONE,512,Actionable.MODULATE,IActionSource.empty());
        ((appeng.blockentity.storage.DriveBlockEntity)l.getBlockEntity(POS.east())).getInternalInventory().setItemDirect(0,cell);
        l.setBlock(TARGET,Blocks.STONE.defaultBlockState(),3);readyTick=l.getGameTime()+80;
    }
    static void wireless(ServerPlayer p){try{
        p.closeContainer();p.getInventory().clearContent();p.getInventory().selected=0;
        Item item=variant%2==0?AEItems.WIRELESS_CRAFTING_TERMINAL.get():(Item)Class.forName("de.mari_023.ae2wtlib.AE2wtlibItems").getField("PATTERN_ENCODING_TERMINAL").get(null);
        var stack=new ItemStack(item);((appeng.items.tools.powered.WirelessTerminalItem)item).injectAEPower(stack,100000,Actionable.MODULATE);
        appeng.items.tools.powered.WirelessTerminalItem.LINKABLE_HANDLER.link(stack,GlobalPos.of(p.level().dimension(),ap.getBlockPos()));p.getInventory().setItem(variant<2?10:40,stack);
        beforePick=terminal.getInventory().getAvailableStacks().get(STONE);
        var found=located(p);check(connected(p,found)==terminal.getMainNode().getGrid(),"EAEP locates connected wireless variant="+variant);
    }catch(Exception ex){throw new RuntimeException(ex);}}
    static Repo repo(MEStorageScreen<?> screen)throws Exception{var f=MEStorageScreen.class.getDeclaredField("repo");f.setAccessible(true);return (Repo)f.get(screen);}
    static void requestPick()throws Exception{
        var mc=Minecraft.getInstance();mc.setScreen(null);mc.hitResult=new BlockHitResult(Vec3.atCenterOf(TARGET),Direction.NORTH,TARGET,false);
        var pick=Minecraft.class.getDeclaredMethod("pickBlock");pick.setAccessible(true);pick.invoke(mc);
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.terminalPickPinSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage="+stage);
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("terminal-pick-pin-results.txt"),"COMPLETED\n"+report);done=true;mc.stop();}return;}
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<35)return;frames=0;
            if(stage==0){server(TerminalPickPinClientSmoke::setup);stage=1;return;}
            if(stage==1){if(mc.level.getGameTime()<readyTick)return;server(p->{
                var node=terminal.getMainNode().getNode();if(ap.getGrid()!=node.getGrid())GridHelper.createConnection(ap.getMainNode().getNode(),node);
                cpu=((appeng.blockentity.crafting.CraftingBlockEntity)p.level().getBlockEntity(POS.west())).getCluster();check(cpu!=null,"Physical 64K AE CPU formed");
                cpu.cancelJob();
                if(cpu.getGrid()!=node.getGrid())GridHelper.createConnection(((appeng.blockentity.crafting.CraftingBlockEntity)p.level().getBlockEntity(POS.west())).getActionableNode(),node);
                var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(STONE,1)),List.of(new GenericStack(DIAMOND,1)));pattern=PatternDetailsHelper.decodePattern(encoded,p.level());
                node.getGrid().getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}public boolean isBusy(){return false;}public boolean pushPattern(IPatternDetails d,KeyCounter[] inputs){pushes++;return true;}});
            });stage=2;return;}
            if(stage==2){server(TerminalPickPinClientSmoke::wireless);stage=3;return;}
            if(stage==3){requestPick();stage=4;return;}
            if(stage==4){server(p->{observe(p.getMainHandItem().is(Items.STONE)&&p.getMainHandItem().getCount()==64,"World pickBlock -> EAEP -> real ME extraction variant="+variant+" actual="+p.getMainHandItem());check(beforePick-terminal.getInventory().getAvailableStacks().get(STONE)==64,"One pick removes exactly one stack variant="+variant);});stage=5;return;}
            if(stage==5){if(++variant<4){stage=2;return;}stage=40;return;}
            if(stage==40){server(p->{
                p.getInventory().clearContent();p.getInventory().selected=0;
                if(guard!=0){var stack=AEItems.WIRELESS_CRAFTING_TERMINAL.stack();if(guard!=2)AEItems.WIRELESS_CRAFTING_TERMINAL.get().injectAEPower(stack,100000,Actionable.MODULATE);if(guard!=1)appeng.items.tools.powered.WirelessTerminalItem.LINKABLE_HANDLER.link(stack,GlobalPos.of(p.level().dimension(),ap.getBlockPos()));p.getInventory().setItem(10,stack);}
                if(guard==4)p.getInventory().setItem(12,new ItemStack(Items.STONE,7));
                if(guard==3){p.connection.teleport(420.5,181,322,180,0);p.level().setBlock(TARGET.east(100),Blocks.STONE.defaultBlockState(),3);}
                beforePick=terminal.getInventory().getAvailableStacks().get(STONE);
            });stage=41;return;}
            if(stage==41){if(guard==3){mc.setScreen(null);mc.hitResult=new BlockHitResult(Vec3.atCenterOf(TARGET.east(100)),Direction.NORTH,TARGET.east(100),false);var pick=Minecraft.class.getDeclaredMethod("pickBlock");pick.setAccessible(true);pick.invoke(mc);}else requestPick();stage=42;return;}
            if(stage==42){server(p->{check(terminal.getInventory().getAvailableStacks().get(STONE)==beforePick,"Unavailable or inventory pick extracts nothing scenario="+guard);if(guard==4)check(p.getMainHandItem().is(Items.STONE)&&p.getMainHandItem().getCount()==7,"Existing inventory stone follows vanilla selection");else check(p.getMainHandItem().isEmpty(),"No fabricated item scenario="+guard);p.connection.teleport(320.5,181,322,180,0);});stage=43;return;}
            if(stage==43){if(++guard<5){stage=40;return;}PinnedKeys.clearPinnedKeys();PendingCraftingJobs.clearPendingJobs();server(p->{p.closeContainer();p.getInventory().clearContent();MenuOpener.open(MEStorageMenu.TYPE,p,MenuLocators.forPart(terminal));});stage=6;return;}
            if(stage==6){if(!(mc.screen instanceof MEStorageScreen<?>))return;server(p->{CraftAmountMenu.open(p,MenuLocators.forPart(terminal),DIAMOND,1);org.ae2ts.ae2ts.crafting.amount.OrderAmountNetwork.handle(p,new org.ae2ts.ae2ts.crafting.amount.OrderAmountNetwork.Request(p.containerMenu.containerId,"4",false,false));check(p.containerMenu instanceof CraftConfirmMenu,"Actual precise order opens confirmation");});stage=7;return;}
            if(stage==7){if(!(mc.screen instanceof appeng.client.gui.me.crafting.CraftConfirmScreen screen)||screen.getMenu().getPlan()==null)return;server(p->{var m=(CraftConfirmMenu)p.containerMenu;m.startJob();check(cpu.isBusy(),"Real CPU accepted requested order");readyTick=p.level().getGameTime()+60;});stage=8;return;}
            if(stage==8){if(mc.level.getGameTime()<readyTick||!(mc.screen instanceof MEStorageScreen<?> screen))return;var repo=repo(screen);observe(PinnedKeys.isPinned(DIAMOND),"Actual job notification pins output");observe(repo.getPinnedEntries().stream().anyMatch(e->e.getWhat().equals(DIAMOND)),"Pending output appears in terminal pinned row");server(p->{check(pushes==4,"Actual provider dispatched four outputs actual="+pushes);terminal.getInventory().insert(DIAMOND,4,Actionable.MODULATE,IActionSource.empty());check(!cpu.isBusy(),"Actual output completes job");});stage=9;return;}
            if(stage==9){if(!(mc.screen instanceof MEStorageScreen<?> screen))return;var repo=repo(screen);observe(repo.getPinnedEntries().stream().anyMatch(e->e.getWhat().equals(DIAMOND)),"Completed output remains in pinned row");server(p->{p.closeContainer();buildSpatial(p);});stage=10;return;}
            if(stage==10){if(mc.level.getGameTime()<readyTick)return;server(p->{
                if(spatial.mainNode().getGrid()!=terminal.getMainNode().getGrid())GridHelper.createConnection(spatial.mainNode().getNode(),terminal.getMainNode().getNode());
                spatial.spatial().refresh();check(spatial.spatial().instantReady(true),"Actual full spatial array with eight assembly units ready");
                var slots=new ItemStack[9];Arrays.fill(slots,ItemStack.EMPTY);slots[0]=new ItemStack(Items.GOLD_BLOCK);
                var encoded=PatternDetailsHelper.encodeCraftingPattern((net.minecraft.world.item.crafting.RecipeHolder)(Object)p.level().getRecipeManager().byKey(ResourceLocation.parse("minecraft:gold_ingot_from_gold_block")).orElseThrow(),slots,new ItemStack(Items.GOLD_INGOT,9),false,false);
                spatialPatterns.patterns.setItemDirect(0,encoded);spatial.spatial().refresh();
                terminal.getInventory().insert(AEItemKey.of(Items.GOLD_BLOCK),3,Actionable.MODULATE,IActionSource.empty());
                check(MenuOpener.open(MEStorageMenu.TYPE,p,MenuLocators.forPart(terminal)),"Open terminal for instant order");
            });stage=11;return;}
            if(stage==11){if(!(mc.screen instanceof MEStorageScreen<?>))return;PinnedKeys.clearPinnedKeys();PendingCraftingJobs.clearPendingJobs();server(p->{CraftAmountMenu.open(p,MenuLocators.forPart(terminal),AEItemKey.of(Items.GOLD_INGOT),1);org.ae2ts.ae2ts.crafting.amount.OrderAmountNetwork.handle(p,new org.ae2ts.ae2ts.crafting.amount.OrderAmountNetwork.Request(p.containerMenu.containerId,"9",false,false));});stage=12;return;}
            if(stage==12){if(!(mc.screen instanceof appeng.client.gui.me.crafting.CraftConfirmScreen screen)||screen.getMenu().getPlan()==null)return;server(p->{var menu=(CraftConfirmMenu)p.containerMenu;check(menu.getPlan() instanceof org.ae2ts.ae2ts.crafting.amount.ExactPlanSummary s&&s.instantCompletion(),"Real confirmation chooses CPU-free material conversion");menu.startJob();});stage=13;return;}
            if(stage==13){if(!(mc.screen instanceof MEStorageScreen<?> screen))return;var repo=repo(screen);observe(PinnedKeys.isPinned(AEItemKey.of(Items.GOLD_INGOT)),"Actual instant order notification pins completed output");observe(repo.getPinnedEntries().stream().anyMatch(e->e.getWhat().equals(AEItemKey.of(Items.GOLD_INGOT))),"Actual instant output appears in pinned row");check(!PendingCraftingJobs.hasPendingJob(AEItemKey.of(Items.GOLD_INGOT)),"Instant completion leaves no pending task");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("terminal-pick-pin-completed.png"));}
                PinnedKeys.clearPinnedKeys();PendingCraftingJobs.clearPendingJobs();appeng.core.AEConfig.instance().setPinAutoCraftedItems(false);
                server(p->{check(terminal.getInventory().getAvailableStacks().get(AEItemKey.of(Items.GOLD_INGOT))==9,"Exact nine gold ingots produced");check(terminal.getInventory().getAvailableStacks().get(AEItemKey.of(Items.GOLD_BLOCK))==2,"Exactly one gold block consumed");check(org.ae2ts.ae2ts.spatial.EquivalentMatter.order(terminal.getMainNode().getGrid(),new appeng.me.helpers.PlayerSource(p),p.level(),AEItemKey.of(Items.GOLD_INGOT),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(9)),"Second actual instant order succeeds");});stage=14;return;}
            if(stage==14){check(!PinnedKeys.isPinned(AEItemKey.of(Items.GOLD_INGOT))&&!PendingCraftingJobs.hasPendingJob(AEItemKey.of(Items.GOLD_INGOT)),"Native pin setting disabled is respected, no pending task");appeng.core.AEConfig.instance().setPinAutoCraftedItems(true);server(p->{check(!org.ae2ts.ae2ts.spatial.EquivalentMatter.order(terminal.getMainNode().getGrid(),new appeng.me.helpers.PlayerSource(p),p.level(),AEItemKey.of(Items.GOLD_INGOT),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(90)),"Missing materials reject instant order");});stage=15;return;}
            if(stage==15){check(!PinnedKeys.isPinned(AEItemKey.of(Items.GOLD_INGOT))&&!PendingCraftingJobs.hasPendingJob(AEItemKey.of(Items.GOLD_INGOT)),"Failed order creates no pin or pending task");server(p->p.closeContainer());stage=16;return;}
            if(stage==16){mc.level.disconnect();mc.disconnect();closing=true;}
        }catch(Throwable t){Files.writeString(Path.of("terminal-pick-pin-results.txt"),"FAILED stage="+stage+"\n"+report+"\n"+t);t.printStackTrace();done=true;mc.stop();}
    }
    static void buildSpatial(ServerPlayer p){
        var l=p.serverLevel();for(var cell:org.ae2ts.ae2ts.spatial.SpatialStructure.cells())l.getChunkAt(SPATIAL.offset(cell.offset()));
        l.setBlock(SPATIAL,org.ae2ts.ae2ts.block.AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var cell:org.ae2ts.ae2ts.spatial.SpatialStructure.cells())l.setBlock(SPATIAL.offset(cell.offset()),cell.block().defaultBlockState(),2);
        int assemblies=0;
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0){
            var block=org.ae2ts.ae2ts.spatial.SpatialCapacity.face(x,y,z)?org.ae2ts.ae2ts.block.ProgressiveSpatialCoreRegistration.BLOCK.get():assemblies++<8?org.ae2ts.ae2ts.block.AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get():org.ae2ts.ae2ts.block.AeUnitRegistration.SPACETIME_PATTERN.block().get();
            l.setBlock(SPATIAL.offset(x,y,z),block.defaultBlockState(),3);
            if(l.getBlockEntity(SPATIAL.offset(x,y,z)) instanceof org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity m&&m.isPattern())spatialPatterns=m;
        }
        spatial=(org.ae2ts.ae2ts.block.AccessPortBlockEntity)l.getBlockEntity(SPATIAL);readyTick=l.getGameTime()+80;
    }
}
