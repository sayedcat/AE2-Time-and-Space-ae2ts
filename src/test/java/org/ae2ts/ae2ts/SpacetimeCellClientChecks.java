package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.client.gui.me.common.*;
import appeng.core.definitions.*;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.common.MEStorageMenu;
import appeng.parts.reporting.CraftingTerminalPart;
import appeng.menu.me.items.CraftingTermMenu;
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

/** Actual drive, terminal packets, extraction gesture and live removal/reinsertion. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpacetimeCellClientChecks {
 private static final BlockPos POS=new BlockPos(120,190,0);
 private static final AEItemKey LOG=AEItemKey.of(Items.OAK_LOG),IRON=AEItemKey.of(Items.IRON_INGOT),DIAMOND=AEItemKey.of(Items.DIAMOND);
 private static boolean started,done;private static int stage;private static long deadline,next;
 private static CompletableFuture<Void> work;private static CraftingTerminalPart terminal;private static ItemStack virtual;
 private static appeng.helpers.InterfaceLogicHost stocker;
 private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 private static Repo repo(MEStorageScreen<?> screen)throws Exception{var f=MEStorageScreen.class.getDeclaredField("repo");f.setAccessible(true);return (Repo)f.get(screen);}
 private static long count(Repo repo,AEKey key){return repo.getAllEntries().stream().filter(e->key.equals(e.getWhat())).mapToLong(e->e.getStoredAmount()).findFirst().orElse(0);}
 private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 private static DriveBlockEntity drive(ServerPlayer p){return (DriveBlockEntity)p.serverLevel().getBlockEntity(POS.east());}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.spacetimeCellChecks"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;org.ae2ts.ae2ts.terminal.TerminalPartitions.get().reset();PinnedKeys.clearPinnedKeys();mc.createWorldOpenFlows().openWorld("CellCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+2_000_000_000L;}
   if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setNoGravity(true);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(122.5,191,3.5,180,10);
    var l=p.serverLevel();l.setBlockAndUpdate(POS,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());l.setBlockAndUpdate(POS.east(),AEBlocks.DRIVE.block().defaultBlockState());
    PartHelper.setPart(l,POS.east(2),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
    var host=PartHelper.getPartHost(l,POS.east(2));if(host.getPart(Direction.SOUTH)!=null)host.removePartFromSide(Direction.SOUTH);
    terminal=PartHelper.setPart(l,POS.east(2),Direction.SOUTH,null,AEParts.CRAFTING_TERMINAL.get());
    var interfaceBlock=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("extendedae:oversize_interface"));
    if(interfaceBlock==net.minecraft.world.level.block.Blocks.AIR)interfaceBlock=AEBlocks.INTERFACE.block();
    l.setBlockAndUpdate(POS.east(3),interfaceBlock.defaultBlockState());
    stocker=(appeng.helpers.InterfaceLogicHost)l.getBlockEntity(POS.east(3));
    stocker.getConfig().setStack(0,new GenericStack(LOG,1000));
    var inv=drive(p).getInternalInventory();for(int i=0;i<inv.size();i++)inv.setItemDirect(i,ItemStack.EMPTY);
    virtual=SpacetimeCellRegistration.ITEM.toStack();var cfg=SpacetimeCellRegistration.ITEM.get().getConfigInventory(virtual);cfg.setStack(0,new GenericStack(LOG,1));cfg.setStack(1,new GenericStack(IRON,1));
    var finite=AEItems.ITEM_CELL_4K.stack();var cell=StorageCells.getCellInventory(finite,null);cell.insert(LOG,64,Actionable.MODULATE,IActionSource.empty());cell.insert(IRON,20,Actionable.MODULATE,IActionSource.empty());cell.insert(DIAMOND,7,Actionable.MODULATE,IActionSource.empty());
    inv.setItemDirect(0,virtual.copy());inv.setItemDirect(1,finite);
   });stage=1;return;}
   if(stage==1){server(p->{check(terminal.getActionableNode().isActive(),"Terminal online");report.append("INTERFACE ").append(stocker.getClass().getName()).append(" config=").append(stocker.getConfig().getStack(0)).append(" stored=").append(stocker.getStorage().getAmount(0)).append(" active=").append(((appeng.api.networking.security.IActionHost)stocker).getActionableNode().isActive()).append('\n');report.append(stocker.getStorage().getAmount(0)==1000?"PASS":"FAIL").append(" Actual interface automatically stocks 1000 logs from virtual supply\n");stocker.getStorage().setStack(0,null);check(terminal.getInventory().getAvailableStacks().get(LOG)==Long.MAX_VALUE,"Live drive combines virtual and finite log stock without overflow");check(MenuOpener.open(CraftingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Actual network crafting terminal opens");});stage=2;return;}
   if(!(mc.screen instanceof MEStorageScreen<?> screen))return;var repo=repo(screen);
   if(stage==2){check(count(repo,LOG)==Long.MAX_VALUE&&count(repo,IRON)==Long.MAX_VALUE,"Terminal packets show both marked items at exact long maximum");check(count(repo,DIAMOND)==7,"Unmarked finite item remains visible");capture("cell-mixed-terminal");
    var slot=screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry()!=null&&LOG.equals(r.getEntry().getWhat())).map(s->(RepoSlot)s).findFirst().orElseThrow();
    int x=screen.getGuiLeft()+slot.x+4,y=screen.getGuiTop()+slot.y+4;var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());screen.render(graphics,x,y,0);graphics.flush();screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);stage=3;next=System.nanoTime()+2_000_000_000L;return;}
   if(stage==3){check(screen.getMenu().getCarried().is(Items.OAK_LOG)&&screen.getMenu().getCarried().getCount()==64,"Actual terminal click extracts 64 logs");check(count(repo,LOG)==Long.MAX_VALUE,"Virtual quantity stays visible after extraction");server(p->{report.append(stocker.getStorage().getAmount(0)==1000?"PASS":"FAIL").append(" Actual interface refills after logs are removed stored=").append(stocker.getStorage().getAmount(0)).append('\n');stocker.getConfig().setStack(0,null);stocker.getStorage().setStack(0,null);p.getInventory().placeItemBackInInventory(p.containerMenu.getCarried());p.containerMenu.setCarried(ItemStack.EMPTY);drive(p).getInternalInventory().setItemDirect(0,ItemStack.EMPTY);});stage=4;return;}
   if(stage==4){check(count(repo,LOG)==64&&count(repo,IRON)==20&&count(repo,DIAMOND)==7,"Open terminal updates to real finite balance when virtual cell removed");capture("cell-removed-terminal");server(p->drive(p).getInternalInventory().setItemDirect(0,virtual.copy()));stage=5;return;}
   if(stage==5){check(count(repo,LOG)==Long.MAX_VALUE&&count(repo,IRON)==Long.MAX_VALUE,"Reinsertion updates same open terminal");server(p->{drive(p).getInternalInventory().setItemDirect(2,virtual.copy());p.closeContainer();check(MenuOpener.open(CraftingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Terminal reopens with duplicate virtual cells");});stage=6;return;}
   if(stage==6){check(count(repo,LOG)==Long.MAX_VALUE&&count(repo,IRON)==Long.MAX_VALUE&&count(repo,DIAMOND)==7,"Duplicate virtual cells plus finite cell remain visible after reopening");capture("cell-duplicate-terminal");server(p->{var inv=drive(p).getInternalInventory();for(int i=0;i<inv.size();i++)inv.setItemDirect(i,ItemStack.EMPTY);});stage=7;return;}
   if(stage==7){check(repo.getAllEntries().isEmpty(),"Removing ALL cells clears same open terminal completely");capture("cell-empty-terminal");server(p->{check(terminal.getInventory().getAvailableStacks().isEmpty(),"Empty drive has no real network stock");p.closeContainer();check(MenuOpener.open(CraftingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Reopen empty terminal");});stage=8;return;}
   if(stage==8){check(repo.getAllEntries().isEmpty(),"Reopened empty terminal has no phantom stock");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("spacetime-cell-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
