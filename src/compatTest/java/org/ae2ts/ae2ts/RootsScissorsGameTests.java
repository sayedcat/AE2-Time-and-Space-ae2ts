package org.ae2ts.ae2ts;
import Item.ModItem;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import mysticmods.roots.api.recipe.IRootsRecipe;
import mysticmods.roots.block.*;
import mysticmods.roots.blockentity.*;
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
public final class RootsScissorsGameTests {
 public static final BlockPos P=new BlockPos(12,6,12);
 public static Block block(String s){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(s));}
 public record Fixture(TimeMagicHost host,IPatternDetails pattern,KeyCounter[] inputs,ItemStack output,boolean grove){}
 public static void interact(net.minecraft.server.level.ServerPlayer player,BlockPos pos){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,net.minecraft.world.InteractionHand.MAIN_HAND,pos,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.UP,pos,false)));}
 public static void stone(GameTestHelper h,boolean active){
  var b=block("roots:wild_grove_stone");var parts=mysticmods.roots.api.StateProperties.Part.values();
  for(int i=0;i<3;i++)h.getLevel().setBlock(h.absolutePos(P.offset(-3,i,0)),b.defaultBlockState().setValue(GroveStoneBlock.PART,parts[2-i]).setValue(GroveStoneBlock.ACTIVE,active),2);
 }
 public static Fixture setup(GameTestHelper h,boolean grove,boolean extended){return setup(h,grove,extended,grove?"grove_crafter":"pyre");}
 public static Fixture setup(GameTestHelper h,boolean grove,boolean extended,String blockName){
  var holder=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse(grove?"roots:grove/runic_shears":"roots:pyre/bafflecap")).orElseThrow();var recipe=(IRootsRecipe<?>)holder.value();var pool=new KeyCounter();
  for(var ing:recipe.getIngredients())pool.add(AEItemKey.of(ing.getItems()[0]),1);
  if(grove){int i=0;for(var ing:recipe.getIngredients()){h.setBlock(P.offset(-2+i,0,2),block("roots:grove_pedestal"));i++;}stone(h,true);}
  h.setBlock(P,block("roots:"+blockName));var host=(TimeMagicHost)h.getBlockEntity(P);
  var p=GameTestPlayers.create(h);try{p.setShiftKeyDown(true);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());interact(p,host.getBlockEntity().getBlockPos());h.assertTrue(host.ae2ts$timeMagic().infiltrated,"Real scissors infiltrates native Roots block");p.setShiftKeyDown(false);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,(extended?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).toStack());interact(p,host.getBlockEntity().getBlockPos());h.assertTrue(host.ae2ts$timeMagic().installed(),"Real provider installed");}finally{p.connection.disconnect(Component.literal("done"));}
  var out=recipe.getResultItem(h.getLevel().registryAccess()).copy();var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(pool.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(out),out.getCount())));
  host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeMagic().capacity()-1,encoded);host.getLogic().updatePatterns();h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());return new Fixture(host,PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{pool},out,grove);
 }
 public static long returned(Fixture f){var inv=f.host.getLogic().getReturnInv();long total=0;for(int i=0;i<inv.size();i++)if(AEItemKey.of(f.output).equals(inv.getKey(i)))total+=inv.getAmount(i);return total;}
 public static void start(GameTestHelper h,Fixture f){h.assertTrue(f.host.getActionableNode()!=null&&f.host.getActionableNode().isActive(),"Actual grid active");h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native Roots batch accepted: "+f.host.ae2ts$timeMagic().status);h.assertTrue(f.inputs[0].isEmpty(),"Accepted exact ingredients consumed once");}
 private static void once(GameTestHelper h,boolean grove){var f=setup(h,grove,false);h.runAtTickTime(100,()->{start(h,f);h.assertTrue(returned(f)==0,"No product invented at dispatch");h.runAfterDelay(1,()->h.assertTrue(returned(f)==0,"Original reaction is not forced to 1t"));if(grove){h.runAfterDelay(159,()->h.assertTrue(returned(f)==0,"Native grove animation not shortened"));h.runAfterDelay(160,()->h.assertTrue(returned(f)==1,"Native grove finishes at 160t"));}h.succeedWhen(()->h.assertTrue(returned(f)==f.output.getCount()&&!f.host.ae2ts$timeMagic().task,"Real native product returned exactly once: "+f.host.ae2ts$timeMagic().status));});}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void groveNativeRecipeDuration(GameTestHelper h){once(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void pyreNativeRecipeDuration(GameTestHelper h){once(h,false);}
 private static void reload(GameTestHelper h,boolean grove){var f=setup(h,grove,true);h.runAtTickTime(100,()->{start(h,f);h.runAfterDelay(5,()->{
  h.setBlock(P.above(),Blocks.AIR);var be=f.host.getBlockEntity();var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());var copy=BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),tag,h.getLevel().registryAccess());h.getLevel().removeBlockEntity(be.getBlockPos());h.getLevel().setBlockEntity(copy);var next=new Fixture((TimeMagicHost)copy,f.pattern,f.inputs,f.output,grove);
  h.assertTrue(next.host.ae2ts$timeMagic().task&&next.host.ae2ts$timeMagic().capacity()==72,"Task tier and actual native stored items survive NBT");h.runAfterDelay(30,()->{h.assertTrue(returned(next)==0,"Offline reload paused");h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());h.succeedWhen(()->h.assertTrue(returned(next)==f.output.getCount()&&!next.host.ae2ts$timeMagic().task,"Reload resumes real native output once"));});
 });});}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void groveNbtOfflineResume(GameTestHelper h){reload(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void pyreNbtOfflineResume(GameTestHelper h){reload(h,false);}
 private static void full(GameTestHelper h,boolean grove){var f=setup(h,grove,false);h.runAtTickTime(100,()->{var inv=f.host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),64));start(h,f);h.runAfterDelay(500,()->{h.assertTrue(f.host.ae2ts$timeMagic().completed&&f.host.ae2ts$timeMagic().task,"Full return retains real output");h.assertTrue(f.host.ae2ts$timeMagic().pending.stream().filter(s->s.is(f.output.getItem())).mapToInt(ItemStack::getCount).sum()==f.output.getCount(),"Pending contains real product once");inv.setStack(0,null);h.runAfterDelay(2,()->{h.assertTrue(returned(f)==f.output.getCount()&&!f.host.ae2ts$timeMagic().task,"Free return resumes exact output");h.succeed();});});});}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void groveFullReturn(GameTestHelper h){full(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void pyreFullReturn(GameTestHelper h){full(h,false);}
 private static void menu(GameTestHelper h,boolean grove){var f=setup(h,grove,true);h.runAtTickTime(100,()->{var p=GameTestPlayers.create(h);try{var pos=f.host.getBlockEntity().getBlockPos();p.teleportTo(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND));interact(p,pos);h.assertTrue(p.containerMenu instanceof TimeMagicMenu,"Right click opens shared pattern manager");var m=(TimeMagicMenu)p.containerMenu;h.assertTrue(m.stillValid(p)&&m.pages()==2,"Extended menu valid");m.selectPage(1);h.assertTrue(m.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN).getLast().isActive(),"Last extended pattern slot accessible");p.closeContainer();h.getLevel().destroyBlock(pos,true,p);var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2));h.assertTrue(drops.stream().filter(e->e.getItem().is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())).mapToInt(e->e.getItem().getCount()).sum()==1,"Provider returned once on mining");h.assertTrue(drops.stream().anyMatch(e->e.getItem().is(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())),"Actual pattern returned on mining");h.succeed();}finally{p.connection.disconnect(Component.literal("done"));}});}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void groveMenuAndMining(GameTestHelper h){menu(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void pyreMenuAndMining(GameTestHelper h){menu(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void groveStoneAndForeignPedestalReject(GameTestHelper h){var f=setup(h,true,false);h.runAtTickTime(100,()->{stone(h,false);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Inactive grove stone rejects");h.assertFalse(f.inputs[0].isEmpty(),"Rejected condition does not spend source");stone(h,true);((PedestalBlockEntity)h.getBlockEntity(P.offset(-2,0,2))).getInventory().setStackInSlot(0,new ItemStack(Items.DIRT));h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Foreign pedestal item never overwritten");h.succeed();});}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void pyreWaterAndNonCraftingRitualReject(GameTestHelper h){var f=setup(h,false,false);h.runAtTickTime(100,()->{var state=h.getBlockState(P);h.setBlock(P,state.setValue(PyreBlock.WATERLOGGED,true));h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Waterlogged pyre rejects without spending material");h.assertFalse(f.inputs[0].isEmpty(),"Actual source retained");h.succeed();});}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void pyreVariants(GameTestHelper h){var f=setup(h,false,false,"reinforced_soul_pyre");h.runAtTickTime(100,()->{start(h,f);h.succeedWhen(()->h.assertTrue(returned(f)==f.output.getCount(),"Actual reinforced soul pyre completes native crafting"));});}
 private static void cpu(GameTestHelper h,boolean grove){var f=setup(h,grove,false);h.setBlock(P.above(2),AEBlocks.CRAFTING_STORAGE_1K.block());h.runAtTickTime(100,()->{
  var store=new NatureAltarGameTests.Store();store.items.addAll(f.inputs[0]);var grid=f.host.getActionableNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(store));var service=grid.getCraftingService();var cpu=service.getCpus().stream().findFirst().orElseThrow();
  var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(f.output),f.output.getCount()),64,false,false,f.inputs[0],new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
  h.assertTrue(service.submitJob(plan,null,cpu,false,new appeng.me.helpers.MachineSource(f.host)).successful(),"Real AE CPU accepts Roots job");h.succeedWhen(()->{h.assertTrue(!cpu.isBusy()&&store.items.get(AEItemKey.of(f.output))==f.output.getCount(),"Native Roots output completes real CPU");for(var e:f.inputs[0])h.assertTrue(store.items.get(e.getKey())==0,"Real ingredients consumed once");});
 });}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void groveActualCpu(GameTestHelper h){cpu(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void pyreActualCpu(GameTestHelper h){cpu(h,false);}
 private static void miningInFlight(GameTestHelper h,boolean grove){var f=setup(h,grove,false);h.runAtTickTime(100,()->{start(h,f);h.runAfterDelay(2,()->{
  var pos=f.host.getBlockEntity().getBlockPos();h.getLevel().destroyBlock(pos,true);var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(3));
  long nativeProduct=drops.stream().filter(e->e.getItem().is(f.output.getItem())).mapToInt(e->e.getItem().getCount()).sum();h.assertTrue(nativeProduct==f.output.getCount(),"Consumed materials' actual native product drops once in-flight: "+nativeProduct);h.assertTrue(drops.stream().filter(e->e.getItem().is(ConjugatePatternProviderRegistration.ITEM.get())).mapToInt(e->e.getItem().getCount()).sum()==1,"One embedded provider returned");h.succeed();
 });});}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void groveMiningDuringAnimation(GameTestHelper h){miningInFlight(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void pyreMiningDuringAnimation(GameTestHelper h){miningInFlight(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=1200) public static void groveStoneRemovedDuringCraftPauses(GameTestHelper h){var f=setup(h,true,false);h.runAtTickTime(100,()->{start(h,f);h.runAfterDelay(15,()->{
  int ticks=f.host.getBlockEntity().saveWithoutMetadata(h.getLevel().registryAccess()).getInt("crafting_ticks");stone(h,false);h.runAfterDelay(20,()->{h.assertTrue(f.host.getBlockEntity().saveWithoutMetadata(h.getLevel().registryAccess()).getInt("crafting_ticks")==ticks&&returned(f)==0,"Native condition removal pauses exact animation");stone(h,true);h.succeedWhen(()->h.assertTrue(returned(f)==f.output.getCount(),"Restoring native condition resumes once"));});
 });});}
 private static void manual(GameTestHelper h,boolean grove){var f=setup(h,grove,false);h.setBlock(P.east(),Blocks.BARREL);h.runAtTickTime(100,()->{start(h,f);f.host.ae2ts$timeMagic().task=false;h.runAfterDelay(500,()->{h.assertTrue(returned(f)==0,"Unowned reaction never captured by provider");var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)h.getBlockEntity(P.east());int count=0;for(int i=0;i<barrel.getContainerSize();i++)if(barrel.getItem(i).is(f.output.getItem()))count+=barrel.getItem(i).getCount();h.assertTrue(count==f.output.getCount(),"Unowned recipe uses normal native adjacent output: "+count);h.succeed();});});}
 @GameTest(template="fusion_empty",timeoutTicks=1500) public static void groveUnownedOutputUnchanged(GameTestHelper h){manual(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=1500) public static void pyreUnownedOutputUnchanged(GameTestHelper h){manual(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void wrongOutputMissingInputRejected(GameTestHelper h){var f=setup(h,false,false);h.runAtTickTime(100,()->{
  var saved=new KeyCounter();saved.addAll(f.inputs[0]);var first=f.inputs[0].iterator().next();f.inputs[0].remove(first.getKey(),1);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Missing material rejects");f.inputs[0].clear();f.inputs[0].addAll(saved);
  var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(saved.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),1)));f.host.getLogic().getPatternInv().setItemDirect(0,encoded);f.host.getLogic().updatePatterns();h.assertFalse(f.host.getLogic().pushPattern(PatternDetailsHelper.decodePattern(encoded,h.getLevel()),f.inputs),"False pattern output not invented");for(var e:saved)h.assertTrue(f.inputs[0].get(e.getKey())==e.getLongValue(),"Rejection retains exact source");h.succeed();
 });}
 private static void container(GameTestHelper h,boolean grove){var f=setup(h,grove,false);
  var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.MILK_BUCKET),1)),List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),1)));f.host.getLogic().getPatternInv().setItemDirect(0,encoded);f.host.getLogic().updatePatterns();var inputs=new KeyCounter();inputs.add(AEItemKey.of(Items.MILK_BUCKET),1);var fixture=new Fixture(f.host,PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{inputs},new ItemStack(Items.DIAMOND),grove);
  h.runAtTickTime(100,()->{start(h,fixture);h.succeedWhen(()->{h.assertTrue(!f.host.ae2ts$timeMagic().task&&returned(fixture)==1,"Native fixture completes primary output");var inv=f.host.getLogic().getReturnInv();long buckets=0,emeralds=0;for(int i=0;i<inv.size();i++){if(AEItemKey.of(Items.BUCKET).equals(inv.getKey(i)))buckets+=inv.getAmount(i);if(AEItemKey.of(Items.EMERALD).equals(inv.getKey(i)))emeralds+=inv.getAmount(i);}h.assertTrue(buckets==1&&emeralds==2,"Actual native container and guaranteed chance output both returned once: "+buckets+" / "+emeralds);});});
 }
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void groveRealContainerAndChanceOutput(GameTestHelper h){container(h,true);}
 @GameTest(template="fusion_empty",timeoutTicks=2000) public static void pyreRealContainerAndChanceOutput(GameTestHelper h){container(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=700) public static void nonItemRitualNotAccepted(GameTestHelper h){var f=setup(h,false,false);
  var recipe=h.getLevel().getRecipeManager().getAllRecipesFor(mysticmods.roots.init.ModRecipes.PYRE.get()).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).filter(r->r.getRitual()!=null&&r.getRitual()!=mysticmods.roots.init.ModRituals.CRAFTING.get()).findFirst().orElseThrow();
  var pool=new KeyCounter();for(var ing:recipe.getIngredients())pool.add(AEItemKey.of(ing.getItems()[0]),1);
  var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(pool.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),1)));f.host.getLogic().getPatternInv().setItemDirect(0,encoded);f.host.getLogic().updatePatterns();
  h.runAtTickTime(100,()->{h.assertFalse(f.host.getLogic().pushPattern(PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{pool}),"Non-crafting ritual cannot fake pattern output");h.assertFalse(pool.isEmpty(),"Non-crafting ritual refusal retains materials");h.assertTrue(((PyreBlockEntity)f.host).getCurrentRitual()==null,"No non-crafting ritual started");h.succeed();});
 }
}
