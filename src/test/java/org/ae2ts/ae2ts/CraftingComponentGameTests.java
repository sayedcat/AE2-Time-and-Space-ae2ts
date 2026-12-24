package org.ae2ts.ae2ts;

import java.util.*;
import appeng.block.crafting.CraftingBlockItem;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.util.SettingsFrom;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CraftingComponentGameTests {
 @GameTest(template="empty",timeoutTicks=300)
 public static void timeComponentsEmbedAndSwapInEveryCpuFamily(GameTestHelper h){
  var l=h.getLevel();var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
  var pos=h.absolutePos(new BlockPos(12,3,2));int checked=0;
  try{
   for(var family:List.of("ae2","megacells","omni","complex","quantum")){
    String baseId=family.equals("ae2")?"ae2:crafting_unit":family.equals("megacells")?"megacells:mega_crafting_unit":"ae2omnicells:"+family+"_crafting_unit_block";
    var tiers=family.equals("ae2")?List.of("1k","4k","16k","64k","256k"):family.equals("megacells")?List.of("1m","4m","16m","64m","256m"):List.of("1k","4k","16k","64k","256k","1m","4m","16m","64m","256m");
    for(String tier:tiers){
     p.getInventory().clearContent();p.setShiftKeyDown(false);l.setBlock(pos,((BlockItem)stack(baseId).getItem()).getBlock().defaultBlockState(),3);
     var component=stack("ae2ts:time_storage_component_"+tier);component.setCount(2);p.setItemInHand(InteractionHand.MAIN_HAND,component);
     var before=l.getBlockState(pos);var expected=TimeCraftingEmbedding.target(l,before.getBlock(),component);
     h.assertTrue(expected!=null,"Tier has real family transform "+family+" "+tier);
     var crafted=craft(h,List.of(stack(baseId),component.copyWithCount(1),ItemStack.EMPTY));
     h.assertTrue(crafted.getItem()==expected.asItem(),"Embedded result matches actual crafting recipe family and capacity "+family+" "+tier);
     var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
     var result=before.useItemOn(component,l,p,InteractionHand.MAIN_HAND,hit);
     h.assertTrue(result.consumesAction()&&l.getBlockState(pos).getBlock()==expected&&component.getCount()==1,"Real right-click embeds one component "+family+" "+tier);
     var be=(AEBaseBlockEntity)l.getBlockEntity(pos);var saved=be.saveWithFullMetadata(l.registryAccess());be.loadWithComponents(saved,l.registryAccess());
     var blockItem=new ItemStack(expected);blockItem.applyComponents(be.exportSettings(SettingsFrom.DISMANTLE_ITEM,p));
     h.assertTrue(counts(CraftingComponentOrigins.receipt(blockItem,l.registryAccess())).equals(counts(List.of(stack(baseId),component.copyWithCount(1)))),"Embedding receipt survives BE reload "+family+" "+tier);
     before=l.getBlockState(pos);before.useItemOn(component,l,p,InteractionHand.MAIN_HAND,hit);
     h.assertTrue(component.getCount()==1,"Same component does not consume twice");
     String next=tiers.get((tiers.indexOf(tier)+1)%tiers.size());var replacement=stack("ae2ts:time_storage_component_"+next);p.setItemInHand(InteractionHand.MAIN_HAND,replacement);p.getInventory().items.set(1,ItemStack.EMPTY);
     var replacementBlock=TimeCraftingEmbedding.target(l,before.getBlock(),replacement);
     before.useItemOn(replacement,l,p,InteractionHand.MAIN_HAND,hit);
     h.assertTrue(replacement.isEmpty()&&l.getBlockState(pos).getBlock()==replacementBlock,"Time-to-time replacement "+family);
     h.assertTrue(counts(p.getInventory().items).equals(counts(List.of(component.copyWithCount(1)))),"Swap returns previous actual time component");
     p.getInventory().clearContent();p.setShiftKeyDown(true);
     l.getBlockState(pos).useWithoutItem(l,p,hit);
     h.assertTrue(l.getBlockState(pos).is(((BlockItem)stack(baseId).getItem()).getBlock())&&counts(p.getInventory().items).equals(counts(List.of(stack("ae2ts:time_storage_component_"+next)))),"Empty-hand removal restores family and actual component");
     checked++;
    }
   }
   for(var pair:List.of(List.of("ae2:crafting_unit","1m"),List.of("megacells:mega_crafting_unit","1k"),List.of("ae2:crafting_unit","long_max"))){
    var base=((BlockItem)stack(pair.getFirst()).getItem()).getBlock();l.setBlock(pos,base.defaultBlockState(),3);
    var held=stack("ae2ts:time_storage_component_"+pair.get(1));p.setShiftKeyDown(false);p.setItemInHand(InteractionHand.MAIN_HAND,held);
    l.getBlockState(pos).useItemOn(held,l,p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
    h.assertTrue(held.getCount()==1&&l.getBlockState(pos).is(base),"Unsupported capacity cannot consume or transform "+pair);
   }
   h.assertTrue(checked==40,"Five families forty tiers");
   System.out.println("TIME_CPU_EMBEDDING_PASSED routes="+checked);h.succeed();
  }finally{l.removeBlock(pos,false);l.getServer().getPlayerList().remove(p);}
 }
 static String id(ItemStack s){return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
 static Map<String,Integer> counts(Collection<ItemStack> stacks){var out=new TreeMap<String,Integer>();for(var s:stacks)if(!s.isEmpty())out.merge(id(s)+s.getComponentsPatch(),s.getCount(),Integer::sum);return out;}
 static ItemStack stack(String id){return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)));}
 @GameTest(template="empty",timeoutTicks=600)
 public static void allCraftingPartsConserveInputsThroughPlacementAndRemoval(GameTestHelper h)throws Exception{
  var level=h.getLevel();var p=GameTestPlayers.create(h);int checked=0;var owners=new TreeMap<String,Integer>();
  var pos=h.absolutePos(new BlockPos(2,3,2));
  try{
   for(var holder:level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)){
    var recipe=holder.value();if(!(recipe instanceof ShapedRecipe||recipe instanceof ShapelessRecipe)||!CraftingComponentOrigins.supported(recipe.getResultItem(level.registryAccess())))continue;
    int w=recipe instanceof ShapedRecipe s?s.getWidth():3,ht=recipe instanceof ShapedRecipe s?s.getHeight():3;
    var inputs=new ArrayList<ItemStack>(Collections.nCopies(w*ht,ItemStack.EMPTY));boolean changed=false;
    for(int i=0;i<recipe.getIngredients().size();i++){
     var ingredient=recipe.getIngredients().get(i);if(ingredient.isEmpty())continue;
     var item=Arrays.stream(ingredient.getItems()).filter(s->TimeComponentRecipes.replacement(id(s))!=null).findFirst().orElse(ingredient.getItems()[0]).copyWithCount(1);
     var replace=TimeComponentRecipes.replacement(id(item));if(replace!=null){item=stack(replace);changed=true;}inputs.set(i,item);
    }
    if(!changed)continue;
    System.out.println("CRAFTING_COMPONENT_CHECK "+holder.id());
    var input=CraftingInput.of(w,ht,inputs);h.assertTrue(recipe.matches(input,level),"Actual time recipe matches "+holder.id());
    var result=recipe.assemble(input,level.registryAccess());var expected=inputs.stream().filter(s->!s.isEmpty()).toList();
    h.assertTrue(counts(CraftingComponentOrigins.receipt(result,level.registryAccess())).equals(counts(expected)),"Receipt matches actual consumed inputs "+holder.id());
    var restored=ItemStack.parse(level.registryAccess(),result.save(level.registryAccess())).orElseThrow();result=restored;final var resultItem=result.getItem();
    // Place through the actual block item and verify persisted BE data plus real loot export.
    level.removeBlock(pos,false);p.getInventory().clearContent();p.setShiftKeyDown(false);p.setItemInHand(InteractionHand.MAIN_HAND,result.copy());
    level.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
    var hit=new BlockHitResult(Vec3.atCenterOf(pos.below()),Direction.UP,pos.below(),false);
    ((BlockItem)result.getItem()).place(new net.minecraft.world.item.context.BlockPlaceContext(p,InteractionHand.MAIN_HAND,result.copy(),hit));
    h.assertTrue(level.getBlockState(pos).getBlock()==((BlockItem)result.getItem()).getBlock(),"Actual placement "+holder.id());
    var be=(AEBaseBlockEntity)level.getBlockEntity(pos);var saved=be.saveWithFullMetadata(level.registryAccess());
    be.loadWithComponents(saved,level.registryAccess());
    var drops=Block.getDrops(level.getBlockState(pos),level,pos,be);var returned=drops.stream().filter(s->s.is(resultItem)).findFirst().orElseThrow(()->new AssertionError("Missing normal drop "+holder.id()+" "+drops));
    h.assertTrue(counts(CraftingComponentOrigins.receipt(returned,level.registryAccess())).equals(counts(expected)),"Placed BE save/reload and real drops retain receipt "+holder.id());
    p.getInventory().clearContent();p.setShiftKeyDown(true);p.setItemInHand(InteractionHand.MAIN_HAND,returned);returned.use(level,p,InteractionHand.MAIN_HAND);
    h.assertTrue(counts(p.getInventory().items).equals(counts(expected)),"Actual hand disassembly exact refund "+holder.id());
    // Wrench export also preserves the same receipt.
    p.getInventory().clearContent();be.disassembleWithWrench(p,level,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false),appeng.core.definitions.AEItems.NETHER_QUARTZ_WRENCH.stack());
    var wrenchDrop=p.getInventory().items.stream().filter(s->s.is(resultItem)).findFirst().orElseThrow(()->new AssertionError("Missing wrench drop "+holder.id()+" "+p.getInventory().items));
    h.assertTrue(counts(CraftingComponentOrigins.receipt(wrenchDrop,level.registryAccess())).equals(counts(expected)),"Actual wrench pickup retains receipt "+holder.id());
    // Put the exact state back, then use the block's real in-world downgrade path.
    p.getInventory().clearContent();p.setShiftKeyDown(false);p.setItemInHand(InteractionHand.MAIN_HAND,wrenchDrop.copy());
    ((BlockItem)wrenchDrop.getItem()).place(new net.minecraft.world.item.context.BlockPlaceContext(p,InteractionHand.MAIN_HAND,wrenchDrop.copy(),hit));
    p.getInventory().clearContent();p.setShiftKeyDown(true);
    var unit=(appeng.block.crafting.AbstractCraftingUnitBlock<?>)level.getBlockState(pos).getBlock();
    var status=unit.removeUpgrade(level,p,pos,appeng.core.definitions.AEBlocks.CRAFTING_UNIT.block().defaultBlockState());
    h.assertTrue(status==InteractionResult.SUCCESS,"In-world removal succeeds "+holder.id());
    var base=expected.stream().filter(CraftingComponentOrigins::supported).findFirst().orElseThrow();
    var refunded=expected.stream().filter(s->s!=base).toList();
    h.assertTrue(counts(p.getInventory().items).equals(counts(refunded)),"In-world removal returns exact added inputs "+holder.id());
    h.assertTrue(level.getBlockState(pos).getBlock()==((BlockItem)base.getItem()).getBlock(),"In-world removal restores actual base family "+holder.id());
    checked++;owners.merge(holder.id().getNamespace(),1,Integer::sum);
   }
   h.assertTrue(checked>=40&&owners.containsKey("ae2omnicells")&&owners.containsKey("megacells")&&owners.containsKey("extendedae_plus"),"All requested storage families checked "+owners);
   System.out.println("CRAFTING_COMPONENT_PARTS_PASSED recipes="+checked+" owners="+owners);h.succeed();
  }finally{level.removeBlock(pos,false);level.getServer().getPlayerList().remove(p);}
 }
 static ItemStack craft(GameTestHelper h,List<ItemStack> items){
  var input=CraftingInput.of(3,1,items);var holder=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow();
  return holder.value().assemble(input,h.getLevel().registryAccess());
 }
 static void handRefund(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,ItemStack result,List<ItemStack> expected){
  player.getInventory().clearContent();player.setShiftKeyDown(true);player.setItemInHand(InteractionHand.MAIN_HAND,result.copy());result.use(h.getLevel(),player,InteractionHand.MAIN_HAND);
  h.assertTrue(counts(player.getInventory().items).equals(counts(expected)),"Exact mixed/nested hand refund "+id(result));
 }
 @GameTest(template="empty",timeoutTicks=200)
 public static void placedStorageReplacementReturnsOldTimeAndClearsOriginForNewOrdinaryComponent(GameTestHelper h){
  var l=h.getLevel();var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var pos=h.absolutePos(new BlockPos(10,3,2));int checked=0;
  try{
   for(var family:List.of("ae2","megacells","omni","complex","quantum")){
    String baseId=family.equals("ae2")?"ae2:crafting_unit":family.equals("megacells")?"megacells:mega_crafting_unit":"ae2omnicells:"+family+"_crafting_unit_block";
    String tier=family.equals("megacells")?"1m":"1k",higher=family.equals("megacells")?"4m":"4k";
    String prefix=family.equals("ae2")?"ae2:cell_component_":family.equals("megacells")?"megacells:cell_component_":"ae2omnicells:"+(family.equals("omni")?"omni":family+"_omni")+"_cell_component_";
    var time=stack("ae2ts:time_storage_component_"+tier);var low=craft(h,List.of(stack(baseId),time,ItemStack.EMPTY));
    p.getInventory().clearContent();p.setShiftKeyDown(false);p.setItemInHand(InteractionHand.MAIN_HAND,low.copy());l.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
    var hit=new BlockHitResult(Vec3.atCenterOf(pos.below()),Direction.UP,pos.below(),false);
    ((BlockItem)low.getItem()).place(new net.minecraft.world.item.context.BlockPlaceContext(p,InteractionHand.MAIN_HAND,low.copy(),hit));
    p.getInventory().clearContent();var higherItem=stack(prefix+higher);var upgradeBlock=appeng.recipes.game.CraftingUnitTransformRecipe.getUpgradedBlock(l,higherItem);
    var unit=(appeng.block.crafting.AbstractCraftingUnitBlock<?>)l.getBlockState(pos).getBlock();
    h.assertTrue(unit.upgrade(higherItem,l.getBlockState(pos),l,pos,p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false)),"Actual world upgrade accepted "+family);
    h.assertTrue(l.getBlockState(pos).getBlock()==upgradeBlock&&higherItem.isEmpty(),"New ordinary component consumed and correct upgraded block "+family);
    h.assertTrue(counts(p.getInventory().items).equals(counts(List.of(time))),"World replacement refunds old time component "+family);
    var be=(AEBaseBlockEntity)l.getBlockEntity(pos);var upgraded=new ItemStack(upgradeBlock);upgraded.applyComponents(be.exportSettings(SettingsFrom.DISMANTLE_ITEM,p));
    h.assertTrue(CraftingComponentOrigins.receipt(upgraded,l.registryAccess()).isEmpty(),"Ordinary replacement clears old time receipt "+family);
    handRefund(h,p,upgraded,List.of(stack(baseId),stack(prefix+higher)));l.removeBlock(pos,false);checked++;
   }
   System.out.println("CRAFTING_COMPONENT_WORLD_REPLACEMENT_PASSED families="+checked);h.succeed();
  }finally{l.removeBlock(pos,false);l.getServer().getPlayerList().remove(p);}
 }
 @GameTest(template="empty",timeoutTicks=200)
 public static void mixedNestedAcceleratorsAndOriginalMegaParallelRemainConserved(GameTestHelper h){
  var p=GameTestPlayers.create(h);var l=h.getLevel();
  try{
   var base=stack("ae2:crafting_accelerator");var time=stack("ae2ts:time_storage_component_256k");var ordinary=stack("ae2:cell_component_256k");
   var low=craft(h,List.of(base,time,ItemStack.EMPTY));h.assertTrue(low.is(stack("extendedae_plus:256x_crafting_accelerator").getItem()),"Real EAEP 256x time recipe");
   for(boolean nested:List.of(false,true)){
    var inputBase=nested?low:stack("extendedae_plus:256x_crafting_accelerator");
    var input=CraftingInput.of(3,1,List.of(time,inputBase,ordinary));var r=l.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,l).orElseThrow();
    var output=r.value().assemble(input,l.registryAccess());h.assertTrue(output.is(stack("extendedae_plus:1024x_crafting_accelerator").getItem()),"Real EAEP1024 mixed component recipe");
    handRefund(h,p,output.copyWithCount(3),List.of(time.copyWithCount(3),inputBase.copyWithCount(3),ordinary.copyWithCount(3)));
    if(nested)handRefund(h,p,low,List.of(base,time));
    // Downgrade the placed mixed 1024x part to its exact lower part and preserve that part's receipt.
    var pos=h.absolutePos(new BlockPos(6,3,2));l.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
    p.getInventory().clearContent();p.setShiftKeyDown(false);p.setItemInHand(InteractionHand.MAIN_HAND,output.copy());
    var hit=new BlockHitResult(Vec3.atCenterOf(pos.below()),Direction.UP,pos.below(),false);
    ((BlockItem)output.getItem()).place(new net.minecraft.world.item.context.BlockPlaceContext(p,InteractionHand.MAIN_HAND,output.copy(),hit));
    p.getInventory().clearContent();var unit=(appeng.block.crafting.AbstractCraftingUnitBlock<?>)l.getBlockState(pos).getBlock();
    h.assertTrue(unit.removeUpgrade(l,p,pos,appeng.core.definitions.AEBlocks.CRAFTING_UNIT.block().defaultBlockState())==InteractionResult.SUCCESS,"Mixed1024 in-world downgrade");
    h.assertTrue(counts(p.getInventory().items).equals(counts(List.of(time,ordinary))),"Mixed1024 exact side component refund");
    var be=(AEBaseBlockEntity)l.getBlockEntity(pos);var restoredBase=new ItemStack(l.getBlockState(pos).getBlock());restoredBase.applyComponents(be.exportSettings(SettingsFrom.DISMANTLE_ITEM,p));
    h.assertTrue(ItemStack.isSameItemSameComponents(restoredBase,inputBase),"Lower256 original provenance restored after downgrade");
    l.removeBlock(pos,false);
   }
   var mega=stack("megacells:mega_crafting_accelerator");h.assertTrue(mega.getItem() instanceof CraftingBlockItem,"MEGA parallel uses original crafting item");
   handRefund(h,p,mega,List.of(stack("megacells:mega_crafting_unit"),stack("ae2:engineering_processor")));
   // Existing ordinary components use original disassembly, without any new receipt.
   var ordinaryStorage=craft(h,List.of(stack("ae2:crafting_unit"),stack("ae2:cell_component_1k"),ItemStack.EMPTY));
   h.assertTrue(CraftingComponentOrigins.receipt(ordinaryStorage,l.registryAccess()).isEmpty(),"Ordinary crafting storage stays unmarked");handRefund(h,p,ordinaryStorage,List.of(stack("ae2:crafting_unit"),stack("ae2:cell_component_1k")));
   System.out.println("CRAFTING_COMPONENT_MIXED_NESTED_STACKED_MEGA_PASSED");h.succeed();
  }finally{l.getServer().getPlayerList().remove(p);}
 }
}
