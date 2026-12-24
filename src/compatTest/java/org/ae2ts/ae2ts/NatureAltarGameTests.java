package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.*;
import appeng.core.definitions.AEBlocks;
import de.ellpeck.naturesaura.blocks.multi.Multiblocks;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityNatureAltar;
import de.ellpeck.naturesaura.recipes.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.magic.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class NatureAltarGameTests {
 public static final BlockPos P=new BlockPos(12,6,12);
 public static ResourceLocation id(String s){return ResourceLocation.parse(s);}
 public static Block block(String s){return BuiltInRegistries.BLOCK.get(id(s));}
 public record Fixture(TimeMagicHost host,BlockEntityNatureAltar altar,IPatternDetails pattern,KeyCounter[] inputs,ItemStack output,AltarRecipe recipe){}
 public static void interact(net.minecraft.server.level.ServerPlayer player,BlockPos pos){
  net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,net.minecraft.world.InteractionHand.MAIN_HAND,pos,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.UP,pos,false)));
 }
 public static void structure(net.minecraft.world.level.Level level,BlockPos pos){
  Multiblocks.ALTAR.forEach(pos,'\0',(p,m)->{level.setBlock(p,m.defaultState(),3);return true;});
 }
 public static Fixture setup(GameTestHelper h,boolean extended,String recipe){
  structure(h.getLevel(),h.absolutePos(P));h.setBlock(P,block("naturesaura:nature_altar"));
  var altar=(BlockEntityNatureAltar)h.getBlockEntity(P);var host=(TimeMagicHost)altar;
  var r=(AltarRecipe)h.getLevel().getRecipeManager().byKey(id("naturesaura:altar/"+recipe)).orElseThrow().value();
  var input=r.input.getItems()[0].copyWithCount(1);var output=r.output.copy();var pool=new KeyCounter();pool.add(AEItemKey.of(input),1);
  var player=GameTestPlayers.create(h);try{
   player.setShiftKeyDown(true);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());interact(player,altar.getBlockPos());h.assertTrue(host.ae2ts$timeMagic().infiltrated,"Scissors infiltrate original altar");
   player.setShiftKeyDown(false);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,(extended?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).toStack());interact(player,altar.getBlockPos());h.assertTrue(host.ae2ts$timeMagic().installed(),"Real conjugate provider installed");
  }finally{player.connection.disconnect(Component.literal("done"));}
  var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(input),1)),List.of(new GenericStack(AEItemKey.of(output),output.getCount())));
  host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeMagic().capacity()-1,encoded);host.getLogic().updatePatterns();
  h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
  return new Fixture(host,altar,PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{pool},output,r);
 }
 public static long returned(Fixture f){var inv=f.host.getLogic().getReturnInv();long total=0;for(int i=0;i<inv.size();i++)if(AEItemKey.of(f.output).equals(inv.getKey(i)))total+=inv.getAmount(i);return total;}
 private static int timer(Fixture f){return f.altar.saveWithoutMetadata(f.altar.getLevel().registryAccess()).getInt("timer");}
 private static void start(GameTestHelper h,Fixture f){h.assertTrue(NatureTimeAdapter.structure(f.host),"Actual multiblock matches");h.assertTrue(f.host.getActionableNode()!=null&&f.host.getActionableNode().isActive(),"Actual AE grid online");h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native dispatch accepted: "+f.host.ae2ts$timeMagic().status);}
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void nativeDurationAndAuraPayment(GameTestHelper h){
  var f=setup(h,false,"infused_iron");h.runAtTickTime(100,()->{
   // Full capacity and only 80 native ticks prevent natural intake from affecting this check.
   f.altar.container.storeAura(500000,false);start(h,f);int payment=net.minecraft.util.Mth.ceil(f.recipe.aura/(double)f.recipe.time);
   h.runAfterDelay(1,()->h.assertTrue(timer(f)==1&&returned(f)==0,"First tick progresses once without instant product"));
   h.runAfterDelay(79,()->h.assertTrue(timer(f)==79&&returned(f)==0,"No product before native duration"));
   h.runAfterDelay(80,()->{h.assertTrue(returned(f)==1&&!f.host.ae2ts$timeMagic().task,"Exact native 80t completion");
    // Native aura intake is at most 300/t; separately verify exact native drain using a direct completed tick below.
    h.assertTrue(f.altar.container.getStoredAura()>=500000-payment*80,"No extra aura cost invented");h.succeed();});
  });
 }
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void exactNativeTickPaymentAndInsufficientAura(GameTestHelper h){
  var f=setup(h,false,"infused_iron");h.runAtTickTime(100,()->{start(h,f);int required=net.minecraft.util.Mth.ceil(f.recipe.aura/(double)f.recipe.time);
   // Saturate storage, tick once: native collection sees no room, then exactly one native payment.
   f.altar.container.storeAura(500000,false);f.altar.tick();h.assertTrue(timer(f)==1&&f.altar.container.getStoredAura()==500000-required,"Exact original ceil(aura/time) payment");
   f.altar.container.drainAura(500000,false);
   // Remove local natural aura using its real API, including all intake spots in the bounded area.
   var center=f.altar.getBlockPos();for(int i=0;i<100;i++){var spot=de.ellpeck.naturesaura.api.aura.chunk.IAuraChunk.getHighestSpot(h.getLevel(),center,20,center);if(de.ellpeck.naturesaura.api.aura.chunk.IAuraChunk.getAuraInArea(h.getLevel(),center,20)<=0)break;de.ellpeck.naturesaura.api.aura.chunk.IAuraChunk.getAuraChunk(h.getLevel(),spot).drainAura(spot,1000000);}
   int before=timer(f);f.altar.tick();h.assertTrue(timer(f)==before&&returned(f)==0&&f.host.ae2ts$timeMagic().task,"Insufficient aura pauses without creating output");
   f.altar.container.storeAura(100000,false);h.succeedWhen(()->h.assertTrue(returned(f)==1&&!f.host.ae2ts$timeMagic().task,"Replenished real aura resumes once"));
  });
 }
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void structureAndForeignMaterialRejectAtomically(GameTestHelper h){
  var f=setup(h,false,"infused_stone");h.runAtTickTime(100,()->{
   var broken=P.offset(4,0,0);var old=h.getBlockState(broken);h.setBlock(broken,Blocks.AIR);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Missing structure rejects");h.assertTrue(f.inputs[0].get(AEItemKey.of(Items.STONE))==1,"Reject retains ingredient");
   h.setBlock(broken,old);f.altar.items.setStackInSlot(0,new ItemStack(Items.DIRT));h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Foreign item never replaced");h.assertTrue(f.altar.items.getStackInSlot(0).is(Items.DIRT),"Foreign material retained");h.succeed();
  });
 }
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void structureBreakDuringCraftPausesImmediately(GameTestHelper h){
  var f=setup(h,false,"infused_iron");h.runAtTickTime(100,()->{f.altar.container.storeAura(500000,false);start(h,f);
   h.runAfterDelay(10,()->{int before=timer(f);var p=P.offset(4,0,0);var old=h.getBlockState(p);h.setBlock(p,Blocks.AIR);
    h.runAfterDelay(45,()->{h.assertTrue(timer(f)==before&&returned(f)==0,"Broken structure pauses every native tick");h.setBlock(p,old);h.succeedWhen(()->h.assertTrue(returned(f)==1&&!f.host.ae2ts$timeMagic().task,"Repair resumes existing progress"));});
   });
  });
 }
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void catalystRequiredAndNotConsumed(GameTestHelper h){
  var holder=h.getLevel().getRecipeManager().getAllRecipesFor(ModRecipes.ALTAR_TYPE).stream().filter(x->x.value().catalyst!=net.minecraft.world.item.crafting.Ingredient.EMPTY&&x.value().time<=300).findFirst().orElseThrow();
  var f=setup(h,false,holder.id().getPath().substring("altar/".length()));
  var catalyst=(BlockItem)f.recipe.catalyst.getItems()[0].getItem();var target=P.offset(-2,1,-2);
  h.runAtTickTime(100,()->{h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Missing catalyst rejects");h.assertFalse(f.inputs[0].isEmpty(),"Catalyst failure preserves ingredients");h.setBlock(target,catalyst.getBlock());f.altar.container.storeAura(500000,false);start(h,f);
   h.runAfterDelay(2,()->{int t=timer(f);h.setBlock(target,Blocks.AIR);h.runAfterDelay(5,()->{h.assertTrue(timer(f)==t&&returned(f)==0,"Removing catalyst pauses immediately");h.setBlock(target,catalyst.getBlock());h.succeedWhen(()->{h.assertTrue(returned(f)==f.output.getCount(),"Catalyst recipe returns actual product");h.assertTrue(h.getBlockState(target).is(catalyst.getBlock()),"Catalyst block not consumed");});});});
  });
 }
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void nbtOfflineProgressAndPacket(GameTestHelper h){
  var f=setup(h,true,"infused_iron");h.runAtTickTime(100,()->{f.altar.container.storeAura(500000,false);start(h,f);h.runAfterDelay(20,()->{
   int progress=timer(f);h.setBlock(P.above(),Blocks.AIR);var tag=f.altar.saveWithFullMetadata(h.getLevel().registryAccess());
   var copy=BlockEntity.loadStatic(f.altar.getBlockPos(),f.altar.getBlockState(),tag,h.getLevel().registryAccess());h.getLevel().removeBlockEntity(f.altar.getBlockPos());h.getLevel().setBlockEntity(copy);
   var next=new Fixture((TimeMagicHost)copy,(BlockEntityNatureAltar)copy,f.pattern,f.inputs,f.output,f.recipe);
   h.assertTrue(next.host.ae2ts$timeMagic().task&&next.host.ae2ts$timeMagic().capacity()==72,"Full NBT keeps task and tier");
   h.assertTrue(next.altar.getUpdateTag(h.getLevel().registryAccess()).getCompound("Ae2tsTimeMagic").getInt("Tier")==2,"Native final update tag contains embedded state");
   h.runAfterDelay(30,()->{h.assertTrue(timer(next)==progress&&returned(next)==0,"Offline reload retains exact timer");
    var savedAgain=next.altar.saveWithFullMetadata(h.getLevel().registryAccess());var copyAgain=BlockEntity.loadStatic(next.altar.getBlockPos(),next.altar.getBlockState(),savedAgain,h.getLevel().registryAccess());h.getLevel().removeBlockEntity(next.altar.getBlockPos());h.getLevel().setBlockEntity(copyAgain);
    var finalFixture=new Fixture((TimeMagicHost)copyAgain,(BlockEntityNatureAltar)copyAgain,f.pattern,f.inputs,f.output,f.recipe);h.assertTrue(timer(finalFixture)==progress,"Repeated offline save does not lose native timer");
    h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());h.succeedWhen(()->h.assertTrue(returned(finalFixture)==1&&!finalFixture.host.ae2ts$timeMagic().task,"Reload resumes existing recipe once"));});
  });});
 }
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void fullReturnPreservesRealOutput(GameTestHelper h){
  var f=setup(h,false,"infused_stone");h.runAtTickTime(100,()->{f.altar.container.storeAura(500000,false);var inv=f.host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),64));start(h,f);
   h.runAfterDelay(60,()->{h.assertTrue(f.host.ae2ts$timeMagic().completed&&f.altar.items.getStackInSlot(0).is(f.output.getItem()),"Actual product stays in altar while return full");h.runAfterDelay(20,()->{inv.setStack(0,null);h.runAfterDelay(1,()->{h.assertTrue(returned(f)==1&&f.altar.items.getStackInSlot(0).isEmpty()&&!f.host.ae2ts$timeMagic().task,"Freeing return moves only one real output");h.succeed();});});});
  });
 }
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void directMenuExtendedPaginationAndMining(GameTestHelper h){
  var f=setup(h,true,"infused_stone");h.runAtTickTime(100,()->{var p=GameTestPlayers.create(h);try{
   p.teleportTo(f.altar.getBlockPos().getX()+.5,f.altar.getBlockPos().getY()+1,f.altar.getBlockPos().getZ()+.5);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND));interact(p,f.altar.getBlockPos());
   h.assertTrue(p.containerMenu instanceof TimeMagicMenu,"Normal right click directly opens pattern UI");var menu=(TimeMagicMenu)p.containerMenu;h.assertTrue(menu.stillValid(p)&&menu.pages()==2,"Extended 72-slot menu valid");menu.selectPage(1);h.assertTrue(menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN).get(71).isActive(),"Second page selectable");p.closeContainer();
   h.getLevel().destroyBlock(f.altar.getBlockPos(),true,p);var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(f.altar.getBlockPos()).inflate(2));
   h.assertTrue(drops.stream().filter(e->e.getItem().is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())).mapToInt(e->e.getItem().getCount()).sum()==1,"Provider drops exactly once");h.assertTrue(drops.stream().anyMatch(e->e.getItem().is(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())),"Pattern drops preserved");h.succeed();
  }finally{p.connection.disconnect(Component.literal("done"));}});
 }
 public static final class Store implements MEStorage {
  public final KeyCounter items=new KeyCounter();public Component getDescription(){return Component.literal("Nature altar native test storage");}
  public void getAvailableStacks(KeyCounter out){out.addAll(items);}public long insert(AEKey k,long n,Actionable a,IActionSource source){if(a==Actionable.MODULATE)items.add(k,n);return n;}
  public long extract(AEKey k,long n,Actionable a,IActionSource source){long amount=Math.min(n,items.get(k));if(a==Actionable.MODULATE)items.remove(k,amount);return amount;}
 }
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void actualAeCpuCompletesOrder(GameTestHelper h){
  var f=setup(h,false,"infused_stone");h.setBlock(P.above(2),AEBlocks.CRAFTING_STORAGE_1K.block());h.runAtTickTime(100,()->{
   f.altar.container.storeAura(500000,false);var store=new Store();store.items.addAll(f.inputs[0]);var grid=f.host.getActionableNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(store));var service=grid.getCraftingService();var cpu=service.getCpus().stream().findFirst().orElseThrow();
   var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(f.output),1),64,false,false,f.inputs[0],new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
   h.assertTrue(service.submitJob(plan,null,cpu,false,new appeng.me.helpers.MachineSource(f.host)).successful(),"Real CPU accepts order");h.succeedWhen(()->{h.assertTrue(!cpu.isBusy()&&store.items.get(AEItemKey.of(f.output))==1,"Actual native output completes CPU job");h.assertTrue(store.items.get(AEItemKey.of(Items.STONE))==0,"One real input consumed");});
  });
 }
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void unownedNativeAltarRemainsManual(GameTestHelper h){
  var f=setup(h,false,"infused_stone");h.runAtTickTime(100,()->{f.altar.container.storeAura(500000,false);f.altar.items.setStackInSlot(0,new ItemStack(Items.STONE));h.runAfterDelay(45,()->{h.assertTrue(f.altar.items.getStackInSlot(0).is(f.output.getItem())&&returned(f)==0&&!f.host.ae2ts$timeMagic().task,"Unowned native recipe stays in original inventory");h.succeed();});});
 }
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void changedInputPausesAndRestoringContinues(GameTestHelper h){
  var f=setup(h,false,"infused_iron");h.runAtTickTime(100,()->{f.altar.container.storeAura(500000,false);start(h,f);h.runAfterDelay(10,()->{
   int progress=timer(f);var held=f.altar.items.getStackInSlot(0).copy();f.altar.items.setStackInSlot(0,new ItemStack(Items.DIRT));
   h.runAfterDelay(10,()->{h.assertTrue(timer(f)==progress&&returned(f)==0&&f.host.ae2ts$timeMagic().status.equals("materials"),"External material changes pause without consuming replacement");f.altar.items.setStackInSlot(0,held);h.succeedWhen(()->h.assertTrue(returned(f)==1&&!f.host.ae2ts$timeMagic().task,"Original input restores task without duplicates"));});
  });});
 }
 @GameTest(template="fusion_empty",timeoutTicks=600) public static void wrongOutputAndExtraInputCannotCreateProduct(GameTestHelper h){
  var f=setup(h,false,"infused_stone");h.runAtTickTime(100,()->{
   var wrong=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.STONE),1)),List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),1)));
   f.host.getLogic().getPatternInv().setItemDirect(0,wrong);f.host.getLogic().updatePatterns();h.assertFalse(f.host.getLogic().pushPattern(PatternDetailsHelper.decodePattern(wrong,h.getLevel()),f.inputs),"False output rejected");
   f.inputs[0].add(AEItemKey.of(Items.STONE),1);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Extra source amount cannot be silently consumed");
   h.assertTrue(f.inputs[0].get(AEItemKey.of(Items.STONE))==2&&f.altar.items.getStackInSlot(0).isEmpty(),"Both rejected plans preserve exact real input");h.succeed();
  });
 }
}
