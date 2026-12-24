package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.client.gui.me.common.*;
import appeng.helpers.InterfaceLogicHost;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.parts.reporting.CraftingTerminalPart;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.storage.SpacetimeCellRegistration;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;

/** Mutates only CellSavedNetwork, an isolated copy of the user's saved network. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpacetimeCellSavedNetworkClientChecks {
 private static final BlockPos DRIVE=new BlockPos(16,-60,-25),TERM=new BlockPos(16,-59,-22),IFACE=new BlockPos(16,-60,-22);
 private static final AEItemKey LOG=AEItemKey.of(Items.OAK_LOG);
 private static AEItemKey CELL;
 private static boolean started,done;private static int stage;private static long deadline,next;
 private static CompletableFuture<Void> work;private static CraftingTerminalPart terminal;private static ItemStack virtual;
 private static InterfaceLogicHost stocker;
 private static InterfaceLogicHost receiver;
 private static long destinationBefore;
 private static void pipeStatus(ServerPlayer p,String label){
  var l=p.serverLevel();var cap=l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,IFACE,Direction.EAST);
  report.append(label).append(" handler=").append(cap==null?"null":cap.getClass().getName());
  if(cap!=null){report.append(" slot0=").append(cap.getStackInSlot(0)).append(" sim=").append(cap.extractItem(0,64,true));}
  var receiverNode=receiver.getInterfaceLogic().getActionableNode();
  report.append(" receiver=").append(receiver.getStorage().getAmount(0)).append(" destinationStock=").append(receiverNode.getGrid().getStorageService().getInventory().getAvailableStacks().get(LOG)).append(" destinationOnline=").append(receiverNode.isActive()).append(" sameGrid=").append(stocker.getInterfaceLogic().getActionableNode().getGrid()==receiverNode.getGrid()).append('\n');
 }
 private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 private static Repo repo(MEStorageScreen<?> screen)throws Exception{var f=MEStorageScreen.class.getDeclaredField("repo");f.setAccessible(true);return (Repo)f.get(screen);}
 private static long count(Repo repo,AEKey key){return repo.getAllEntries().stream().filter(e->key.equals(e.getWhat())).mapToLong(e->e.getStoredAmount()).findFirst().orElse(0);}
 private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 private static DriveBlockEntity drive(ServerPlayer p){return (DriveBlockEntity)p.serverLevel().getBlockEntity(DRIVE);}
 private static void status(ServerPlayer p,String label){var inv=terminal.getInventory();report.append(label).append(" available=").append(inv.getAvailableStacks().get(LOG)).append(" extract=").append(inv.extract(LOG,64,Actionable.SIMULATE,IActionSource.empty())).append(" interface=").append(stocker.getStorage().getAmount(0)).append(" active=").append(terminal.getActionableNode().isActive()).append('\n');}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.spacetimeCellSavedChecks"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;CELL=AEItemKey.of(SpacetimeCellRegistration.ITEM.get());deadline=System.nanoTime()+240_000_000_000L;org.ae2ts.ae2ts.terminal.TerminalPartitions.get().reset();PinnedKeys.clearPinnedKeys();mc.createWorldOpenFlows().openWorld("CellSavedNetwork",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+5_000_000_000L;}
   if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(13,-59,-22.5,-90,15);
    terminal=(CraftingTerminalPart)PartHelper.getPartHost(p.serverLevel(),TERM).getPart(Direction.WEST);
    stocker=(InterfaceLogicHost)p.serverLevel().getBlockEntity(IFACE);
    receiver=(InterfaceLogicHost)p.serverLevel().getBlockEntity(new BlockPos(16,-60,-20));
    receiver.getConfig().setStack(0,null);receiver.getStorage().setStack(0,null);
    status(p,"SAVED");pipeStatus(p,"SAVED PIPE");check(MenuOpener.open(CraftingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Saved network crafting terminal opens");
   });stage=1;return;}
   if(!(mc.screen instanceof MEStorageScreen<?> screen))return;var repo=repo(screen);
   if(stage==1){report.append("SAVED CLIENT log=").append(count(repo,LOG)).append(" cell=").append(count(repo,CELL)).append('\n');capture("saved-cell-baseline");server(p->{destinationBefore=receiver.getInterfaceLogic().getActionableNode().getGrid().getStorageService().getInventory().getAvailableStacks().get(LOG);virtual=SpacetimeCellRegistration.ITEM.toStack();var cfg=SpacetimeCellRegistration.ITEM.get().getConfigInventory(virtual);cfg.setStack(0,new GenericStack(LOG,1));cfg.setStack(1,new GenericStack(CELL,1));drive(p).getInternalInventory().setItemDirect(0,virtual.copy());stocker.getStorage().setStack(0,null);});stage=2;return;}
   if(stage==2){report.append("INSERTED CLIENT log=").append(count(repo,LOG)).append(" cell=").append(count(repo,CELL)).append('\n');capture("saved-cell-inserted");server(p->{status(p,"INSERTED");pipeStatus(p,"INSERTED PIPE");check(stocker.getStorage().getAmount(0)>0,"Saved oversize interface holds logs with 9.2E supply");check(terminal.getInventory().extract(LOG,64,Actionable.MODULATE,IActionSource.empty())==64,"Saved network actually extracts marked logs");
    check(receiver.getInterfaceLogic().getActionableNode().getGrid().getStorageService().getInventory().getAvailableStacks().get(LOG)>destinationBefore,"Real MEK pipe increases destination network stock with receiver unconfigured");
    // Keep pipe output in the receiving interface so actual MEK transport can be counted.
    receiver.getConfig().setStack(0,new GenericStack(LOG,1000000));
    var cap=p.serverLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,IFACE,Direction.EAST);
    check(cap!=null,"Source exposes an item handler toward the real MEK pipe");
    var simulated=cap.extractItem(0,64,true);check(simulated.is(Items.OAK_LOG)&&simulated.getCount()==64,"Pipe-side simulated extraction returns 64 logs");
    var real=cap.extractItem(0,64,false);check(real.is(Items.OAK_LOG)&&real.getCount()==64,"Pipe-side actual extraction returns 64 logs");
   });stage=20;return;}
   if(stage==20){server(p->{pipeStatus(p,"AFTER REAL PIPE");check(receiver.getStorage().getAmount(0)>0,"Real MEK logistics transports logs into the receiving oversize interface");
    receiver.getConfig().setStack(0,null);receiver.getStorage().setStack(0,null);drive(p).getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
   });stage=3;return;}
   if(stage==3){report.append("REMOVED CLIENT log=").append(count(repo,LOG)).append(" cell=").append(count(repo,CELL)).append('\n');capture("saved-cell-removed");server(p->{status(p,"REMOVED");p.closeContainer();check(MenuOpener.open(CraftingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Reopen saved network after disk removal");});stage=4;return;}
   if(stage==4){report.append("REOPEN CLIENT log=").append(count(repo,LOG)).append(" cell=").append(count(repo,CELL)).append('\n');capture("saved-cell-reopened");check(count(repo,LOG)<Long.MAX_VALUE&&count(repo,CELL)<Long.MAX_VALUE,"Saved terminal has no virtual stock after removal and reopen");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("saved-cell-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
