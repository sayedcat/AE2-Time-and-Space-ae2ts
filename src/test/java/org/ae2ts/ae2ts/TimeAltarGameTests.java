package org.ae2ts.ae2ts;
import Item.ModItem;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.*;
import appeng.core.definitions.AEBlocks;
import com.blakebr0.cucumber.tileentity.BaseInventoryTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.*;
import com.blakebr0.mysticalagriculture.api.crafting.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.mystical.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeAltarGameTests {
 public static final BlockPos P=new BlockPos(8,6,8);
 public static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mysticalagriculture:"+id));}
 public record Fixture(BaseInventoryTileEntity core,TimeAltarHost host,IPatternDetails pattern,KeyCounter[] inputs,ItemStack output,boolean awakening){}
 public static List<BlockPos> positions(Fixture f){return f.awakening?((AwakeningAltarTileEntity)f.core).getPedestalPositions():((InfusionAltarTileEntity)f.core).getPedestalPositions();}
 public static void interact(net.minecraft.server.level.ServerPlayer player,BlockPos pos){
  net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,net.minecraft.world.InteractionHand.MAIN_HAND,pos,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.UP,pos,false)));
 }
 public static Fixture setup(GameTestHelper h,boolean awakening,boolean extended){
  h.setBlock(P,block(awakening?"awakening_altar":"infusion_altar"));var core=(BaseInventoryTileEntity)h.getBlockEntity(P);var host=(TimeAltarHost)core;
  var positions=awakening?((AwakeningAltarTileEntity)core).getPedestalPositions():((InfusionAltarTileEntity)core).getPedestalPositions();
  for(int i=0;i<positions.size();i++)h.getLevel().setBlockAndUpdate(positions.get(i),block(awakening?(i%2==0?"essence_vessel":"awakening_pedestal"):"infusion_pedestal").defaultBlockState());
  var player=GameTestPlayers.create(h);try{
   player.setShiftKeyDown(true);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());interact(player,core.getBlockPos());
   h.assertTrue(host.ae2ts$timeAltar().infiltrated&&!host.ae2ts$timeAltar().installed(),"Scissors transforms native altar first stage");
   player.setShiftKeyDown(false);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,(extended?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).toStack());interact(player,core.getBlockPos());
  }finally{player.connection.disconnect(Component.literal("done"));}
  var holder=awakening?h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("mysticalagriculture:awakened_supremium_block_awakening")).orElseThrow():h.getLevel().getRecipeManager().getAllRecipesFor(com.blakebr0.mysticalagriculture.init.ModRecipeTypes.INFUSION.get()).stream().filter(r->r.value().getResultItem(h.getLevel().registryAccess()).is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:iron_seeds")))).findFirst().orElseThrow();
  var pool=new KeyCounter();
  if(holder.value() instanceof IInfusionRecipe r){pool.add(AEItemKey.of(r.getAltarIngredient().getItems()[0]),1);for(var i:r.getIngredients())if(!i.isEmpty())pool.add(AEItemKey.of(i.getItems()[0]),1);}
  if(holder.value() instanceof IAwakeningRecipe r){pool.add(AEItemKey.of(r.getAltarIngredient().getItems()[0]),1);for(int i=1;i<8;i+=2)pool.add(AEItemKey.of(r.getIngredients().get(i).getItems()[0]),1);for(var e:r.getEssences())pool.add(AEItemKey.of(e),e.getCount());}
  var out=holder.value().getResultItem(h.getLevel().registryAccess());var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(pool.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(out),out.getCount())));
  host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeAltar().capacity()-1,encoded);host.getLogic().updatePatterns();h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
  return new Fixture(core,host,PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{pool},out,awakening);
 }
 public static long returned(Fixture f){var inv=f.host.getLogic().getReturnInv();long n=0;for(int i=0;i<inv.size();i++)if(AEItemKey.of(f.output).equals(inv.getKey(i)))n+=inv.getAmount(i);return n;}
 private static void once(GameTestHelper h,boolean awakening){var f=setup(h,awakening,awakening);h.runAtTickTime(100,()->{
  h.assertTrue(f.host.getActionableNode().isActive(),"Real altar node powered and channel online");
  h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Exact native recipe dispatches: "+f.host.ae2ts$timeAltar().status);
  h.assertTrue(returned(f)==0&&f.core.getInventory().getStackInSlot(1).isEmpty(),"Dispatch does not invent immediate result");
  if(awakening)for(var pos:positions(f))if(h.getLevel().getBlockEntity(pos) instanceof EssenceVesselTileEntity v)h.assertTrue(v.getInventory().getStackInSlot(0).getCount()==10,"Actual vessel receives required ten essence");
  h.runAfterDelay(1,()->h.assertTrue(returned(f)==0&&f.host.ae2ts$timeAltar().task,"Automatic altar no longer completes in one tick"));
  h.runAfterDelay(99,()->h.assertTrue(returned(f)==0,"Automatic altar retains all 100 native reaction ticks"));
  h.runAfterDelay(100,()->{
   h.assertTrue(returned(f)==f.output.getCount()&&!f.host.ae2ts$timeAltar().task,"Native reaction and return complete after 100 world ticks");
   h.assertTrue(f.inputs[0].isEmpty(),"Exactly one real batch consumed");
   for(var pos:positions(f))h.assertTrue(((BaseInventoryTileEntity)h.getLevel().getBlockEntity(pos)).getInventory().getStackInSlot(0).isEmpty(),"Native pedestal and essence inputs consumed exactly");
   h.runAfterDelay(10,()->{h.assertTrue(returned(f)==f.output.getCount(),"No duplicate result after subsequent ticks");h.succeed();});
  });
 });}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void infusionNativeHundredTicks(GameTestHelper h){once(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void awakeningNativeHundredTicksExactEssence(GameTestHelper h){once(h,true);}
 private static void rejection(GameTestHelper h,boolean awakening){var f=setup(h,awakening,false);h.runAtTickTime(100,()->{
  var pos=positions(f).getFirst();var state=h.getLevel().getBlockState(pos);h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
  h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Missing native peripheral rejects before taking anything");h.assertFalse(f.inputs[0].isEmpty(),"Rejected dispatch keeps all actual inputs");
  h.getLevel().setBlockAndUpdate(pos,state);var tile=(BaseInventoryTileEntity)h.getLevel().getBlockEntity(pos);tile.getInventory().setStackInSlot(0,new ItemStack(Items.DIRT));
  h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Occupied peripheral rejects atomically");h.assertTrue(tile.getInventory().getStackInSlot(0).is(Items.DIRT),"Foreign items preserved");tile.getInventory().setStackInSlot(0,ItemStack.EMPTY);
  var first=f.inputs[0].iterator().next();f.inputs[0].remove(first.getKey(),1);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Incomplete recipe cannot manufacture result");h.succeed();
 });}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void infusionInvalidInputsAndStructure(GameTestHelper h){rejection(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void awakeningInvalidInputsAndStructure(GameTestHelper h){rejection(h,true);}
 private static void blocked(GameTestHelper h,boolean awakening){var f=setup(h,awakening,true);h.runAtTickTime(100,()->{
  var inv=f.host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),64));
  h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native task starts with blocked return");h.runAfterDelay(100,()->{
   h.assertTrue(f.host.ae2ts$timeAltar().task&&f.host.ae2ts$timeAltar().completed&&f.core.getInventory().getStackInSlot(1).getCount()==1,"Native-duration output remains native while return full");
   h.runAfterDelay(10,()->{h.assertTrue(f.core.getInventory().getStackInSlot(1).getCount()==1,"Blocked task never repeats reaction");inv.setStack(0,null);h.runAfterDelay(1,()->{h.assertTrue(returned(f)==1&&!f.host.ae2ts$timeAltar().task,"Freed return resumes once");h.succeed();});});
  });
 });}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void infusionFullReturnConservesResult(GameTestHelper h){blocked(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void awakeningFullReturnConservesResult(GameTestHelper h){blocked(h,true);}
 private static void reload(GameTestHelper h,boolean awakening){var f=setup(h,awakening,true);h.runAtTickTime(100,()->{
  h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native saved task starts");h.setBlock(P.above(),Blocks.AIR);
  var tag=f.core.saveWithFullMetadata(h.getLevel().registryAccess());var copy=(BaseInventoryTileEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(f.core.getBlockPos(),f.core.getBlockState(),tag,h.getLevel().registryAccess());
  h.getLevel().removeBlockEntity(f.core.getBlockPos());h.getLevel().setBlockEntity(copy);var host=(TimeAltarHost)copy;var next=new Fixture(copy,host,f.pattern,f.inputs,f.output,f.awakening);
  h.assertTrue(host.ae2ts$timeAltar().task&&host.ae2ts$timeAltar().capacity()==72,"Full native NBT retains task, actual inputs, provider and patterns");
  h.runAfterDelay(30,()->{h.assertTrue(returned(next)==0&&!copy.getInventory().getStackInSlot(0).isEmpty(),"Offline task remains physically unconsumed");h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
   h.succeedWhen(()->{h.assertTrue(returned(next)==1&&!host.ae2ts$timeAltar().task,"Restored online task finishes real recipe once");});
  });
 });}
 @GameTest(template="fusion_empty",timeoutTicks=400) public static void infusionNbtOfflineAndResume(GameTestHelper h){reload(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=400) public static void awakeningNbtOfflineAndResume(GameTestHelper h){reload(h,true);}
 private static void menu(GameTestHelper h,boolean awakening){var f=setup(h,awakening,true);h.runAtTickTime(100,()->{var p=GameTestPlayers.create(h);try{
  p.teleportTo(f.core.getBlockPos().getX()+.5,f.core.getBlockPos().getY()+1,f.core.getBlockPos().getZ()+.5);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND));interact(p,f.core.getBlockPos());
  h.assertTrue(p.containerMenu instanceof TimeAltarMenu,"Right click with held item opens real pattern menu directly");var m=(TimeAltarMenu)p.containerMenu;
  h.assertTrue(m.pages()==2&&m.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN).size()==72,"Extended native provider exposes 72 pattern slots");
  var slots=m.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);var last=slots.get(71).getItem().copy();m.clicked(slots.get(71).index,0,net.minecraft.world.inventory.ClickType.PICKUP,p);h.assertTrue(ItemStack.matches(last,slots.get(71).getItem()),"Hidden page cannot be taken");
  m.selectPage(1);h.assertTrue(slots.get(71).isActive()&&!slots.getFirst().isActive(),"Page two activates only correct slots");p.closeContainer();
  h.getLevel().destroyBlock(f.core.getBlockPos(),true,p);var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(f.core.getBlockPos()).inflate(2));
  h.assertTrue(drops.stream().filter(i->i.getItem().is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())).mapToInt(i->i.getItem().getCount()).sum()==1,"Mining returns actual provider once");
  h.assertTrue(drops.stream().anyMatch(i->i.getItem().is(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())),"Mining preserves actual encoded pattern");h.succeed();
 }finally{p.connection.disconnect(Component.literal("done"));}});}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void infusionDirectMenuPaginationAndMining(GameTestHelper h){menu(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=350) public static void awakeningDirectMenuPaginationAndMining(GameTestHelper h){menu(h,true);}
 public static final class Store implements MEStorage {
  public final KeyCounter items=new KeyCounter();public Component getDescription(){return Component.literal("Altar test storage");}
  public void getAvailableStacks(KeyCounter out){out.addAll(items);}
  public long insert(AEKey k,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)items.add(k,n);return n;}
  public long extract(AEKey k,long n,Actionable mode,IActionSource src){long a=Math.min(n,items.get(k));if(mode==Actionable.MODULATE)items.remove(k,a);return a;}
 }
 private static void cpu(GameTestHelper h,boolean awakening){var f=setup(h,awakening,false);h.setBlock(P.above(2),AEBlocks.CRAFTING_STORAGE_1K.block());h.runAtTickTime(100,()->{
  var store=new Store();store.items.addAll(f.inputs[0]);f.host.getActionableNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(store));var service=f.host.getActionableNode().getGrid().getCraftingService();var cpu=service.getCpus().stream().findFirst().orElseThrow();
  var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(f.output),1),64,false,false,f.inputs[0],new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
  h.assertTrue(service.submitJob(plan,null,cpu,false,new appeng.me.helpers.MachineSource(f.host)).successful(),"Real AE CPU accepts actual altar recipe");
  h.succeedWhen(()->{h.assertTrue(!cpu.isBusy()&&store.items.get(AEItemKey.of(f.output))==1,"Actual native product reaches network and completes CPU order");for(var e:f.inputs[0])h.assertTrue(store.items.get(e.getKey())==0,"All real ingredients consumed only once");});
 });}
 @GameTest(template="fusion_empty",timeoutTicks=500) public static void infusionRealAeCpuOrder(GameTestHelper h){cpu(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=500) public static void awakeningRealAeCpuOrder(GameTestHelper h){cpu(h,true);}
 private static void manual(GameTestHelper h,boolean awakening){var f=setup(h,awakening,false);h.runAtTickTime(100,()->{
  h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Fixture distributes genuine native materials");
  f.host.ae2ts$timeAltar().task=false;f.host.ae2ts$timeAltar().drops();
  if(awakening)((AwakeningAltarTileEntity)f.core).activate();else ((InfusionAltarTileEntity)f.core).activate();
  h.runAfterDelay(1,()->{h.assertTrue(f.core.getInventory().getStackInSlot(1).isEmpty(),"Ordinary altar still takes more than one tick");});
  h.runAfterDelay(99,()->{h.assertTrue(f.core.getInventory().getStackInSlot(1).isEmpty(),"Native duration remains 100 ticks");});
  h.runAfterDelay(100,()->{h.assertTrue(f.core.getInventory().getStackInSlot(1).getCount()==1,"Ordinary native altar completes after 100 ticks");h.succeed();});
 });}
 @GameTest(template="fusion_empty",timeoutTicks=250) public static void infusionOrdinaryNativeDurationUnchanged(GameTestHelper h){manual(h,false);}
 @GameTest(template="fusion_empty",timeoutTicks=250) public static void awakeningOrdinaryNativeDurationUnchanged(GameTestHelper h){manual(h,true);}
}
