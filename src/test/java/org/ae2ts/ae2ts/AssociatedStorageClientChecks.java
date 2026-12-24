package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.api.stacks.AEItemKey;
import appeng.api.config.Actionable;
import appeng.api.storage.StorageCells;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.*;
import appeng.blockentity.storage.DriveBlockEntity;
import org.ae2ts.ae2ts.terminal.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class AssociatedStorageClientChecks {
 private static final BlockPos P=new BlockPos(120,190,0),DRIVE=P.east(),BARREL=P.south(2);
 private static final StringBuilder report=new StringBuilder();private static CompletableFuture<Void> work;
 private static boolean started,done,inFrame;private static int stage;private static long next,deadline,highlightStart;private static SpacetimeInventoryTerminalPart terminal;
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=CompletableFuture.runAsync(()->action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid)),mc.getSingleplayerServer());}
 private static void setup(ServerPlayer player){var l=player.serverLevel();player.setGameMode(GameType.CREATIVE);player.setNoGravity(true);player.closeContainer();
  for(var p:BlockPos.betweenClosed(P.offset(-3,-2,-3),P.offset(6,3,5)))l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
  l.setBlock(P.west(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);PartHelper.setPart(l,P,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));terminal=PartHelper.setPart(l,P,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
  l.setBlock(DRIVE,AEBlocks.DRIVE.block().defaultBlockState(),3);var drive=(DriveBlockEntity)l.getBlockEntity(DRIVE);
  for(int i=0;i<8;i++){var cell=(i%2==0?AEItems.ITEM_CELL_4K:AEItems.ITEM_CELL_16K).stack();StorageCells.getCellInventory(cell,null).insert(AEItemKey.of(Items.OAK_LOG),392+i*31,Actionable.MODULATE,IActionSource.empty());drive.getInternalInventory().setItemDirect(i,cell);}
  PartHelper.setPart(l,P.south(),null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));PartHelper.setPart(l,P.south(),Direction.SOUTH,null,AEParts.STORAGE_BUS.get());l.setBlock(BARREL,Blocks.BARREL.defaultBlockState(),3);((BarrelBlockEntity)l.getBlockEntity(BARREL)).setItem(0,new ItemStack(Items.OAK_LOG,43));
  terminal.marker().setItemDirect(0,new ItemStack(Items.OAK_LOG));player.connection.teleport(120.5,189, -4,0,0);
 }
 private static void capture(String name)throws Exception{org.lwjgl.glfw.GLFW.glfwSetCursorPos(Minecraft.getInstance().getWindow().getWindow(),0,0);try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||inFrame||!Boolean.getBoolean("ae2ts.associatedStorageChecks"))return;inFrame=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("UI timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+3_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(AssociatedStorageClientChecks::setup);stage=1;return;}
   if(stage==1){server(p->appeng.menu.MenuOpener.open(SpacetimeInventoryTerminalRegistration.MENU.get(),p,appeng.menu.locator.MenuLocators.forPart(terminal)));stage=2;return;}
   if(stage==9){check(DRIVE.equals(TerminalFlowLocatorHighlight.highlightedPosition()),"Drive row click locates actual drive and persists after GUI closes");capture("associated-storage-highlight");stage=10;next=highlightStart+10_300_000_000L;return;}
   if(stage==10){check(TerminalFlowLocatorHighlight.highlightedPosition()==null,"Actual locator expires after ten seconds");server(p->appeng.menu.MenuOpener.open(SpacetimeInventoryTerminalRegistration.MENU.get(),p,appeng.menu.locator.MenuLocators.forPart(terminal)));stage=11;return;}
   if(!(mc.screen instanceof SpacetimeInventoryScreen screen))return;var menu=screen.getMenu();int x=screen.getGuiLeft(),y=screen.getGuiTop();
   if(stage==2){check(!menu.storageView&&menu.online,"Original flow menu remains online");check(net.minecraft.network.chat.Component.translatable("gui.ae2ts.flow.associated_storage").getString().equals("关联存储"),"Chinese button label loaded");capture("associated-storage-entry");check(screen.mouseClicked(x+114,y+10,0),"Real header button click handled");screen.mouseReleased(x+114,y+10,0);stage=3;next=System.nanoTime()+2_000_000_000L;return;}
   if(stage==3){check(menu.storageView&&menu.associatedRows().size()==6&&menu.storagePages==2,"Native action opens six-row storage page");check(menu.associatedRows().stream().filter(r->!r.disk().isEmpty()).count()>=5,"Drive and cell icons supplied");check(menu.associatedRows().stream().anyMatch(r->r.icon().equals("minecraft:barrel")&&r.amount().equals("43")),"Real barrel listed with exact contents");capture("associated-storage-list");check(screen.mouseScrolled(x+160,y+96,0,-1),"Wheel advances storage page");stage=4;next=System.nanoTime()+1_500_000_000L;return;}
   if(stage==4){check(menu.storagePage==1&&menu.associatedRows().stream().anyMatch(r->r.slot()==7),"Last disk visible after wheel scroll");capture("associated-storage-page-two");screen.mouseClicked(x+212,y+48,0);stage=5;next=System.nanoTime()+1_500_000_000L;return;}
   if(stage==5){check(menu.storagePage==0,"Previous page arrow returns");int row=-1;for(int i=0;i<menu.associatedRows().size();i++)if(menu.associatedRows().get(i).icon().equals("minecraft:barrel"))row=i;check(row>=0,"Barrel visible for location click");screen.mouseClicked(x+259,y+63+row*14,0);highlightStart=System.nanoTime();stage=6;next=System.nanoTime()+500_000_000L;return;}
   if(stage==6){check(BARREL.equals(TerminalFlowLocatorHighlight.highlightedPosition()),"Server packet highlights physical barrel rather than storage bus");capture("associated-storage-located");screen.mouseClicked(x+114,y+10,0);screen.mouseReleased(x+114,y+10,0);stage=7;next=System.nanoTime()+1_000_000_000L;return;}
   if(stage==7){check(!menu.storageView,"Back button restores original flow page");screen.mouseClicked(x+114,y+10,0);screen.mouseReleased(x+114,y+10,0);stage=8;next=System.nanoTime()+1_000_000_000L;return;}
   if(stage==8){check(menu.storageView,"Storage page reopens");var rows=menu.associatedRows();int row=0;while(row<rows.size()&&rows.get(row).disk().isEmpty())row++;check(row<rows.size(),"Drive row available");screen.mouseClicked(x+45,y+63+row*14,0);highlightStart=System.nanoTime();stage=80;next=System.nanoTime()+500_000_000L;return;}
   if(stage==80){check(DRIVE.equals(TerminalFlowLocatorHighlight.highlightedPosition()),"Clicking device row itself locates drive");server(p->p.closeContainer());stage=9;return;}
   if(stage==11){screen.mouseClicked(x+114,y+10,0);screen.mouseReleased(x+114,y+10,0);server(p->{var drive=(DriveBlockEntity)p.serverLevel().getBlockEntity(DRIVE);drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);p.serverLevel().removeBlock(BARREL,false);});stage=12;return;}
   if(stage==12){check(menu.storageView&&menu.associatedRows().stream().noneMatch(r->r.slot()==0||r.icon().equals("minecraft:barrel")),"Same open page removes taken disk and destroyed barrel");capture("associated-storage-removed");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}finally{inFrame=false;}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("associated-storage-client-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
