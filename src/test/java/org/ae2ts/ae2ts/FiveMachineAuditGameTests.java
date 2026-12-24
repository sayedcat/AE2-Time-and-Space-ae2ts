package org.ae2ts.ae2ts;
import java.util.*;
import appeng.api.stacks.*;
import appeng.api.crafting.PatternDetailsHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.machine.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class FiveMachineAuditGameTests {
 static final AEItemKey A=AEItemKey.of(Items.PRISMARINE_SHARD),B=AEItemKey.of(Items.PRISMARINE_CRYSTALS),OUT=AEItemKey.of(Items.HEART_OF_THE_SEA);
 @GameTest(template="empty",batch="five_overlap",timeoutTicks=100)
 public static void overlappingIngredientsProcessAcrossFiveTiers(GameTestHelper h){
  var l=h.getLevel();var recipes=new ArrayList<RecipeHolder<?>>(l.getRecipeManager().getRecipes());
  var id=ResourceLocation.parse("audit:overlap");recipes.removeIf(r->r.id().equals(id));
  recipes.add(new RecipeHolder<>(id,new BatchRecipe("injector",List.of(new BatchRecipe.Input(Ingredient.of(Items.PRISMARINE_SHARD,Items.PRISMARINE_CRYSTALS),1),new BatchRecipe.Input(Ingredient.of(Items.PRISMARINE_SHARD),1)),new ItemStack(Items.HEART_OF_THE_SEA),8,1600,0)));l.getRecipeManager().replaceRecipes(recipes);
  var entry=TierRecipeCatalog.find(l,id);var stock=new KeyCounter();stock.add(A,3);stock.add(B,3);
  var allocated=entry.allocate(stock,3);h.assertTrue(allocated!=null&&allocated.get(A)==3&&allocated.get(B)==3&&entry.available(stock,100)==3,"Overlapping alternatives reassign flexible ingredient; exact original inventory untouched");
  h.assertTrue(stock.get(A)==3&&stock.get(B)==3,"Allocation is simulation only");
  for(int tier=1;tier<=3;tier++){
   var p=new BlockPos(tier*3,1,1);var block=tier==1?org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get():tier==2?org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get():org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.BLOCK.get();h.setBlock(p,block);
   var host=h.getBlockEntity(p);var inv=(net.neoforged.neoforge.items.ItemStackHandler)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"inventory");
   int second=tier==1?6:tier==2?6:1,output=tier==3?9:1;
   inv.setStackInSlot(0,new ItemStack(Items.PRISMARINE_SHARD));inv.setStackInSlot(second,new ItemStack(Items.PRISMARINE_CRYSTALS));
   for(int i=0;i<32;i++)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,tier==3?"work":"work");
   h.assertTrue(inv.getStackInSlot(output).isEmpty()&&inv.getStackInSlot(0).getCount()==1,"No power does not consume inputs tier "+tier);
   var energy=(MachineEnergyBuffer)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"energyBuffer");var charged=new net.minecraft.nbt.CompoundTag();charged.putDouble("StoredEnergyFE",100000);energy.load(charged);
   for(int i=0;i<32;i++)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"work");
   h.assertTrue(inv.getStackInSlot(output).is(Items.HEART_OF_THE_SEA)&&inv.getStackInSlot(output).getCount()==1&&inv.getStackInSlot(0).isEmpty()&&inv.getStackInSlot(second).isEmpty(),"Real local machine processes overlapping recipe exactly tier "+tier);
   var saved=host.saveWithoutMetadata(l.registryAccess());host.loadWithComponents(saved,l.registryAccess());for(int i=0;i<4;i++)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"work");
   h.assertTrue(inv.getStackInSlot(output).getCount()==1,"Completed output survives reload without duplication tier "+tier);
  }
  var host=h.getBlockEntity(new BlockPos(9,1,1));
  var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(A,1),new GenericStack(B,1)),List.of(new GenericStack(OUT,1))),l);
  for(int tier:new int[]{4,5}){var work=new TierNetworkWork(tier);var in=new KeyCounter();in.add(A,3);in.add(B,3);
   h.assertTrue(work.accept(host,1,pattern,new KeyCounter[]{in})&&in.isEmpty(),"Network machine takes full valid overlap batch tier "+tier);
   var tag=new net.minecraft.nbt.CompoundTag();work.save(tag,l.registryAccess());var restored=new TierNetworkWork(tier);restored.load(tag,l.registryAccess());
   h.assertTrue(restored.taskCount()==1,"Overlap network order persists tier "+tier);
  }
  h.succeed();
 }
 @GameTest(template="empty",batch="five_native",timeoutTicks=100)
 public static void realNativeRecipesRespectCurrentTimingPowerAndCapacity(GameTestHelper h){
  var l=h.getLevel();
  for(int tier=1;tier<=3;tier++){
   var p=new BlockPos(tier*3,1,1);var block=tier==1?org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get():tier==2?org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get():org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.BLOCK.get();h.setBlock(p,block);
   var host=h.getBlockEntity(p);var inv=(net.neoforged.neoforge.items.ItemStackHandler)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"inventory");
   int target=tier;var r=TierRecipeCatalog.forTier(l,tier).stream().filter(e->e.tier()==target&&e.time()==0&&e.inputs().size()==1&&e.inputs().getFirst().keys().getFirst() instanceof AEItemKey).findFirst().orElseThrow();
   var in=r.inputs().getFirst();var key=(AEItemKey)in.keys().getFirst();int output=tier==3?9:1;int cap=(int)MachineTier.capacity(tier);
   h.assertTrue(inv.getSlotLimit(0)==cap&&inv.getSlotLimit(output)==cap,"Current input/output capacities tier "+tier);
   inv.setStackInSlot(0,key.toStack(Math.toIntExact(in.count())));
   var energy=(MachineEnergyBuffer)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"energyBuffer");var charged=new net.minecraft.nbt.CompoundTag();charged.putDouble("StoredEnergyFE",energy.getMaxEnergyStored());energy.load(charged);
   for(int i=0;i<r.duration(tier)-1;i++)org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"work");
   h.assertTrue(inv.getStackInSlot(output).isEmpty()&&!inv.getStackInSlot(0).isEmpty(),"Native recipe does not finish early tier "+tier);
   var saved=host.saveWithoutMetadata(l.registryAccess());host.loadWithComponents(saved,l.registryAccess());
   org.ae2ts.ae2ts.crafting.MachineReflection.call(host,"work");
   var expected=r.outputs().getFirst();h.assertTrue(inv.getStackInSlot(output).getCount()==expected.amount()&&AEItemKey.of(inv.getStackInSlot(output)).equals(expected.what())&&inv.getStackInSlot(0).isEmpty(),"Actual native recipe completes exactly after progress reload tier "+tier+" "+r.id());
  }h.succeed();
 }
 @GameTest(template="empty") public static void allocationAgreesWithExhaustiveSmallInventories(GameTestHelper h){
  var id=ResourceLocation.parse("audit:matching");
  for(int a=0;a<=8;a++)for(int b=0;b<=8;b++)for(int n=1;n<=4;n++){
   var r=new TierRecipeCatalog.Entry(id,1,List.of(new TierRecipeCatalog.Input(List.of(A,B),2),new TierRecipeCatalog.Input(List.of(A),1)),List.of(new GenericStack(OUT,1)),1,0,0);
   var stock=new KeyCounter();stock.add(A,a);stock.add(B,b);boolean possible=a>=n&&a+b>=3*n;
   var plan=r.allocate(stock,n);h.assertTrue((plan!=null)==possible,"Allocation matches exhaustive conservation "+a+"/"+b+" copies="+n);
   if(plan!=null)h.assertTrue(plan.get(A)<=a&&plan.get(B)<=b&&plan.get(A)+plan.get(B)==3*n,"Exact allocated quantity");
  }h.succeed();
 }
}
