package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.assembly.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TierMachineGameTests {
    static final ResourceLocation A=ResourceLocation.parse("ae2ts:tier_fixture_a"),B=ResourceLocation.parse("ae2ts:tier_fixture_b");
    static void fixtures(GameTestHelper h){
        var recipes=new ArrayList<RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());recipes.removeIf(r->r.id().equals(A)||r.id().equals(B));
        recipes.add(new RecipeHolder<>(A,new BatchRecipe("injector",List.of(new BatchRecipe.Input(Ingredient.of(Items.COBBLESTONE),1)),new ItemStack(Items.APPLE),640,0,0)));
        recipes.add(new RecipeHolder<>(B,new BatchRecipe("engraver",List.of(new BatchRecipe.Input(Ingredient.of(Items.DIRT),1)),new ItemStack(Items.CARROT),80,0,0)));
        h.getLevel().getRecipeManager().replaceRecipes(recipes);
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void exactLevelsLimitsAndExample(GameTestHelper h){
        fixtures(h);long[] caps={1024,16384,8192,524288,Long.MAX_VALUE};
        for(int i=1;i<=5;i++)h.assertTrue(MachineTier.capacity(i)==caps[i-1],"Exact capacity tier "+i);
        h.assertTrue(MachineTier.tasks(4)==65_536L&&MachineTier.tasks(5)==262_144L,"Nucleus and dimension cube logical parallel limits");
        h.assertTrue(new TierNetworkWork(4).taskLimit()==65_536L&&new TierNetworkWork(5).taskLimit()==262_144L,
                "Actual accepted concurrent recipe task limits match the displayed values");
        int[] duration={640,160,40,5,1};long[] copies={1,16,256,4096,65536};
        for(int i=1;i<=5;i++)h.assertTrue(MachineTier.duration(640,1,i)==duration[i-1]&&MachineTier.copies(1,i)==copies[i-1],"32s example tier "+i);
        h.assertTrue(MachineTier.maxParallelCopies(4,4)==65_536L&&MachineTier.maxParallelCopies(5,5)==262_144L,
                "Factory and hollow machines process the configured number of recipe copies per physical batch");
        var inherited=TierRecipeCatalog.all(h.getLevel()).stream().filter(r->r.id().equals(A)).findFirst().orElseThrow();
        h.assertTrue(inherited.maxCopies(4)==65_536L,"Inherited recipe execution uses the nucleus physical parallel limit");
        var dimensionRecipe=new TierRecipeCatalog.Entry(ResourceLocation.parse("ae2ts:tier_parallel_fixture"),5,List.of(),List.of(),1,0,0);
        h.assertTrue(dimensionRecipe.maxCopies(5)==262_144L,"Dimension cube native recipe execution uses the physical parallel limit");
        h.assertTrue(MachineTier.duration(1,1,5)==1,"Minimum one tick");
        h.setBlock(1,1,1,org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get());h.setBlock(2,1,1,org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get());h.setBlock(3,1,1,SpacetimeAssemblyRegistration.BLOCK.get());
        var a=(org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));var b=(org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var c=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        h.assertTrue(a.inventory().getSlotLimit(0)==1024&&a.inventory().getSlotLimit(1)==1024&&b.inventory().getSlotLimit(0)==16384&&b.inventory().getSlotLimit(1)==16384&&c.inventory().getSlotLimit(0)==8192&&c.inventory().getSlotLimit(9)==8192,"Real input/output slots use new capacities");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void localInheritanceSingleParallelMigrationAndStaging(GameTestHelper h){
        fixtures(h);var p=new BlockPos(2,1,1);h.setBlock(p,SpacetimeAssemblyRegistration.BLOCK.get());var be=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(p);var inv=be.inventory();
        inv.setStackInSlot(0,new ItemStack(Items.COBBLESTONE,256));
        SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        inv.setStackInSlot(1,new ItemStack(Items.DIRT,16));
        for(int i=1;i<39;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(inv.getStackInSlot(9).isEmpty(),"Inherited recipe not early");
        SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(inv.getStackInSlot(9).is(Items.APPLE)&&inv.getStackInSlot(9).getCount()==256&&inv.getStackInSlot(1).getCount()==16,"40t for 256, second recipe not concurrent");
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());var rows=saved.getCompound("inventory").getList("StoredItems",10);for(var raw:rows){var row=(net.minecraft.nbt.CompoundTag)raw;if(row.getInt("Slot")==9)row.putInt("StoredCount",20000);}
        be.loadWithComponents(saved,h.getLevel().registryAccess());h.assertTrue(inv.getStackInSlot(9).getCount()==8192,"Legacy oversize visible output clamps to slot capacity");
        long total=inv.getStackInSlot(9).getCount();inv.setStackInSlot(9,ItemStack.EMPTY);for(int i=0;i<5;i++){SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);if(inv.getStackInSlot(9).is(Items.APPLE)){total+=inv.getStackInSlot(9).getCount();inv.setStackInSlot(9,ItemStack.EMPTY);}}
        h.assertTrue(total==20000,"Legacy overflow preserved exactly, never truncated");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=160)
    public static void networkDifferentRecipesAdvanceTogetherAndPersist(GameTestHelper h){
        fixtures(h);h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,SpacetimeAssemblyRegistration.BLOCK.get());var host=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        h.runAtTickTime(60,()->{
            var grid=host.mainNode().getGrid();var store=new KeyCounter();grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Tier test");}public long insert(AEKey key,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)store.add(key,n);return n;}public void getAvailableStacks(KeyCounter out){out.addAll(store);}}));
            var work=new TierNetworkWork(4);var a=TierRecipeCatalog.all(h.getLevel()).stream().filter(r->r.id().equals(A)).findFirst().orElseThrow();var b=TierRecipeCatalog.all(h.getLevel()).stream().filter(r->r.id().equals(B)).findFirst().orElseThrow();
            for(var r:List.of(a,b)){var inputs=new KeyCounter[]{new KeyCounter()};inputs[0].add(r.inputs().getFirst().keys().getFirst(),r.maxCopies(4));var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(r.inputs().getFirst().keys().getFirst(),1)),r.outputs()),h.getLevel());h.assertTrue(work.accept(host,1,pattern,inputs)&&inputs[0].isEmpty(),"Actual handed-over materials accepted "+r.id());}
            h.assertTrue(work.taskCount()==2,"Two recipes are independent tasks");for(int i=0;i<3;i++)work.tick(host,grid,IActionSource.empty());
            h.assertTrue(store.get(AEItemKey.of(Items.APPLE))==0&&store.get(AEItemKey.of(Items.CARROT))==0,"No early output");
            var tag=new net.minecraft.nbt.CompoundTag();work.save(tag,h.getLevel().registryAccess());var restored=new TierNetworkWork(4);restored.load(tag,h.getLevel().registryAccess());for(int i=0;i<7;i++)restored.tick(host,grid,IActionSource.empty());
            h.assertTrue(store.get(AEItemKey.of(Items.APPLE))==65_536&&store.get(AEItemKey.of(Items.CARROT))==65_536,"Both recipes complete independently at the configured 65,536-copy factory limit");h.assertTrue(!restored.hasContents(),"No repeated tasks or output");restored.tick(host,grid,IActionSource.empty());h.assertTrue(store.get(AEItemKey.of(Items.APPLE))==65_536,"Idle never duplicates");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=80)
    public static void splitMaterialStagingAndBoundedOutputRemainExact(GameTestHelper h){
        fixtures(h);var id=ResourceLocation.parse("ae2ts:tier_large_fixture");
        var recipes=new ArrayList<RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());recipes.removeIf(r->r.id().equals(id));
        recipes.add(new RecipeHolder<>(id,new BatchRecipe("assembly",List.of(new BatchRecipe.Input(Ingredient.of(Items.NETHERRACK),16384)),new ItemStack(Items.QUARTZ,16640),4,0,0)));h.getLevel().getRecipeManager().replaceRecipes(recipes);
        h.setBlock(2,1,1,SpacetimeAssemblyRegistration.BLOCK.get());var be=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var inv=be.inventory();
        inv.setStackInSlot(0,new ItemStack(Items.NETHERRACK,8192));SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(inv.getStackInSlot(0).isEmpty()&&inv.getStackInSlot(9).isEmpty(),"First half staged, no unpaid product");
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());
        inv.setStackInSlot(0,new ItemStack(Items.NETHERRACK,8192));for(int i=0;i<4;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(inv.getStackInSlot(0).isEmpty(),"Both input batches consumed");
        for(int expected:new int[]{8192,8192,256}){
            h.assertTrue(ItemStack.matches(inv.getStackInSlot(9),new ItemStack(Items.QUARTZ,expected)),"Exact bounded delivery of "+expected);
            inv.setStackInSlot(9,ItemStack.EMPTY);
            SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        }
        h.assertTrue(inv.getStackInSlot(9).isEmpty(),"No duplicate output");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=160)
    public static void paidInheritedBatchAndLongMaxStorage(GameTestHelper h){
        fixtures(h);var id=ResourceLocation.parse("ae2ts:tier_paid_fixture");var max=ResourceLocation.parse("ae2ts:tier_long_fixture");
        var recipes=new ArrayList<RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());recipes.removeIf(r->r.id().equals(id)||r.id().equals(max));
        recipes.add(new RecipeHolder<>(id,new BatchRecipe("injector",List.of(new BatchRecipe.Input(Ingredient.of(Items.GRANITE),1)),new ItemStack(Items.ANDESITE),32,20,3)));
        recipes.add(new RecipeHolder<>(max,new org.ae2ts.ae2ts.hollow.HollowRecipe(List.of(new GenericStack(AEItemKey.of(Items.BEDROCK),1)),List.of(new GenericStack(AEItemKey.of(Items.BARRIER),1)),1,0)));
        h.getLevel().getRecipeManager().replaceRecipes(recipes);
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,SpacetimeAssemblyRegistration.BLOCK.get());var host=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        h.runAtTickTime(60,()->{
            var grid=host.mainNode().getGrid();var stock=new KeyCounter();
            var cell=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
            cell.insert(TimeKey.INSTANCE,12287,Actionable.MODULATE,IActionSource.empty());grid.getStorageService().addGlobalStorageProvider(m->m.mount(cell));var source=new appeng.me.helpers.MachineSource(host.mainNode()::getNode);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Paid tier test");}public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}public void getAvailableStacks(KeyCounter out){out.addAll(stock);}}));
            var work=new TierNetworkWork(4);var r=TierRecipeCatalog.all(h.getLevel()).stream().filter(e->e.id().equals(id)).findFirst().orElseThrow();
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.GRANITE),4096)),List.of(new GenericStack(AEItemKey.of(Items.ANDESITE),4096))),h.getLevel());
            var inputs=new KeyCounter[]{new KeyCounter()};inputs[0].add(AEItemKey.of(Items.GRANITE),4096);h.assertTrue(work.accept(host,1,pattern,inputs),"Scaled inherited pattern accepted");work.tick(host,grid,source);
            h.assertTrue(cell.amountMilliBuckets().longValueExact()==12287&&stock.get(AEItemKey.of(Items.ANDESITE))==0,"Missing one time unit charges nothing");cell.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,IActionSource.empty());work.tick(host,grid,source);
            h.assertTrue(cell.amountMilliBuckets().signum()==0&&stock.get(AEItemKey.of(Items.ANDESITE))==0,"Paid batch reserves materials before its five-tick factory duration");
            for(int i=0;i<4;i++)work.tick(host,grid,source);
            h.assertTrue(stock.get(AEItemKey.of(Items.ANDESITE))==4096,"Inherited batch completes exactly after its five-tick factory duration");
            var huge=new TierNetworkWork(5);var mr=TierRecipeCatalog.all(h.getLevel()).stream().filter(e->e.id().equals(max)).findFirst().orElseThrow();var mp=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.BEDROCK),1)),mr.outputs()),h.getLevel());
            var cubeWork=new TierNetworkWork(5);var cubeCopies=cubeWork.taskLimit();var cubePattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.BEDROCK),cubeCopies)),List.of(new GenericStack(AEItemKey.of(Items.BARRIER),cubeCopies))),h.getLevel());var cubeInputs=new KeyCounter[]{new KeyCounter()};cubeInputs[0].add(AEItemKey.of(Items.BEDROCK),cubeCopies);
            h.assertTrue(mr.maxCopies(5)==262_144L&&cubeWork.accept(host,1,cubePattern,cubeInputs),"Dimension cube accepts a 262,144-copy native processing batch");cubeWork.tick(host,grid,source);
            h.assertTrue(stock.get(AEItemKey.of(Items.BARRIER))==262_144L&&!cubeWork.hasContents(),"Dimension cube completes and delivers all 262,144 native outputs in its configured batch");
            var large=new KeyCounter[]{new KeyCounter()};large[0].add(AEItemKey.of(Items.BEDROCK),Long.MAX_VALUE);h.assertTrue(huge.accept(host,1,mp,large),"Long Max accepted with one sparse record");
            var tag=new net.minecraft.nbt.CompoundTag();huge.save(tag,h.getLevel().registryAccess());var restored=new TierNetworkWork(5);restored.load(tag,h.getLevel().registryAccess());var roundtrip=new net.minecraft.nbt.CompoundTag();restored.save(roundtrip,h.getLevel().registryAccess());
            h.assertTrue(tag.equals(roundtrip)&&restored.taskCount()==1,"Long Max quantities survive exact NBT roundtrip");
            var extra=new KeyCounter[]{new KeyCounter()};extra[0].add(AEItemKey.of(Items.BEDROCK),1);h.assertFalse(restored.accept(host,1,mp,extra),"Overflow order refused without consuming input");h.assertTrue(extra[0].get(AEItemKey.of(Items.BEDROCK))==1,"Overflow retains caller ownership");restored.clear();h.assertFalse(restored.hasContents(),"Teardown clears huge quantities without iteration per item");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=160)
    public static void moreThan64IndependentRecipesAndOldPaidWorkMigrate(GameTestHelper h){
        var recipes=new ArrayList<RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());recipes.removeIf(r->r.id().getPath().startsWith("tier_many_"));
        for(int i=1;i<=70;i++)recipes.add(new RecipeHolder<>(ResourceLocation.parse("ae2ts:tier_many_"+i),new org.ae2ts.ae2ts.factory.FactoryRecipe(List.of(new GenericStack(AEItemKey.of(Items.EMERALD),i)),List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),i)),4,0)));
        h.getLevel().getRecipeManager().replaceRecipes(recipes);h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,SpacetimeAssemblyRegistration.BLOCK.get());var host=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        h.runAtTickTime(60,()->{
            var grid=host.mainNode().getGrid();var stock=new KeyCounter();grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Many recipe test");}public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}public void getAvailableStacks(KeyCounter out){out.addAll(stock);}}));
            var work=new TierNetworkWork(4);for(int i=1;i<=70;i++){var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.EMERALD),i)),List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),i))),h.getLevel());var in=new KeyCounter[]{new KeyCounter()};in[0].add(AEItemKey.of(Items.EMERALD),i);h.assertTrue(work.accept(host,1,pattern,in),"Independent recipe accepted "+i);}
            h.assertTrue(work.taskCount()==70,"No old 64-recipe queue limit");for(int i=0;i<4;i++)work.tick(host,grid,IActionSource.empty());h.assertTrue(stock.get(AEItemKey.of(Items.DIAMOND))==0,"Seventy jobs do not finish early");work.tick(host,grid,IActionSource.empty());h.assertTrue(stock.get(AEItemKey.of(Items.DIAMOND))==2485&&!work.hasContents(),"Seventy recipes finish independently in five factory ticks");
            var tag=new net.minecraft.nbt.CompoundTag();tag.putInt("FactoryOrderVersion",1);tag.putInt("FactoryTicks",2);tag.putInt("FactoryTotalTicks",4);tag.putInt("WorkSide",1);var products=new net.minecraft.nbt.ListTag();products.add(GenericStack.writeTag(h.getLevel().registryAccess(),new GenericStack(AEItemKey.of(Items.DIAMOND),7)));tag.put("FactoryProducts",products);
            var old=new TierNetworkWork(4);old.migrate(tag,"Factory",h.getLevel().registryAccess(),h.getLevel());old.tick(host,grid,IActionSource.empty());h.assertTrue(stock.get(AEItemKey.of(Items.DIAMOND))==2485,"Paid legacy job preserves remaining duration");old.tick(host,grid,IActionSource.empty());h.assertTrue(stock.get(AEItemKey.of(Items.DIAMOND))==2492&&!old.hasContents(),"Paid legacy output completes once without charging material again");
            var unknown=tag.copy();var unknownProducts=new net.minecraft.nbt.ListTag();unknownProducts.add(GenericStack.writeTag(h.getLevel().registryAccess(),new GenericStack(AEItemKey.of(Items.OBSIDIAN),9)));unknown.put("FactoryProducts",unknownProducts);old.migrate(unknown,"Factory",h.getLevel().registryAccess(),h.getLevel());old.tick(host,grid,IActionSource.empty());old.tick(host,grid,IActionSource.empty());h.assertTrue(stock.get(AEItemKey.of(Items.OBSIDIAN))==9&&!old.hasContents(),"Removed recipe does not discard already paid old output");h.succeed();
        });
    }
}
