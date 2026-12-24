package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.client.gui.me.common.*;
import appeng.core.definitions.*;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.parts.reporting.CraftingTerminalPart;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class MysticalCropClientChecks {
 private static final BlockPos O=new BlockPos(0,180,0);
 private static final StringBuilder report=new StringBuilder();
 private static CompletableFuture<Void> work;private static boolean started,done;private static long deadline,next;private static int stage;
 private static CraftingTerminalPart terminal;
 private static AEItemKey key(String name){return AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:"+name)));}
 private static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
 private static TimeTechInterfaceBlockEntity host(ServerPlayer p){return (TimeTechInterfaceBlockEntity)p.level().getBlockEntity(O);}
 private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 private static Repo repo(MEStorageScreen<?> screen)throws Exception{var f=MEStorageScreen.class.getDeclaredField("repo");f.setAccessible(true);return (Repo)f.get(screen);}
 private static long count(Repo repo,AEKey key){return repo.getAllEntries().stream().filter(e->key.equals(e.getWhat())).mapToLong(e->e.getStoredAmount()).findFirst().orElse(0);}
 private static void setup(ServerPlayer p){
  var l=p.serverLevel();p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.connection.teleport(.5,182,4.5,180,40);
  l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0,l.getServer());
  l.setBlock(O.below(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  l.setBlock(O,TimeTechInterfaceRegistration.TIME_BLOCK.get().defaultBlockState(),3);l.setBlock(O.above(),AEBlocks.DRIVE.block().defaultBlockState(),3);
  var drive=(DriveBlockEntity)l.getBlockEntity(O.above());drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());drive.getInternalInventory().setItemDirect(1,AEItems.ITEM_CELL_64K.stack());
  var crop=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mysticalagriculture:sulfur_crop"));check(crop instanceof CropBlock,"Real sulfur crop registered");
  l.setBlock(O.east().below(),Blocks.FARMLAND.defaultBlockState(),3);l.setBlock(O.east(),crop.defaultBlockState(),3);
  l.setBlock(O.west().below(),Blocks.FARMLAND.defaultBlockState(),3);l.setBlock(O.west(),crop.defaultBlockState(),3);
  PartHelper.setPart(l,O.south(),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
  terminal=PartHelper.setPart(l,O.south(),Direction.SOUTH,null,AEParts.CRAFTING_TERMINAL.get());
 }
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.mysticalCropChecks"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;org.ae2ts.ae2ts.terminal.TerminalPartitions.get().reset();PinnedKeys.clearPinnedKeys();mc.createWorldOpenFlows().openWorld("MysticalCropCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+3_000_000_000L;}
   if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(MysticalCropClientChecks::setup);stage=1;return;}
   if(stage==1){capture("sulfur-interface-world");server(p->{
    var h=host(p);check(h.getMainNode().isActive()&&terminal.getActionableNode().isActive(),"Time interface and terminal online");
    check(h.timeLogic().getConfig().isEmpty(),"Crop production needs no time-slot configuration");
    var net=h.timeLogic().grid().getStorageService().getInventory();check(net.insert(TimeKey.INSTANCE,600_000,Actionable.MODULATE,h.timeLogic().source())==600_000,"Real time cell accepts 600 B for two crops");
    check(MenuOpener.open(CraftingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Actual network crafting terminal opens");
   });stage=2;return;}
   if(!(mc.screen instanceof MEStorageScreen<?> screen))return;
   if(stage==2){var r=repo(screen);
    for(var name:java.util.List.of("sulfur_essence","sulfur_seeds","fertilized_essence"))check(count(r,key(name))==2000,"Terminal packet shows two real sulfur crops producing 2000 "+name);
    capture("sulfur-essence-terminal");
    server(p->{var h=host(p);var net=h.timeLogic().grid().getStorageService().getInventory();check(net.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,h.timeLogic().source())==0,"Exactly two 300 B payments, no extra charge");
     check(h.getReturnInventory().isEmpty(),"All paid products entered real item cell");
     for(var target:java.util.List.of(O.east(),O.west()))check(p.level().getBlockState(target).getValue(CropBlock.AGE)==0,"Original sulfur crop stays planted at age zero");
     h.returnItemsToNetwork();h.returnItemsToNetwork();
    });stage=3;return;}
   if(stage==3){check(count(repo(screen),key("sulfur_essence"))==2000,"No-time cycles leave terminal essence unchanged");
    var slot=screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry()!=null&&key("sulfur_essence").equals(r.getEntry().getWhat())).map(s->(RepoSlot)s).findFirst().orElseThrow();
    int x=screen.getGuiLeft()+slot.x+4,y=screen.getGuiTop()+slot.y+4;var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());screen.render(graphics,x,y,0);graphics.flush();screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);stage=4;next=System.nanoTime()+2_000_000_000L;return;
   }
   if(stage==4){check(screen.getMenu().getCarried().is(key("sulfur_essence").getItem())&&screen.getMenu().getCarried().getCount()==64,"Actual terminal click extracts 64 sulfur essence");check(count(repo(screen),key("sulfur_essence"))==1936,"Terminal and drive balance update after real extraction");capture("sulfur-essence-extracted");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("mystical-crop-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
