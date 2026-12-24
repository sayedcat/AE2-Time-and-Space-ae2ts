package org.ae2ts.ae2ts;
import Item.ModItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.ae2ts.ae2ts.compat.magic.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.nio.file.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class RootsClientChecks {
 private static final BlockPos P=new BlockPos(50,190,0);
 private static boolean opened,done;private static int stage,frames,tier,kind;private static long deadline;
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 @SubscribeEvent public static void frame(net.neoforged.neoforge.client.event.ClientTickEvent.Post event)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.rootsChecks"))return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened&&mc.getOverlay()==null&&mc.screen!=null){opened=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
   if(opened)checkTimeout();if(mc.getOverlay()!=null||mc.level==null||mc.player==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}if(++frames<30)return;
   if(stage==0){if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;
    server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(50.5,191,3.5,180,0);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();
     p.serverLevel().setBlockAndUpdate(P,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());p.serverLevel().setBlockAndUpdate(P,BuiltInRegistries.BLOCK.get(ResourceLocation.parse(kind==0?"roots:grove_crafter":"roots:pyre")).defaultBlockState());
     p.setShiftKeyDown(true);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());interact(p);
     var host=(TimeMagicHost)p.serverLevel().getBlockEntity(P);check(host.ae2ts$timeMagic().infiltrated&&!host.ae2ts$timeMagic().installed(),"Scissors interact with actual native altar");
     p.setShiftKeyDown(false);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,(tier==0?ConjugatePatternProviderRegistration.ITEM:ConjugatePatternProviderRegistration.EXTENDED_ITEM).toStack());interact(p);
     check(host.ae2ts$timeMagic().installed()&&host.ae2ts$timeMagic().capacity()==(tier==0?36:72),"Real provider installs tier "+tier);
     var recipe=(mysticmods.roots.api.recipe.IRootsRecipe<?>)p.serverLevel().getRecipeManager().byKey(ResourceLocation.parse(kind==0?"roots:grove/runic_shears":"roots:pyre/bafflecap")).orElseThrow().value();
     var inputs=new appeng.api.stacks.KeyCounter();for(var ingredient:recipe.getIngredients())inputs.add(appeng.api.stacks.AEItemKey.of(ingredient.getItems()[0]),1);
     var result=recipe.getResultItem(p.serverLevel().registryAccess());
     var pattern=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(inputs.spliterator(),false).map(e->new appeng.api.stacks.GenericStack(e.getKey(),e.getLongValue())).toList(),java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(result),result.getCount())));
     host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeMagic().capacity()-1,pattern);host.getLogic().updatePatterns();p.serverLevel().setBlockAndUpdate(P.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
    });stage=1;return;
   }
   if(stage==1){server(p->{p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));interact(p);check(p.containerMenu instanceof TimeMagicMenu,"Ordinary right click directly opens pattern menu");});stage=2;return;}
   if(stage==2){if(!(mc.screen instanceof TimeMagicScreen screen))return;var m=screen.getMenu();check(m.pages()==(tier==0?1:2),"Client menu matches installed capacity");
    var host=(TimeMagicHost)mc.level.getBlockEntity(P);check(host.ae2ts$timeMagic().installed(),"Native final update packet synchronizes embedded provider");
    check(screen.getTitle().getString().equals(kind==0?"时间林地合成台":"时间篝火"),"Actual translated Roots altar title");
    check(mc.getResourceManager().getResource(ResourceLocation.parse("ae2:screens/ae2ts/time_magic.json")).isPresent(),"Shared pattern screen resource resolves");
    screenshot("roots-"+kind+"-"+tier+"-patterns.png");if(tier>0)m.selectPage(1);stage=3;return;
   }
   if(stage==3){var screen=(TimeMagicScreen)mc.screen;if(tier>0&&screen.getMenu().page!=1)return;stage=5;frames=0;return;}
   if(stage==5){var screen=(TimeMagicScreen)mc.screen;var m=screen.getMenu();
    var slots=m.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);check(slots.getLast().isActive()&&!slots.getLast().getItem().isEmpty(),"Last real pattern synchronizes on correct page");
    if(tier>0){check(!slots.getFirst().isActive(),"Extended page hides first page slots");screenshot("roots-"+kind+"-extended.png");}
    server(p->{var host=(TimeMagicHost)p.serverLevel().getBlockEntity(P);var tag=new net.minecraft.nbt.CompoundTag();
     var accessor=snownee.jade.impl.WailaClientRegistration.instance().blockAccessor().level(p.serverLevel()).player(p).blockState(host.getBlockEntity().getBlockState()).blockEntity(host.getBlockEntity()).hit(new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(P),Direction.SOUTH,P,false)).serverData(tag).build();
     org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE.appendServerData(tag,accessor);
     check(tag.getString("ae2ts:time_magic_name").equals(kind==0?"block.ae2ts.time_grove_crafter":"block.ae2ts.time_pyre"),"Jade reports correct time altar name");check(!tag.contains("ae2ts:time_magic_status"),"Idle altar has no red task warning");p.closeContainer();});stage=4;return;
   }
   if(stage==4){if(tier==0){tier=1;stage=0;return;}if(kind==0){kind=1;tier=0;stage=0;return;}done=true;finish();}
  }catch(Throwable e){e.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(e).append('\n');done=true;finish();}
 }
 private static void checkTimeout(){if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);}
 private static void interact(net.minecraft.server.level.ServerPlayer p){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p,net.minecraft.world.InteractionHand.MAIN_HAND,P,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(P),Direction.SOUTH,P,false)));}
 private static void screenshot(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name));}}
 private static void finish()throws Exception{Files.writeString(Path.of("roots-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
