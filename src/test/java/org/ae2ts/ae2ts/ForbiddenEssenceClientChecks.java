package org.ae2ts.ae2ts;

import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.client.gui.me.common.*;
import appeng.core.definitions.*;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.parts.reporting.CraftingTerminalPart;
import mezz.jei.api.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.compat.faa.*;
import org.ae2ts.ae2ts.integration.jei.ForbiddenEssenceJeiPlugin;
import java.nio.file.*;

@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ForbiddenEssenceClientChecks implements IModPlugin {
 private static IJeiRuntime jei;private static boolean opened,done;private static int stage;private static long deadline,next;
 private static java.util.concurrent.CompletableFuture<Void> work;private static CraftingTerminalPart terminal;
 private static final BlockPos P=new BlockPos(201,190,0);private static final StringBuilder report=new StringBuilder();
 private static net.minecraft.world.item.ItemStack savedCell;
 private static int spawnerTier;
 private static org.ae2ts.ae2ts.meinterface.TimeTechInterfacePart spawnerPart;
 private static appeng.blockentity.storage.DriveBlockEntity drive(net.minecraft.server.level.ServerPlayer p){return (appeng.blockentity.storage.DriveBlockEntity)p.serverLevel().getBlockEntity(P.west());}
 @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:forbidden_essence_checks");}
 @Override public void onRuntimeAvailable(IJeiRuntime runtime){jei=runtime;}
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
 private static Repo repo(MEStorageScreen<?> screen)throws Exception{var f=MEStorageScreen.class.getDeclaredField("repo");f.setAccessible(true);return (Repo)f.get(screen);}
 private static long count(Repo repo,AEKey key){return repo.getAllEntries().stream().filter(e->e.getWhat()==key).mapToLong(e->e.getStoredAmount()).sum();}
 private static void screenshot(String file)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(file));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.forbiddenEssenceChecks")||mc.getOverlay()!=null)return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1100,760);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null||jei==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+3_000_000_000L;}
   if(System.nanoTime()<next)return;
   if(stage==0){
    if(Boolean.getBoolean("ae2ts.essenceBookmarkReload"))for(var key:EssenceKey.VALUES)check(jei.getBookmarkManager().contains(jei.getIngredientManager().createTypedIngredient(ForbiddenEssenceJeiPlugin.TYPE,key).orElseThrow()),"Actual restart reloads saved JEI bookmark "+key.name());
    mc.setScreen(null);PinnedKeys.clearPinnedKeys();server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(202.5,191,4.5,180,10);var l=p.serverLevel();
    l.setBlockAndUpdate(P.west(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
    for(int i=0;i<4;i++){var pos=P.east(i);l.setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());ForbiddenEssenceGameTests.jar(l,pos.south(),EssenceKey.VALUES.get(i),1234+i*1000);ForbiddenEssenceGameTests.bus(l,pos);}
    terminal=PartHelper.setPart(l,P,Direction.NORTH,null,AEParts.CRAFTING_TERMINAL.get());
    if(Boolean.getBoolean("ae2ts.eaepEssenceClient")){
     var old=new net.minecraft.nbt.CompoundTag();terminal.writeToNBT(old,p.registryAccess());old.remove("Ae2tsEssenceTypeKnown");
     var types=new net.minecraft.nbt.ListTag();types.add(net.minecraft.nbt.StringTag.valueOf("ae2:i"));old.put("enabledKeyTypes",types);
     terminal.readFromNBT(old,p.registryAccess());
     check(terminal.getKeyTypeSelection().isEnabled(EssenceKeyType.INSTANCE),"Old saved terminal automatically enables new essence type");
     check(!terminal.getKeyTypeSelection().isEnabled(AEKeyType.fluids()),"Migration preserves unrelated disabled fluid display");
    }
   });stage=1;return;}
   if(stage==1){server(p->{check(terminal.getMainNode().isActive(),"Real AE terminal is online");check(MenuOpener.open(CraftingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Open real terminal with native FAA jar buses");});stage=2;return;}
   if(!(mc.screen instanceof MEStorageScreen<?> screen))return;var repo=repo(screen);
   if(stage==2){
    var manager=jei.getIngredientManager();check(manager.getAllIngredients(ForbiddenEssenceJeiPlugin.TYPE).size()==4,"JEI browsable collection includes exactly four native essences");
    for(int i=0;i<4;i++){
     var key=EssenceKey.VALUES.get(i);check(count(repo,key)==1234+i*1000,"Real terminal packet quantity "+key.name());
     var sprite=mc.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.parse("ae2ts:block/essence_"+key.name()));
     check(sprite.contents().name().toString().equals("ae2ts:block/essence_"+key.name()),"Atlas contains original icon "+key.name());
     var slot=screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry()!=null&&r.getEntry().getWhat()==key).findFirst().orElseThrow();
     int x=screen.getGuiLeft()+slot.x+5,y=screen.getGuiTop()+slot.y+5;
     var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());screen.render(graphics,x,y,0);graphics.flush();
     var hit=jei.getScreenHelper().getClickableIngredientUnderMouse(screen,x,y).filter(c->c.getIngredient()==key).findFirst().orElseThrow();
     var typed=manager.createTypedIngredient(ForbiddenEssenceJeiPlugin.TYPE,key).orElseThrow();
     if(!jei.getBookmarkManager().contains(typed))check(jei.getBookmarkManager().add(hit.getTypedIngredient()),"Bookmark real hovered essence "+key.name());
     check(jei.getBookmarkManager().contains(typed),"JEI bookmark retained "+key.name());
     var codec=manager.getIngredientCodec(ForbiddenEssenceJeiPlugin.TYPE);var json=codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,key).getOrThrow();
     check(codec.parse(com.mojang.serialization.JsonOps.INSTANCE,json).getOrThrow()==key,"JEI saved bookmark codec roundtrip "+key.name());
     var converters=Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters");
     var converter=converters.getMethod("getConverter",mezz.jei.api.ingredients.IIngredientType.class).invoke(null,ForbiddenEssenceJeiPlugin.TYPE);
     var api=Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter");
     check(api.getMethod("getIngredientFromStack",GenericStack.class).invoke(converter,new GenericStack(key,12))==key,"AE JEI converter recognizes "+key.name());
     check(api.getMethod("getStackFromIngredient",Object.class).invoke(converter,key).equals(new GenericStack(key,1)),"JEI ghost marker uses one native essence unit "+key.name());
    }
    check(repo.getAllEntries().stream().noneMatch(e->e.getWhat() instanceof AEFluidKey),"Packaged FAA loaded without duplicate virtual fluids in terminal");
    jei.getIngredientFilter().setFilterText("@ae2ts");stage=3;next=System.nanoTime()+2_000_000_000L;return;
   }
   if(stage==3){screenshot("forbidden-essence-terminal.png");server(p->{var be=p.serverLevel().getBlockEntity(P.south());ForbiddenEssenceGameTests.call(be,"addEssence",new Class[]{int.class},10);be.setChanged();});stage=4;return;}
   if(stage==4){check(count(repo,EssenceKey.BLOOD)==1244,"Open terminal receives native quantity change");server(p->p.serverLevel().removeBlock(P.south(),false));stage=5;return;}
   if(stage==5){check(count(repo,EssenceKey.BLOOD)==0&&count(repo,EssenceKey.SOULS)==2234,"Removing one jar clears only its real quantity");screenshot("forbidden-essence-removed.png");
    server(p->{var l=p.serverLevel();for(int i=0;i<4;i++)l.removeBlock(P.east(i).south(),false);
     l.setBlockAndUpdate(P.west(),AEBlocks.DRIVE.block().defaultBlockState());savedCell=AEItems.ITEM_CELL_1K.stack();
     var inv=appeng.api.storage.StorageCells.getCellInventory(savedCell,null);for(int i=0;i<4;i++)check(inv.insert(EssenceKey.VALUES.get(i),700+i,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty())==700+i,"Actual item disk accepts native essence "+i);
     inv.insert(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),9,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());drive(p).getInternalInventory().setItemDirect(0,savedCell);
    });stage=6;return;
   }
   if(stage==6){for(int i=0;i<4;i++)check(count(repo,EssenceKey.VALUES.get(i))==700+i,"Real terminal displays essence stored solely on item disk "+i);
    check(repo.getAllEntries().stream().anyMatch(e->AEItemKey.of(net.minecraft.world.item.Items.DIAMOND).equals(e.getWhat())&&e.getStoredAmount()==9),"Real terminal also displays ordinary item from mixed disk");
    screenshot("forbidden-essence-item-cell-terminal.png");server(p->{savedCell=drive(p).getInternalInventory().getStackInSlot(0).copy();drive(p).getInternalInventory().setItemDirect(0,net.minecraft.world.item.ItemStack.EMPTY);});stage=7;return;
   }
   if(stage==7){check(repo.getAllEntries().isEmpty(),"Removing the only item disk clears all essence and item entries");server(p->{var data=savedCell.save(p.registryAccess());savedCell=net.minecraft.world.item.ItemStack.parse(p.registryAccess(),data).orElseThrow();drive(p).getInternalInventory().setItemDirect(0,savedCell);});stage=8;return;}
   if(stage==8){for(int i=0;i<4;i++)check(count(repo,EssenceKey.VALUES.get(i))==700+i,"Reinserted NBT-restored item disk updates open terminal "+i);stage=9;}
   if(stage==9){server(p->{
    var l=p.serverLevel();var cable=P.east(4);l.removeBlock(cable.above(),false);l.removeBlock(cable,false);
    PartHelper.setPart(l,cable,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
    var item=spawnerTier==0?org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_PART.get():spawnerTier==1?org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.CATCHUP_PART.get():org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.SURPASS_PART.get();
    spawnerPart=PartHelper.setPart(l,cable,Direction.UP,null,item);l.setBlockAndUpdate(cable.above(),net.minecraft.world.level.block.Blocks.SPAWNER.defaultBlockState());
    var sp=(net.minecraft.world.level.block.entity.SpawnerBlockEntity)l.getBlockEntity(cable.above());sp.getSpawner().setEntityId(net.minecraft.world.entity.EntityType.BAT,l,l.random,cable.above());
    var inv=drive(p).getInternalInventory();inv.clear();inv.setItemDirect(0,Item.ModItem.TIME_STORAGE_CELL_256K.toStack());
    var output=Boolean.getBoolean("ae2ts.eaepEssenceClient")?new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("extendedae_plus:infinity_biginteger_cell"))):AEItems.ITEM_CELL_64K.stack();
    check(!output.isEmpty(),"Actual spawner destination disk exists tier "+spawnerTier);inv.setItemDirect(1,output);
   });stage=10;return;}
   if(stage==10){server(p->{check(spawnerPart.getMainNode().isActive(),"Actual client world spawner part online tier "+spawnerTier);
    check(terminal.getInventory().insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,new long[]{300_000,3_000_000,10_000_000}[spawnerTier],appeng.api.config.Actionable.MODULATE,spawnerPart.timeLogic().source())==new long[]{300_000,3_000_000,10_000_000}[spawnerTier],"Fund one real spawner batch tier "+spawnerTier);
   });stage=11;return;}
   if(stage==11){
    for(var key:EssenceKey.VALUES)check(count(repo,key)==new int[]{10,150,2000}[spawnerTier],"Actual terminal receives paid spawner essence "+key.name()+" tier "+spawnerTier);
    var scrap=AEItemKey.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("forbidden_arcanus:spawner_scrap")));
    check(repo.getAllEntries().stream().filter(e->scrap.equals(e.getWhat())).mapToLong(e->e.getStoredAmount()).sum()==new int[]{1,10,100}[spawnerTier],"Actual terminal receives native spawner scrap tier "+spawnerTier);
    check(count(repo,org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)==0,"Real network consumed exactly one matching time fee tier "+spawnerTier);
    if(spawnerTier==2){var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());screen.render(graphics,-1,-1,0);graphics.flush();screenshot("forbidden-spawner-terminal.png");done=true;finish();return;}
    spawnerTier++;stage=9;
   }
  }catch(Throwable t){t.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(t).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("forbidden-essence-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
