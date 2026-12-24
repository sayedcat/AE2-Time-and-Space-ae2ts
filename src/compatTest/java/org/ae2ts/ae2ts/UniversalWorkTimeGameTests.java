package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.*;
import appeng.blockentity.crafting.MolecularAssemblerBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import mekanism.common.tile.prefab.TileEntityElectricMachine;
import mekanism.common.tile.factory.TileEntityItemStackToItemStackFactory;
import io.github.lounode.ae2cs.common.block.entity.CrystalPulverizerBlockEntity;
import io.github.lounode.ae2cs.common.block.entity.CrystalAggregatorBlockEntity;
import io.github.lounode.ae2cs.common.block.entity.CircuitEtcherBlockEntity;
import io.github.lounode.ae2cs.common.block.entity.AENetworkedSelfPoweredBlockEntity;
import io.github.lounode.ae2cs.common.recipe.circuit_etcher.CircuitEtcherRecipe;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.*;
import org.ae2ts.ae2ts.vector.work.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UniversalWorkTimeGameTests {
    private static void crystalTick(AENetworkedSelfPoweredBlockEntity machine){
        WorkTimeAcceleration.tick(machine,machine::serverTick);
    }
    @GameTest(template="empty",timeoutTicks=240)
    public static void crystalSciencePulverizerRealWorldProgressEnergyAndIdle(GameTestHelper h){
        var p=new BlockPos(6,1,1);set(h,p,"ae2cs:crystal_pulverizer");
        var machine=(CrystalPulverizerBlockEntity)h.getBlockEntity(p);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            machine.getInputInv().setItemDirect(0,AEItems.CERTUS_QUARTZ_CRYSTAL.stack());
            h.runAfterDelay(5,()->{
                h.assertTrue(machine.getRecipeProgress()==0&&amount(host)==0,"Actual Crystal Science machine without energy collects nothing");
                machine.injectAEPower(80_000,Actionable.MODULATE);
                h.runAfterDelay(45,()->{
                    h.assertTrue(machine.getOutputInv().getStackInSlot(0).is(AEItems.CERTUS_QUARTZ_DUST.asItem()),"Real world ticker completes Crystal Science powder recipe");
                    h.assertTrue(amount(host)==20_000,"8000 AE / 200 AE per base tick = 40 base ticks = 20 B including final tick");
                    h.runAfterDelay(10,()->{h.assertTrue(amount(host)==20_000,"Powered but idle Crystal Science collects nothing");h.succeed();});
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crystalSciencePulverizerSpeedOverloadAndBlockedOutput(GameTestHelper h){
        var p=new BlockPos(6,1,1);set(h,p,"ae2cs:crystal_pulverizer");
        var machine=(CrystalPulverizerBlockEntity)h.getBlockEntity(p);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            for(int scenario=0;scenario<3;scenario++){
                machine.getInputInv().clear();machine.getOutputInv().clear();machine.getUpgrades().clear();host.getReturnInventory().clear();
                if(scenario==1)for(int i=0;i<4;i++)machine.getUpgrades().setItemDirect(i,AEItems.SPEED_CARD.stack());
                if(scenario==2)machine.getUpgrades().setItemDirect(0,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2cs:overload_card"))));
                machine.injectAEPower(80_000,Actionable.MODULATE);
                machine.getInputInv().setItemDirect(0,AEItems.CERTUS_QUARTZ_CRYSTAL.stack());
                int calls=0;while(machine.getOutputInv().isEmpty()&&calls<50){crystalTick(machine);calls++;}
                h.assertTrue(!machine.getOutputInv().isEmpty(),"Actual recipe completes with native speed/overload cards, scenario="+scenario);
                h.assertTrue(amount(host)==20_000,"Every native speed mode keeps 40-base-tick / 20 B budget, scenario="+scenario+", amount="+amount(host));
                h.assertTrue(scenario==0?calls==40:calls<40,"Native acceleration really shortens recipe execution");
            }
            machine.getInputInv().setItemDirect(0,AEItems.CERTUS_QUARTZ_CRYSTAL.stack());
            for(int i=0;i<machine.getOutputInv().size();i++)machine.getOutputInv().setItemDirect(i,new ItemStack(Items.COBBLESTONE,64));
            // This machine pays work before checking output room. Let it reach the actual blocked
            // boundary, rather than mistake its final legitimate processing tick for idle work.
            for(int i=0;i<50&&(machine.getActiveRecipeEnergyCost()==0||machine.getRecipeProgress()<machine.getActiveRecipeEnergyCost());i++)crystalTick(machine);
            h.assertTrue(machine.getRecipeProgress()==machine.getActiveRecipeEnergyCost()&&machine.getRecipeProgress()>0,"Native machine reaches blocked completed-progress boundary");
            long before=amount(host);
            for(int i=0;i<10;i++)crystalTick(machine);
            h.assertTrue(amount(host)==before,"Output blocked at completed progress cannot collect repeatedly");
            h.assertTrue(machine.getInputInv().getStackInSlot(0).getCount()==1,"Blocked output never duplicates or consumes the input");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crystalScienceAggregatorAndEtcherRealRecipes(GameTestHelper h){
        var p=new BlockPos(6,1,1);set(h,p,"ae2cs:crystal_aggregator");
        var machine=(CrystalAggregatorBlockEntity)h.getBlockEntity(p);var host=collector(h,p,false);
        var q=new BlockPos(6,1,3);set(h,q,"ae2cs:circuit_etcher");var etcher=(CircuitEtcherBlockEntity)h.getBlockEntity(q);
        host.vectorConnections().connect(host.vectorConnections().reserve(Direction.UP),h.absolutePos(q),Direction.UP);
        h.runAtTickTime(80,()->{
            machine.injectAEPower(80_000,Actionable.MODULATE);
            for(int i=0;i<4;i++)machine.getUpgrades().setItemDirect(i,AEItems.SPEED_CARD.stack());
            machine.getInputInv().setItemDirect(0,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:printed_logic_processor")),32));
            machine.getInputInv().setItemDirect(1,new ItemStack(Items.REDSTONE,32));
            machine.getInputInv().setItemDirect(2,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:printed_silicon")),32));
            for(int i=0;i<20&&machine.getOutputInv().isEmpty();i++)crystalTick(machine);
            h.assertTrue(machine.getOutputInv().getStackInSlot(0).is(AEItems.LOGIC_PROCESSOR.asItem())&&machine.getOutputInv().getStackInSlot(0).getCount()==32,"Real aggregation recipe consumes actual ingredients and outputs 32 processors");
            h.assertTrue(amount(host)==128_000,"51200 AE recipe / 200 = 256 base ticks = 128 B regardless of speed cards");
            host.getReturnInventory().clear();
            var recipe=(CircuitEtcherRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2cs:circuit_etcher/logic_processor")).orElseThrow().value();
            int slot=0;for(var ingredient:recipe.required()){
                var stacks=ingredient.ingredient().getItems();h.assertTrue(stacks.length>0,"Installed etching ingredient resolves");
                etcher.getInputInv().setItemDirect(slot++,stacks[0].copyWithCount(ingredient.count()));
            }
            etcher.injectAEPower(80_000,Actionable.MODULATE);
            for(int i=0;i<4;i++)etcher.getUpgrades().setItemDirect(i,AEItems.SPEED_CARD.stack());
            for(int i=0;i<30&&etcher.getOutputInv().isEmpty();i++)crystalTick(etcher);
            h.assertTrue(etcher.getOutputInv().getStackInSlot(0).is(AEItems.LOGIC_PROCESSOR.asItem())&&etcher.getOutputInv().getStackInSlot(0).getCount()==36,"Real etching recipe completes actual 36 processors");
            h.assertTrue(amount(host)==144_000,"57600 AE / 200 = 288 base ticks = 144 B, amount="+amount(host));h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crystalScienceSelfAssemblyExcludedWithoutCharge(GameTestHelper h) {
        var pos=new BlockPos(6,1,1);set(h,pos,"ae2cs:meteorite_pattern_provider");
        var machine=h.getBlockEntity(pos);var host=collector(h,pos,true);
        h.runAtTickTime(80,()->{
            h.assertTrue(WorkTimeAcceleration.accelerationExcluded(machine),"Actual Crystal Science self-assembly provider is excluded");
            var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
            var storage=host.timeLogic().grid().getStorageService().getInventory();
            storage.insert(TimeKey.INSTANCE,10_000_000,Actionable.MODULATE,host.timeLogic().source());
            long before=storage.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source());
            int[] calls={0,0};
            WorkTimeAcceleration.tick(machine,()->{calls[0]++;WorkTimeCollection.progressed(machine,1);},()->calls[1]++);
            h.assertTrue(calls[0]==1&&calls[1]==0,"Native call retained; even reported work never triggers extra self-assembly calls");
            h.assertTrue(storage.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source())==before,"Excluded provider consumes no network time");
            while(host.vectorConnections().outputMode()!=VectorResourceMode.REJECT)host.vectorConnections().cycleMode(true);
            while(host.vectorConnections().inputMode()!=VectorResourceMode.TIME)host.vectorConnections().cycleMode(false);
            WorkTimeCollection.progressed(machine,100);
            WorkTimeCollection.progressedMilliBuckets(machine,50_000);
            h.assertTrue(MolecularAssemblyPolicy.excluded(machine)&&amount(host)==0,"Actual Crystal Science self-assembly collects no time with input enabled");
            h.assertTrue(WorkProgressObservers.before(machine)==null,"Self-assembly cannot collect through optional observers");
            h.succeed();
        });
    }
    private static long amount(TimeTechInterfaceBlockEntity host) {
        long total=0;for(int i=0;i<9;i++)if(host.getReturnInventory().getKey(i)==TimeKey.INSTANCE)total+=host.getReturnInventory().getAmount(i);return total;
    }
    private static TimeTechInterfaceBlockEntity collector(GameTestHelper h,BlockPos target,boolean output) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        var links=host.vectorConnections();
        while(links.inputMode()!=(output?VectorResourceMode.REJECT:VectorResourceMode.TIME))links.cycleMode(false);
        if(output) {
            do{links.cycleMode(true);}while(links.outputMode()!=VectorResourceMode.TIME);
            host.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,8_000_000));
            host.getStorage().setStack(0,new GenericStack(TimeKey.INSTANCE,8_000_000));
            h.setBlock(3,1,1,AEBlocks.DRIVE.block());
            ((DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1))).getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
        }
        links.connect(links.reserve(Direction.UP),h.absolutePos(target),Direction.UP);
        return host;
    }
    private static void set(GameTestHelper h,BlockPos pos,String id) {h.setBlock(pos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));}
    private static mekanism.api.inventory.IInventorySlot slot(Object machine,String name) {return (mekanism.api.inventory.IInventorySlot)OptionalWorkAdapters.field(machine,name);}
    private static void mekTick(TileEntityElectricMachine machine) {
        WorkTimeAcceleration.tick(machine,()->mekanism.common.tile.base.TileEntityMekanism.tickServer(machine.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine));
    }
    @GameTest(template="empty",timeoutTicks=400)
    public static void mekanismRealRecipeUpgradeIdleAndBlocked(GameTestHelper h) {
        var p=new BlockPos(6,1,1);set(h,p,"mekanism:energized_smelter");
        var machine=(TileEntityElectricMachine)h.getBlockEntity(p);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            slot(machine,"inputSlot").setStack(new ItemStack(Items.IRON_ORE));
            for(int i=0;i<5;i++)mekTick(machine);
            h.assertTrue(amount(host)==0,"Missing energy produces zero time");
            machine.getComponent().addUpgrades(mekanism.api.Upgrade.ENERGY,8);
            machine.getComponent().addUpgrades(mekanism.api.Upgrade.SPEED,8);
            machine.getEnergyContainer().setEnergy(machine.getEnergyContainer().getMaxEnergy());
            for(int i=0;i<250&&slot(machine,"outputSlot").isEmpty();i++)mekTick(machine);
            h.assertTrue(slot(machine,"outputSlot").getStack().is(Items.IRON_INGOT),"MEK actual upgraded recipe completes");
            h.assertTrue(amount(host)==100_000,"200 base ticks independent of speed upgrades, actual="+amount(host));
            for(int i=0;i<20;i++)mekTick(machine);
            h.assertTrue(amount(host)==100_000,"Idle MEK produces zero time");
            slot(machine,"outputSlot").setStack(new ItemStack(Items.IRON_INGOT,64));slot(machine,"inputSlot").setStack(new ItemStack(Items.IRON_ORE));
            for(int i=0;i<20;i++)mekTick(machine);
            h.assertTrue(amount(host)==100_000,"Blocked output produces zero time");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void mekanismRealWorldTickerAcceleration(GameTestHelper h) {
        var p=new BlockPos(6,1,1);set(h,p,"mekanism:energized_smelter");
        var machine=(TileEntityElectricMachine)h.getBlockEntity(p);var host=collector(h,p,true);
        h.runAtTickTime(80,()->{
            machine.getEnergyContainer().setEnergy(machine.getEnergyContainer().getMaxEnergy());
            slot(machine,"inputSlot").setStack(new ItemStack(Items.IRON_ORE));
            h.runAfterDelay(2,()->{
                h.assertTrue(slot(machine,"outputSlot").getStack().is(Items.IRON_INGOT),"Real world MEK ticker accelerates 200-tick recipe in two ticks");
                h.assertTrue(amount(host)==0,"Paid acceleration collects no time");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void mekanismFactoryParallelWork(GameTestHelper h) {
        var p=new BlockPos(6,1,1);set(h,p,"mekanism:basic_smelting_factory");
        var machine=(TileEntityItemStackToItemStackFactory)h.getBlockEntity(p);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            machine.getEnergyContainer().setEnergy(machine.getEnergyContainer().getMaxEnergy());
            @SuppressWarnings("unchecked") var slots=(java.util.List<mekanism.api.inventory.IInventorySlot>)OptionalWorkAdapters.field(machine,"inputSlots");
            for(var inventory:slots)inventory.setStack(new ItemStack(Items.IRON_ORE));
            for(int i=0;i<200;i++)WorkTimeAcceleration.tick(machine,()->mekanism.common.tile.base.TileEntityMekanism.tickServer(machine.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine));
            long ingots=machine.getInventorySlots(null).stream().map(mekanism.api.inventory.IInventorySlot::getStack).filter(s->s.is(Items.IRON_INGOT)).mapToLong(ItemStack::getCount).sum();
            h.assertTrue(ingots==3,"Three real factory streams complete, actual="+ingots);
            h.assertTrue(amount(host)==300_000,"Each stream counted once, actual="+amount(host));h.succeed();
        });
    }
    private static appeng.api.crafting.IPatternDetails pattern(GameTestHelper h) {
        var raw=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("minecraft:gold_ingot_from_gold_block")).orElseThrow();
        @SuppressWarnings("unchecked") var recipe=(RecipeHolder<CraftingRecipe>)(Object)raw;
        var inputs=new ItemStack[9];java.util.Arrays.fill(inputs,ItemStack.EMPTY);inputs[0]=new ItemStack(Items.GOLD_BLOCK);
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeCraftingPattern(recipe,inputs,new ItemStack(Items.GOLD_INGOT,9),false,false),h.getLevel());
    }
    private static KeyCounter[] inputs() {
        var inputs=new KeyCounter[]{new KeyCounter()};inputs[0].add(AEItemKey.of(Items.GOLD_BLOCK),1);return inputs;
    }
    public static class ContractMachine extends net.minecraft.world.level.block.entity.ChestBlockEntity {
        public long progress,total=3,completed;
        public boolean active=true;
        public String recipe="first";
        public ContractMachine(BlockPos p) {super(p,net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());}
    }
    public static final class InheritedContractMachine extends ContractMachine { public InheritedContractMachine(BlockPos p){super(p);} }
    // No WorkTimeSource, registration, profile or machine-specific hook: automatic discovery only.
    public static class AutoRecipeMachine extends net.minecraft.world.level.block.entity.ChestBlockEntity {
        public RecipeHolder<?> currentRecipe;
        public long progress,maxProgress,completedRecipes;
        public boolean active=true;
        public AutoRecipeMachine(BlockPos p){super(p,net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());}
    }
    public static final class InheritedAutoRecipeMachine extends AutoRecipeMachine {public InheritedAutoRecipeMachine(BlockPos p){super(p);}}
    public static final class ExplicitBaseRecipeMachine extends AutoRecipeMachine {
        public static final int BASE_TICKS_REQUIRED=100;
        public ExplicitBaseRecipeMachine(BlockPos p){super(p);}
    }
    public static class CountdownRecipeMachine extends net.minecraft.world.level.block.entity.ChestBlockEntity {
        public Recipe<?> recipe;
        public long remainingTicks;
        public CountdownRecipeMachine(BlockPos p){super(p,net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());}
    }
    public static final class ExplicitBaseCountdownMachine extends CountdownRecipeMachine {
        public static final int BASE_TICKS_REQUIRED=100;
        public ExplicitBaseCountdownMachine(BlockPos p){super(p);}
    }
    public record CachedRecipe(Object recipe) { public Object getRecipe(){return recipe;} }
    public record SecondsRecipe(double durationSeconds, ItemStack result) {}
    public record MillisRecipe(long durationMillis) {}
    public record DurationRecipe(java.time.Duration duration) {}
    public static final class AlternateRecipeContext { public Object currentRecipe=timedRecipe(100); }
    public interface DefaultTimedRecipe { default int getDurationTicks(){return 100;} }
    public static final class InterfaceTimedRecipe implements DefaultTimedRecipe {}
    public static class ProcessingContext {
        public Object currentRecipe;
        public long progress,maxProgress=10,completedRecipes;
        public boolean active=true;
        public ProcessingContext context=this;
    }
    public static class NestedMachine extends net.minecraft.world.level.block.entity.ChestBlockEntity {
        // Declared as Object deliberately: runtime component APIs need no mod dependency.
        private Object recipeLogic=new ProcessingContext();
        public Object getRecipeLogic(){return recipeLogic;}
        public NestedMachine(BlockPos p){super(p,net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());}
        ProcessingContext logic(){return (ProcessingContext)recipeLogic;}
    }
    public static class ContextRecipeMachine extends net.minecraft.world.level.block.entity.ChestBlockEntity {
        public long progress,maxProgress=10,completedRecipes;
        public Object ctx;
        public ContextRecipeMachine(BlockPos p){super(p,net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());}
    }
    public static final class AmbiguousMachine extends NestedMachine {
        public ProcessingContext processor=new ProcessingContext();
        public AmbiguousMachine(BlockPos p){super(p);}
    }
    private static void nestedStep(NestedMachine machine){
        WorkTimeAcceleration.tick(machine,()->{
            var ctx=machine.logic();ctx.progress++;
            if(ctx.progress==ctx.maxProgress){ctx.progress=0;ctx.completedRecipes++;ctx.currentRecipe=null;}
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crossModNestedWrappersUnitsInheritanceAndCycles(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            Object[] recipes={new SecondsRecipe(5,new ItemStack(Items.IRON_INGOT)),new MillisRecipe(5000),
                    new DurationRecipe(java.time.Duration.ofSeconds(5)),new InterfaceTimedRecipe(),timedRecipe(100)};
            for(Object recipe:recipes){
                host.getReturnInventory().clear();var machine=new NestedMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
                machine.logic().currentRecipe=java.util.Optional.of(new CachedRecipe(java.util.Optional.of(recipe)));
                for(int i=0;i<10;i++)nestedStep(machine);
                h.assertTrue(amount(host)==50_000,"Nested live processing context with wrappers and explicit units keeps 100 base ticks: "+recipe.getClass()+", amount="+amount(host));
                for(int i=0;i<10;i++)WorkTimeAcceleration.tick(machine,()->{});
                h.assertTrue(amount(host)==50_000,"Cyclic context and idle cached data neither recurse nor collect twice");
            }
            host.getReturnInventory().clear();var machine=new NestedMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
            machine.logic().currentRecipe=new SecondsRecipe(1.125,ItemStack.EMPTY);machine.logic().maxProgress=3;
            for(int i=0;i<3;i++)nestedStep(machine);
            h.assertTrue(amount(host)==11_500,"Fractional seconds round once to 23 base ticks, then preserve exact budget");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crossModRecipeContextAndRecipeId(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            var machine=new ContextRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());machine.ctx=new CachedRecipe(timedRecipe(100));
            for(int i=0;i<10;i++)WorkTimeAcceleration.tick(machine,()->{
                machine.progress++;if(machine.progress==10){machine.progress=0;machine.completedRecipes++;machine.ctx=null;}
            });
            h.assertTrue(amount(host)==50_000,"Root progress and nested recipe context are read together");
            host.getReturnInventory().clear();var nested=new NestedMachine(h.absolutePos(p));nested.setLevel(h.getLevel());
            nested.logic().currentRecipe=ResourceLocation.parse("minecraft:iron_ingot_from_smelting_iron_ore");
            for(int i=0;i<10;i++)nestedStep(nested);
            h.assertTrue(amount(host)==100_000,"Current recipe ID resolves exact installed 200-tick recipe without searching");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crossModNestedPauseCancellationSwapAndParallelSafety(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            var machine=new NestedMachine(h.absolutePos(p));machine.setLevel(h.getLevel());var recipe=new MillisRecipe(5000);
            machine.logic().currentRecipe=recipe;
            for(int i=0;i<4;i++)nestedStep(machine);
            h.assertTrue(amount(host)==20_000,"Nested component advances real 40 percent");
            for(int i=0;i<10;i++)WorkTimeAcceleration.tick(machine,()->{});
            h.assertTrue(amount(host)==20_000,"Paused nested processor collects nothing");
            WorkTimeAcceleration.tick(machine,()->{machine.logic().currentRecipe=null;machine.logic().progress=0;});
            h.assertTrue(amount(host)==20_000,"Cancelled component does not settle remaining budget");
            machine.logic().currentRecipe=recipe;
            WorkTimeAcceleration.tick(machine,()->{var next=new ProcessingContext();next.currentRecipe=recipe;next.progress=9;machine.recipeLogic=next;});
            h.assertTrue(amount(host)==20_000,"Replacing a component cannot look like a recipe completion or advancement");
            nestedStep(machine);
            h.assertTrue(amount(host)==25_000,"Replacement skips its unobserved 90 percent, settles only final ten");
            var ambiguous=new AmbiguousMachine(h.absolutePos(p));ambiguous.setLevel(h.getLevel());
            ambiguous.logic().currentRecipe=recipe;ambiguous.processor.currentRecipe=recipe;
            for(int i=0;i<3;i++)WorkTimeAcceleration.tick(ambiguous,()->{ambiguous.logic().progress++;ambiguous.processor.progress++;});
            h.assertTrue(amount(host)==25_000,"Independent parallel streams never mix recipe, progress or completion counters");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crossModCustomRecipeOutputConfirmsCompletion(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            // This fixture deliberately lacks a completion counter, unlike the context above.
            var custom=new CustomOutputMachine(h.absolutePos(p));custom.setLevel(h.getLevel());
            custom.recipe=new SecondsRecipe(5,new ItemStack(Items.IRON_INGOT));
            for(int i=0;i<10;i++)WorkTimeAcceleration.tick(custom,()->{
                custom.progress++;if(custom.progress==10){custom.progress=0;custom.recipe=null;custom.setItem(0,new ItemStack(Items.IRON_INGOT));}
            });
            h.assertTrue(amount(host)==50_000,"A mod-defined timed recipe plus real output increase confirms completion without vanilla Recipe interface");h.succeed();
        });
    }
    public static final class CustomOutputMachine extends net.minecraft.world.level.block.entity.ChestBlockEntity {
        public SecondsRecipe recipe;
        public long progress,maxProgress=10;
        public CustomOutputMachine(BlockPos p){super(p,net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());}
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void crossModChangedContextImplementationRecovers(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            var machine=new ContextRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());machine.ctx=new CachedRecipe(timedRecipe(100));
            WorkTimeAcceleration.tick(machine,()->machine.progress++);
            h.assertTrue(amount(host)==5000,"Initial cached context reads first tenth");
            machine.ctx=new AlternateRecipeContext();
            WorkTimeAcceleration.tick(machine,()->machine.progress++);
            h.assertTrue(amount(host)==5000,"Stale context implementation cannot mint guessed time");
            WorkTimeAcceleration.tick(machine,()->machine.progress++);
            h.assertTrue(amount(host)==10_000,"New context implementation is rediscovered instead of remaining permanently unsupported");h.succeed();
        });
    }
    private static RecipeHolder<?> smelting(GameTestHelper h){
        return h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("minecraft:iron_ingot_from_smelting_iron_ore")).orElseThrow();
    }
    private static RecipeHolder<?> timedRecipe(int base){
        return new RecipeHolder<>(ResourceLocation.parse("ae2ts:test_base_"+base),new SmeltingRecipe("",CookingBookCategory.MISC,
                Ingredient.of(Items.IRON_ORE),new ItemStack(Items.IRON_INGOT),0,base));
    }
    private static void recipeStep(AutoRecipeMachine machine){
        WorkTimeAcceleration.tick(machine,()->{
            machine.progress++;
            if(machine.progress==machine.maxProgress){machine.progress=0;machine.completedRecipes++;machine.currentRecipe=null;machine.active=false;}
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void automaticBaseHundredTicksFastSlowPausedAndShared(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var first=collector(h,p,false);
        h.setBlock(1,1,3,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,3,TimeTechInterfaceRegistration.TIME_BLOCK.get());
        var second=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,3));
        while(second.vectorConnections().inputMode()!=VectorResourceMode.TIME)second.vectorConnections().cycleMode(false);
        second.vectorConnections().connect(second.vectorConnections().reserve(Direction.UP),h.absolutePos(p),Direction.UP);
        first.vectorConnections().connect(first.vectorConnections().reserve(Direction.UP),h.absolutePos(p),Direction.NORTH);
        h.runAtTickTime(80,()->{
            h.assertTrue(first.getMainNode().isActive()&&second.getMainNode().isActive(),"Two real collectors online");
            for(int duration:new int[]{100,10,200,3}){
                first.getReturnInventory().clear();second.getReturnInventory().clear();
                var machine=new InheritedAutoRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
                machine.currentRecipe=timedRecipe(100);machine.maxProgress=duration;
                for(int i=0;i<duration;i++)recipeStep(machine);
                h.assertTrue(amount(first)==25_000&&amount(second)==25_000,
                        "100 base ticks produce 50 B in total, split once per interface, actual duration="+duration);
            }
            first.getReturnInventory().clear();second.getReturnInventory().clear();
            var machine=new AutoRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
            machine.currentRecipe=timedRecipe(100);machine.maxProgress=100;
            for(int i=0;i<40;i++)recipeStep(machine);
            h.assertTrue(amount(first)+amount(second)==20_000,"40 percent actual progress collects 20 B");
            for(int i=0;i<50;i++)WorkTimeAcceleration.tick(machine,()->{});
            h.assertTrue(amount(first)+amount(second)==20_000,"Fifty paused calls do not mint time");
            while(machine.currentRecipe!=null)recipeStep(machine);
            h.assertTrue(amount(first)==25_000&&amount(second)==25_000,"Resume completes original 50 B budget");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void automaticExplicitBaseOverridesModifiedRecipeAndRescaling(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            var machine=new ExplicitBaseRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
            machine.currentRecipe=timedRecipe(10);machine.maxProgress=10;
            for(int i=0;i<10;i++)recipeStep(machine);
            h.assertTrue(amount(host)==50_000,"Explicit unmodified 100-tick base overrides upgrade-adjusted 10-tick recipe");
            host.getReturnInventory().clear();
            var countdown=new ExplicitBaseCountdownMachine(h.absolutePos(p));countdown.setLevel(h.getLevel());
            countdown.recipe=timedRecipe(10).value();countdown.remainingTicks=10;
            for(int i=0;i<10;i++)WorkTimeAcceleration.tick(countdown,()->{
                countdown.remainingTicks--;
                if(countdown.remainingTicks==0){countdown.setItem(0,new ItemStack(Items.IRON_INGOT));countdown.recipe=null;}
            });
            h.assertTrue(amount(host)==50_000,"Unmodified base budget stays separate from upgrade-adjusted countdown duration");
            host.getReturnInventory().clear();
            var changing=new AutoRecipeMachine(h.absolutePos(p));changing.setLevel(h.getLevel());
            changing.currentRecipe=timedRecipe(100);changing.maxProgress=100;
            for(int i=0;i<40;i++)recipeStep(changing);
            h.assertTrue(amount(host)==20_000,"First 40 percent collects 20 B");
            WorkTimeAcceleration.tick(changing,()->{changing.maxProgress=10;changing.progress=4;});
            h.assertTrue(amount(host)==20_000,"Speed upgrade rescaling 40/100 to 4/10 produces no time");
            for(int i=0;i<6;i++)recipeStep(changing);
            h.assertTrue(amount(host)==50_000,"Mid-job speed change retains the 100-base-tick budget");
            host.getReturnInventory().clear();
            var rollback=new AutoRecipeMachine(h.absolutePos(p));rollback.setLevel(h.getLevel());
            rollback.currentRecipe=timedRecipe(100);rollback.maxProgress=100;
            for(int i=0;i<40;i++)recipeStep(rollback);
            WorkTimeAcceleration.tick(rollback,()->rollback.progress=0);
            while(rollback.currentRecipe!=null)recipeStep(rollback);
            h.assertTrue(amount(host)==50_000,"Progress rollback without successful completion cannot pay the same job twice");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void automaticRecipeDurationProgressSpeedAndIdle(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        var machine=new InheritedAutoRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
        h.runAtTickTime(80,()->{
            var recipe=smelting(h);
            long base=((AbstractCookingRecipe)recipe.value()).getCookingTime();
            machine.currentRecipe=recipe;machine.maxProgress=3;
            for(int i=0;i<3;i++)WorkTimeAcceleration.tick(machine,()->{
                machine.progress++;
                if(machine.progress==3){machine.progress=0;machine.completedRecipes++;machine.currentRecipe=null;machine.active=false;}
            });
            h.assertTrue(amount(host)==base*500,"Automatic inherited accessors collect exact recipe duration across speed upgrades and completion");
            machine.currentRecipe=recipe;machine.active=true;
            for(int i=0;i<10;i++)WorkTimeAcceleration.tick(machine,()->{});
            h.assertTrue(amount(host)==base*500,"Cached recipe with no real progress (energy/output/pause) produces zero time");
            machine.active=false;
            WorkTimeAcceleration.tick(machine,()->machine.progress++);
            h.assertTrue(amount(host)==base*500,"Explicit inactive state blocks speculative collection");
            machine.active=true;machine.progress=0;
            WorkTimeAcceleration.tick(machine,()->{machine.progress=2;WorkTimeCollection.progressedMilliBuckets(machine,123);});
            h.assertTrue(amount(host)==base*500+123,"Precise hook takes precedence over automatic observer without double counting");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void automaticCountdownCompletionCancellationAndNoCatchup(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        var machine=new CountdownRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
        h.runAtTickTime(80,()->{
            var recipe=smelting(h).value();long base=((AbstractCookingRecipe)recipe).getCookingTime();
            machine.recipe=recipe;machine.remainingTicks=base;
            for(int i=0;i<base;i++)WorkTimeAcceleration.tick(machine,()->{
                machine.remainingTicks--;
                if(machine.remainingTicks==0){machine.setItem(0,new ItemStack(Items.IRON_INGOT));machine.recipe=null;}
            });
            h.assertTrue(amount(host)==base*500,"Countdown plus actual output proves final tick without a completion counter");
            machine.recipe=recipe;machine.remainingTicks=base;
            WorkTimeAcceleration.tick(machine,()->{machine.recipe=null;machine.remainingTicks=0;});
            h.assertTrue(amount(host)==base*500,"Recipe cancellation with no new result does not mint its remaining duration");
            machine.recipe=recipe;machine.remainingTicks=base;
            WorkTimeAcceleration.tick(machine,()->machine.remainingTicks=0);
            h.assertTrue(amount(host)==base*500,"Cleared countdown with stale cached recipe is not successful completion");
            machine.recipe=recipe;machine.remainingTicks=base/2;
            WorkTimeAcceleration.tick(machine,()->machine.remainingTicks--);
            h.assertTrue(amount(host)==base*500+500,"Connecting halfway collects only new progress, never past recipe time");
            machine.recipe=null;
            WorkTimeAcceleration.tick(machine,()->{machine.remainingTicks=base;});
            h.assertTrue(amount(host)==base*500+500,"Arbitrary countdown with no actual recipe produces nothing");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void automaticRecipeStartupReplacementAndUnknownDuration(GameTestHelper h){
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        var machine=new AutoRecipeMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
        h.runAtTickTime(80,()->{
            var recipe=smelting(h);machine.maxProgress=((AbstractCookingRecipe)recipe.value()).getCookingTime();
            WorkTimeAcceleration.tick(machine,()->{machine.currentRecipe=recipe;machine.progress=1;});
            h.assertTrue(amount(host)==500,"Recipe first acquired during a real tick includes its first progress");
            WorkTimeAcceleration.tick(machine,()->{
                machine.currentRecipe=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("minecraft:gold_ingot_from_smelting_gold_ore")).orElseThrow();
                machine.progress=100;
            });
            h.assertTrue(amount(host)==500,"Switching recipe cannot turn a different job's progress into time");
            machine.currentRecipe=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("minecraft:gold_ingot_from_gold_block")).orElseThrow();
            machine.progress=0;
            WorkTimeAcceleration.tick(machine,()->machine.progress++);
            h.assertTrue(amount(host)==500,"Untimed crafting recipe never uses arbitrary machine progress as work duration");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void arbitraryModContractExactCompletionInheritanceAndIdle(GameTestHelper h) {
        var p=new BlockPos(6,1,1);h.setBlock(p,net.minecraft.world.level.block.Blocks.CHEST);var host=collector(h,p,false);
        var machine=new InheritedContractMachine(h.absolutePos(p));machine.setLevel(h.getLevel());
        var json=com.google.gson.JsonParser.parseString("{\"progress\":\"progress\",\"total\":\"total\",\"completed\":\"completed\",\"identity\":\"recipe\",\"active\":\"active\",\"base_ticks\":100}").getAsJsonObject();
        var observer=WorkTimeProfiles.parse(json);WorkProgressObservers.register(ContractMachine.class.getName(),observer);
        h.runAtTickTime(80,()->{
            for(int i=0;i<3;i++) {
                var before=WorkProgressObservers.before(machine);machine.progress++;
                if(machine.progress==3){machine.progress=0;machine.completed++;machine.active=false;machine.recipe="";}
                WorkProgressObservers.after(machine,before);
            }
            h.assertTrue(amount(host)==50_000,"Data-driven arbitrary subclass exact 100 base ticks across three fractional steps incl reset");
            h.assertTrue(WorkProgressObservers.before(machine)==null,"Inactive contract returns no speculative work");
            machine.active=true;machine.recipe="second";
            var sample=WorkProgressObservers.before(machine);machine.recipe="third";machine.progress=2;WorkProgressObservers.after(machine,sample);
            h.assertTrue(amount(host)==50_000,"Recipe replacement not counted as progress");
            boolean rejected=false;json.remove("completed");try{WorkTimeProfiles.parse(json);}catch(IllegalArgumentException expected){rejected=true;}
            h.assertTrue(rejected,"Ambiguous reset-based profiles require actual successful completion counter");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void aeAssemblerRealGridWork(GameTestHelper h) {
        var p=new BlockPos(4,1,1);h.setBlock(p,AEBlocks.MOLECULAR_ASSEMBLER.block());h.setBlock(3,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var host=collector(h,p,false);var machine=(MolecularAssemblerBlockEntity)h.getBlockEntity(p);
        h.runAtTickTime(80,()->{
            h.assertTrue(machine.pushPattern(pattern(h),inputs(),Direction.UP),"Actual AE pattern accepted");
            h.runAfterDelay(16,()->{
                h.assertTrue(machine.getInternalInventory().getStackInSlot(9).is(Items.GOLD_INGOT),"Actual grid scheduler completed recipe");
                h.assertTrue(amount(host)==0,"Actual AE molecular assembly produces no collected time");
                WorkTimeCollection.progressed(machine,100);
                WorkTimeCollection.progressedMilliBuckets(machine,50_000);
                h.assertTrue(amount(host)==0,"Both whole-tick and fractional reports cannot bypass exclusion");
                h.assertTrue(WorkProgressObservers.before(machine)==null,"Optional observer cannot bypass assembly exclusion");
                VectorTransfer.pull(host,host.vectorConnections().ports().getFirst(),0,VectorResourceMode.BOTH);
                long gold=0;
                for(int i=0;i<9;i++)if(AEItemKey.of(Items.GOLD_INGOT).equals(host.getReturnInventory().getKey(i)))gold+=host.getReturnInventory().getAmount(i);
                h.assertTrue(gold==9,"Time-and-items mode still extracts actual assembler products");
                h.assertTrue(amount(host)==0,"Ordinary product extraction does not collect time");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void aeAssemblerRealGridAcceleration(GameTestHelper h) {
        var p=new BlockPos(4,1,1);h.setBlock(p,AEBlocks.MOLECULAR_ASSEMBLER.block());var host=collector(h,p,true);
        var machine=(MolecularAssemblerBlockEntity)h.getBlockEntity(p);
        h.runAtTickTime(80,()->{
            h.assertTrue(machine.pushPattern(pattern(h),inputs(),Direction.UP),"Actual AE pattern accepted");
            h.runAfterDelay(1,()->{
                h.assertTrue(machine.getInternalInventory().getStackInSlot(9).isEmpty(),"AE molecular assembler is not vector-time accelerated");
                h.assertTrue(amount(host)==0,"AE assembler acceleration exclusion does not consume time");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void extendedAssemblerParallelGridWork(GameTestHelper h) {
        var p=new BlockPos(4,1,1);set(h,p,"extendedae:ex_molecular_assembler");h.setBlock(3,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var machine=(com.glodblock.github.extendedae.common.tileentities.TileExMolecularAssembler)h.getBlockEntity(p);var host=collector(h,p,false);
        h.runAtTickTime(80,()->{
            h.assertTrue(machine.pushPattern(pattern(h),inputs(),Direction.UP),"EAE thread one accepted");
            h.assertTrue(machine.pushPattern(pattern(h),inputs(),Direction.UP),"EAE thread two accepted");
            h.runAfterDelay(15,()->{
                h.assertTrue(machine.getCraftInventory(0).getStackInSlot(9).is(Items.GOLD_INGOT),"EAE real output");
                h.assertTrue(amount(host)==0,"Two actual EAE assembly threads produce no collected time");h.succeed();
            });
        });
    }
}
