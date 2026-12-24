package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.List;
import java.util.Map;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.features.GridLinkables;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.ImmediateExecution;
import org.ae2ts.ae2ts.crafting.ImmediateExecutionBridge;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ImmediateExecutionGameTests {
    @GameTest(template="empty",timeoutTicks=260,batch="instant_ordered_processing_cycle")
    public static void orderedProcessingCycleCompletesAndReturnsSeed(GameTestHelper h) {
        orderedProcessing(h,false);
    }
    @GameTest(template="empty",timeoutTicks=260,batch="instant_ordered_processing_reload")
    public static void orderedProcessingPauseAndReload(GameTestHelper h) {
        orderedProcessing(h,true);
    }
    private static void orderedProcessing(GameTestHelper h,boolean reload) {
        setup(h,f->{
            h.setBlock(4,1,1,org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get());
            var recipes=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());
            var inputs=List.of(Items.PRISMARINE_SHARD,Items.PRISMARINE_CRYSTALS,Items.PRISMARINE_CRYSTALS);
            var outputs=List.of(new ItemStack(Items.PRISMARINE_CRYSTALS,2),new ItemStack(Items.PRISMARINE_SHARD),new ItemStack(Items.SEA_LANTERN));
            var patterns=new java.util.ArrayList<IPatternDetails>();
            for(int i=0;i<3;i++) {
                var id=net.minecraft.resources.ResourceLocation.parse("ae2ts:instant_ordered_processing_"+i);
                recipes.removeIf(r->r.id().equals(id));
                recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(id,new org.ae2ts.ae2ts.machine.BatchRecipe("injector",
                        List.of(new org.ae2ts.ae2ts.machine.BatchRecipe.Input(net.minecraft.world.item.crafting.Ingredient.of(inputs.get(i)),1)),outputs.get(i),32000,0,0)));
                patterns.add(PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                        List.of(new GenericStack(AEItemKey.of(inputs.get(i)),1)),List.of(new GenericStack(AEItemKey.of(outputs.get(i)),outputs.get(i).getCount()))),h.getLevel()));
            }
            h.getLevel().getRecipeManager().replaceRecipes(recipes);
            var tasks=new java.util.LinkedHashMap<IPatternDetails,ExactCount>();for(var p:patterns)tasks.put(p,ExactCount.of(1000));
            submitOrdered(h,f,AEItemKey.of(Items.SEA_LANTERN),1000,Map.of(AEItemKey.of(Items.PRISMARINE_SHARD),ExactCount.ONE),tasks,
                    List.of(ExactSchedule.repeat(patterns.stream().map(p->ExactSchedule.step(p,ExactCount.ONE)).toList(),ExactCount.of(1000))));
            // Start real work before clicking, so the first in-flight seed must be collected as well.
            ExactCpuJob.get(f.cpu).dispatch(f.cpu.craftingLogic,1);
            h.assertTrue(!ExactCpuJob.get(f.cpu).waiting.isEmpty(),"First witnessed operation is physically in flight");
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            if(reload) {
                f.cpu.craftingLogic.setJobSuspended(true);
                var before=ExactCpuJob.get(f.cpu).revision;
                ImmediateExecution.tick(f.cpu.craftingLogic);
                h.assertTrue(ExactCpuJob.get(f.cpu).revision==before,"Pause prevents ordered settlement");
                var tag=new net.minecraft.nbt.CompoundTag();f.cpu.craftingLogic.writeToNBT(tag,h.getLevel().registryAccess());
                var id=f.cpu.craftingLogic.getLastLink().getCraftingID();
                f.cpu.craftingLogic.readFromNBT(tag,h.getLevel().registryAccess());
                h.assertTrue(f.cpu.craftingLogic.isJobSuspended()&&f.cpu.craftingLogic.getLastLink().getCraftingID().equals(id),"Reload preserves pause and order UUID");
                // The in-flight chamber can finish normally after reload; its seed is not synthesized.
                h.runAfterDelay(3,()->{
                    h.assertTrue(f.storage.get(AEItemKey.of(Items.SEA_LANTERN))==0,"Suspended cyclic job has not advanced");
                    var machine=(org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
                    h.assertTrue(!machine.inventory().getStackInSlot(0).isEmpty(),"In-flight inputs remain physical across CPU reload");
                    f.cpu.craftingLogic.setJobSuspended(false);
                });
            }
            h.runAfterDelay(35,()->{
                h.assertFalse(f.cpu.isBusy(),"One click must accelerate the entire ordered processing loop");
                h.assertTrue(f.storage.get(AEItemKey.of(Items.SEA_LANTERN))==1000&&f.storage.get(AEItemKey.of(Items.PRISMARINE_SHARD))==1
                        &&f.storage.get(AEItemKey.of(Items.PRISMARINE_CRYSTALS))==0,"Final product and reusable seed conserved");
                finish(h,f);
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=1500,batch="instant_ordered_template_cycle")
    public static void orderedTemplateDuplicationUsesRealAssembler(GameTestHelper h) {
        setup(h,f->{
            h.setBlock(4,1,1,AEBlocks.MOLECULAR_ASSEMBLER.block());
            var slots=new ItemStack[9];java.util.Arrays.fill(slots,new ItemStack(Items.DIAMOND));
            slots[1]=new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);slots[4]=new ItemStack(Items.NETHERRACK);
            @SuppressWarnings("unchecked") var recipe=(net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>)(Object)
                    h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("minecraft:netherite_upgrade_smithing_template")).orElseThrow();
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeCraftingPattern(recipe,slots,
                    new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE,2),false,false),h.getLevel());
            h.runAfterDelay(30,()->{
                var node=((appeng.api.networking.security.IActionHost)h.getBlockEntity(new BlockPos(4,1,1))).getActionableNode();
                if(node.getGrid()!=f.provider.getGrid())GridHelper.createConnection(node,f.provider.getActionableNode());
                var key=AEItemKey.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
                submitOrdered(h,f,key,1100,Map.of(key,ExactCount.ONE,AEItemKey.of(Items.DIAMOND),ExactCount.of(7700),
                        AEItemKey.of(Items.NETHERRACK),ExactCount.of(1100)),Map.of(pattern,ExactCount.of(1100)),
                        List.of(ExactSchedule.step(pattern,ExactCount.of(1100))));
                ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
                h.succeedWhen(()->{
                    h.assertFalse(f.cpu.isBusy(),"Self-consuming workbench loop must finish after one click");
                    h.assertTrue(f.storage.get(key)==1101&&f.storage.get(AEItemKey.of(Items.DIAMOND))==0
                            &&f.storage.get(AEItemKey.of(Items.NETHERRACK))==0,"1100 real crafts preserve the extra seed and consume exactly 7700 diamonds");
                    h.assertTrue(((appeng.blockentity.crafting.MolecularAssemblerBlockEntity)h.getBlockEntity(new BlockPos(4,1,1))).getInternalInventory().isEmpty(),
                            "Actual assembler contains no leftover inputs or duplicate output");finish(h,f);
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_video_certus_cycle")
    public static void actualReactionCertusLoopUsesPlannerWitness(GameTestHelper h) {
        var blocks=net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var id=net.minecraft.resources.ResourceLocation.parse("advanced_ae:reaction_chamber");
        if(!blocks.containsKey(id)){h.succeed();return;}
        setup(h,f->{
            h.setBlock(4,1,1,org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get());
            h.setBlock(3,1,2,blocks.get(id));
            h.runAfterDelay(30,()->{
                var node=((appeng.api.networking.security.IActionHost)h.getBlockEntity(new BlockPos(3,1,2))).getActionableNode();
                if(node.getGrid()!=f.provider.getGrid())GridHelper.createConnection(node,f.provider.getActionableNode());
                var crystal=AEItemKey.of(AEItems.CERTUS_QUARTZ_CRYSTAL);var charged=AEItemKey.of(AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED);
                var dust=AEItemKey.of(AEItems.CERTUS_QUARTZ_DUST);var water=AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
                var recipes=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(h.getLevel().getRecipeManager().getRecipes());
                recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("ae2ts:instant_certus_grind"),
                        new org.ae2ts.ae2ts.machine.BatchRecipe("injector",List.of(new org.ae2ts.ae2ts.machine.BatchRecipe.Input(
                                net.minecraft.world.item.crafting.Ingredient.of(AEItems.CERTUS_QUARTZ_CRYSTAL),1)),AEItems.CERTUS_QUARTZ_DUST.stack(),32000,0,0)));
                h.getLevel().getRecipeManager().replaceRecipes(recipes);
                var grind=pattern(h,AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(),AEItems.CERTUS_QUARTZ_DUST.asItem());
                var charge=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(crystal,64),new GenericStack(water,1000)),List.of(new GenericStack(charged,64))),h.getLevel());
                var grow=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(charged,16),new GenericStack(dust,16),new GenericStack(water,500)),List.of(new GenericStack(crystal,64))),h.getLevel());
                var patterns=List.of(grind,charge,grow);var initial=Map.<AEKey,Long>of(crystal,569L,dust,199L,water,18000L);
                var plan=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
                    public long available(AEKey k){return initial.getOrDefault(k,0L);}
                    public List<IPatternDetails> patterns(AEKey k){return patterns.stream().filter(p->p.getPrimaryOutput().what().equals(k)).toList();}
                    public boolean canEmit(AEKey k){return false;}
                    public net.minecraft.world.level.Level level(){return h.getLevel();}
                },true).plan(crystal,ExactCount.of(1000));
                h.assertTrue(!plan.simulation()&&!plan.schedule().isEmpty(),"Video stock yields an actual planned cyclic witness");
                initial.forEach(f.storage::set);
                for(int i=0;i<patterns.size();i++)f.provider.getLogic().getPatternInv().setItemDirect(i,patterns.get(i).getDefinition().toStack());
                f.provider.getLogic().updatePatterns();
                h.assertTrue(ExactCpuJob.submit(f.cpu,f.cpu.getGrid(),plan,IActionSource.empty()).successful(),"Actual certus cyclic plan admitted");
                f.cpu=f.array.craftingCpu().tasks().getLast().cluster;
                var expected=new KeyCounter();initial.forEach(expected::set);
                for(var task:plan.tasks().entrySet()) {
                    long count=task.getValue().asLong().orElseThrow();
                    for(var in:task.getKey().getInputs()){var s=in.getPossibleInputs()[0];expected.remove(s.what(),s.amount()*in.getMultiplier()*count);}
                    for(var out:task.getKey().getOutputs())expected.add(out.what(),out.amount()*count);
                }
                ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
                h.runAfterDelay(35,()->{
                    h.assertFalse(f.cpu.isBusy(),"Video certus loop completes after one request");
                    for(var key:List.of(crystal,charged,dust,water))h.assertTrue(f.storage.get(key)==expected.get(key),"Real certus material conservation: "+key+" expected="+expected.get(key)+" actual="+f.storage.get(key));
                    h.assertTrue(f.storage.get(crystal)>=1000,"Final crystals delivered");finish(h,f);
                });
            });
        });
    }

    private static void submitOrdered(GameTestHelper h,Fixture f,AEKey output,long amount,Map<AEKey,ExactCount> used,
            Map<IPatternDetails,ExactCount> tasks,List<ExactSchedule.Part> witness) {
        int slot=0;for(var p:tasks.keySet())f.provider.getLogic().getPatternInv().setItemDirect(slot++,p.getDefinition().toStack());
        f.provider.getLogic().updatePatterns();used.forEach((k,n)->f.storage.add(k,n.asLong().orElseThrow()));
        var plan=new ExactCraftingPlan(output,ExactCount.of(amount),ExactCount.of(64),used,Map.of(),Map.of(),tasks,Map.of(),false,Map.of(),java.util.Set.of(),witness);
        h.assertTrue(ExactCpuJob.submit(f.cpu,f.cpu.getGrid(),plan,IActionSource.empty()).successful(),"Ordered cycle submitted to real four-unit array");
        f.cpu=f.array.craftingCpu().tasks().getLast().cluster;
    }
    private static final class Fixture {
        CraftingCPUCluster cpu;
        final CraftingService service;final KeyCounter storage;
        final PatternProviderBlockEntity provider;final InscriberBlockEntity inscriber;
        final net.minecraft.server.level.ServerPlayer player;final boolean[] full;
        final org.ae2ts.ae2ts.block.AccessPortBlockEntity array;
        Fixture(CraftingCPUCluster cpu,CraftingService service,KeyCounter storage,PatternProviderBlockEntity provider,
                InscriberBlockEntity inscriber,net.minecraft.server.level.ServerPlayer player,boolean[] full,
                org.ae2ts.ae2ts.block.AccessPortBlockEntity array) {
            this.cpu=cpu;this.service=service;this.storage=storage;this.provider=provider;this.inscriber=inscriber;
            this.player=player;this.full=full;this.array=array;
        }
    }

    private static void setup(GameTestHelper h, java.util.function.Consumer<Fixture> test) {
        setup(h, false, test);
    }

    private static void setup(GameTestHelper h, boolean quantum, java.util.function.Consumer<Fixture> test) {
        setup(h, quantum, false, test);
    }

    private static final List<BlockPos> WIRELESS_TARGETS=List.of(new BlockPos(4,1,1),new BlockPos(4,1,2),
            new BlockPos(4,1,3),new BlockPos(4,2,0),new BlockPos(4,2,1),new BlockPos(4,2,2),new BlockPos(4,2,3),new BlockPos(4,3,1));

    private static void setup(GameTestHelper h, boolean quantum, boolean wireless, java.util.function.Consumer<Fixture> test) {
        setup(h, quantum, wireless, false, test);
    }

    private static void setup(GameTestHelper h, boolean quantum, boolean wireless, boolean conjugate,
            java.util.function.Consumer<Fixture> test) {
        // All positive engine regressions now run on an actual eligible array task.
        var array=EulerTimeArrayGameTests.build(h);
        var unitCells=org.ae2ts.ae2ts.block.TimeCubeUnitControl.cells(array.getBlockPos());
        for(int i=0;i<4;i++)h.getLevel().setBlock(unitCells.get(i),org.ae2ts.ae2ts.block.AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
        var connected=new boolean[1];h.runAtTickTime(20,()->{
            if(connected[0])return;connected[0]=true;
            var energy=GridHelper.getNodeHost(h.getLevel(),h.absolutePos(new BlockPos(1,1,1))).getGridNode(Direction.EAST);
            if(array.mainNode().getGrid()!=energy.getGrid())GridHelper.createConnection(array.mainNode().getNode(),energy);
        });
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 1, 1, AEBlocks.WIRELESS_ACCESS_POINT.block());
        h.setBlock(3, 1, 1, AEBlocks.PATTERN_PROVIDER.block());
        h.setBlock(4, 1, 1, AEBlocks.INSCRIBER.block());
        if (conjugate) {
            h.setBlock(3, 1, 1, org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.BLOCK.get());
            h.setBlock(4, 1, 1, Blocks.AIR);
            h.setBlock(4, 1, 3, AEBlocks.INSCRIBER.block());
            h.setBlock(4, 1, 4, AEBlocks.INSCRIBER.block());
        }
        if(wireless) {
            h.setBlock(3,1,1,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("ae2lt:extended_overloaded_pattern_provider")));
            var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("extendedae:crystal_assembler"));
            for(var pos:WIRELESS_TARGETS) h.setBlock(pos,block);
        }
        if (quantum) h.setBlock(1, 1, 2, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                net.minecraft.resources.ResourceLocation.parse("advanced_ae:quantum_storage_128")));
        h.runAtTickTime(5, () -> {
            var energy = GridHelper.getNodeHost(h.getLevel(), h.absolutePos(new BlockPos(1,1,1))).getGridNode(Direction.EAST);
            for (var pos : List.of(new BlockPos(2,1,1),new BlockPos(3,1,1),new BlockPos(4,1,1))) {
                if (conjugate && pos.equals(new BlockPos(4, 1, 1))) continue;
                var host = (appeng.api.networking.security.IActionHost) h.getBlockEntity(pos);
                var node = host.getActionableNode();
                if (node.getGrid() != energy.getGrid()) GridHelper.createConnection(energy,node);
            }
            if (conjugate) for (var pos : List.of(new BlockPos(4, 1, 3), new BlockPos(4, 1, 4))) {
                var host = (appeng.api.networking.security.IActionHost) h.getBlockEntity(pos);
                if (host.getActionableNode().getGrid() != energy.getGrid()) GridHelper.createConnection(energy, host.getActionableNode());
            }
            if (quantum) {
                var anchor = (appeng.api.networking.security.IActionHost) h.getBlockEntity(new BlockPos(1,1,2));
                if (anchor.getActionableNode().getGrid() != energy.getGrid()) GridHelper.createConnection(energy,anchor.getActionableNode());
            }
            if(wireless) {
                for(var pos:WIRELESS_TARGETS) {
                    var machine=(appeng.api.networking.security.IActionHost)h.getBlockEntity(pos);
                    if(machine.getActionableNode().getGrid()!=energy.getGrid())GridHelper.createConnection(energy,machine.getActionableNode());
                }
                org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.wireless(h.getBlockEntity(new BlockPos(3,1,1)),
                        WIRELESS_TARGETS.stream().map(pos -> h.<net.minecraft.world.level.block.entity.BlockEntity>getBlockEntity(pos)).toList());
            }
        });
        h.runAtTickTime(100, () -> {
            var ap = (WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2,1,1));
            var player = GameTestPlayers.create(h);
            var implant = new ItemStack(Ae2ts.BRAIN_INTERFACE.get());
            GridLinkables.get(implant.getItem()).link(implant,GlobalPos.of(h.getLevel().dimension(),ap.getBlockPos()));
            BrainInterfaceManager.install(player,implant);
            var service = (CraftingService) ap.getGrid().getCraftingService();
            array.refreshCubeAnimation();array.craftingCpu().refresh();
            var cpu = array.craftingCpu().cluster;
            var stored = new KeyCounter();
            var full = new boolean[1];
            MEStorage storage = new MEStorage() {
                @Override public Component getDescription() { return Component.literal("Immediate test storage"); }
                @Override public long insert(AEKey key,long amount,Actionable action,IActionSource source) {
                    if(full[0]) return 0;
                    if (action == Actionable.MODULATE) stored.add(key,amount);
                    return amount;
                }
                @Override public long extract(AEKey key,long amount,Actionable action,IActionSource source) {
                    long taken = Math.min(amount,stored.get(key));
                    if (action == Actionable.MODULATE) stored.remove(key,taken);
                    return taken;
                }
                @Override public void getAvailableStacks(KeyCounter counter) { counter.addAll(stored); }
            };
            ap.getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(storage));
            test.accept(new Fixture(cpu,service,stored,(PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(3,1,1)),
                    conjugate ? (InscriberBlockEntity) h.getBlockEntity(new BlockPos(4,1,3))
                            : h.getBlockEntity(new BlockPos(4,1,1)) instanceof InscriberBlockEntity inscriber?inscriber:null,player,full,array));
        });
    }

    private static IPatternDetails pattern(GameTestHelper h, Item input, Item output) {
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(input),1)), List.of(new GenericStack(AEItemKey.of(output),1))), h.getLevel());
    }

    @GameTest(template = "empty", timeoutTicks = 260,batch="instant_twoConjugateProvidersKeepCraftingAndProcessingSeparateDuringImmediate")
    public static void twoConjugateProvidersKeepCraftingAndProcessingSeparateDuringImmediate(GameTestHelper h) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var assemblerId = net.minecraft.resources.ResourceLocation.parse("extendedae:ex_molecular_assembler");
        var crystalId = net.minecraft.resources.ResourceLocation.parse("extendedae:crystal_assembler");
        if (!registry.containsKey(assemblerId) || !registry.containsKey(crystalId)) { h.succeed(); return; }
        setup(h, false, false, true, f -> {
            h.setBlock(4, 1, 1, registry.get(assemblerId));
            h.setBlock(3, 1, 3, org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
            h.setBlock(4, 1, 2, registry.get(crystalId));
            // Set up after onReady has created all three new grid nodes.
            h.runAfterDelay(5, () -> {
                var energy = f.provider.getActionableNode();
                for (var pos : List.of(new BlockPos(4,1,1), new BlockPos(3,1,3), new BlockPos(4,1,2))) {
                    var node = ((appeng.api.networking.security.IActionHost) h.getBlockEntity(pos)).getActionableNode();
                    if (node.getGrid() != energy.getGrid()) GridHelper.createConnection(energy, node);
                }
            });
            h.runAfterDelay(40, () -> {
                var assembler = h.getBlockEntity(new BlockPos(4,1,1));
                var crystal = h.getBlockEntity(new BlockPos(4,1,2));
                var craftingLogic = (org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic) f.provider.getLogic();
                var processingLogic = (org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic)
                        ((PatternProviderBlockEntity) h.getBlockEntity(new BlockPos(3,1,3))).getLogic();
                craftingLogic.getMachineMarker().setItemDirect(0, new ItemStack(registry.get(assemblerId)));
                processingLogic.getMachineMarker().setItemDirect(0, new ItemStack(registry.get(crystalId)));
                craftingLogic.setNetworkBridge(true); processingLogic.setNetworkBridge(true);
                var holder = h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("ae2ts:time_injector")).orElseThrow();
                @SuppressWarnings("unchecked") var recipe = (net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>) (Object) holder;
                var grid = new ItemStack[]{new ItemStack(Items.IRON_INGOT), ModItem.Time_Crystal.toStack(), new ItemStack(Items.IRON_INGOT),
                        ModItem.TIME_PROCESSOR.toStack(), AEBlocks.CHARGER.stack(), ModItem.TIME_PROCESSOR.toStack(),
                        new ItemStack(Items.IRON_INGOT), ModItem.Time_Crystal.toStack(), new ItemStack(Items.IRON_INGOT)};
                var encoded = PatternDetailsHelper.encodeCraftingPattern(recipe, grid,
                        org.ae2ts.ae2ts.injector.TimeInjectorRegistration.ITEM.toStack(), false, false);
                var crafting = PatternDetailsHelper.decodePattern(encoded, h.getLevel());
                var processingEncoded = PatternDetailsHelper.encodeProcessingPattern(List.of(
                        new GenericStack(AEItemKey.of(ModItem.TIME_INFUSED_CIRCUIT.get()),4),
                        new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),
                        new GenericStack(AEItemKey.of(Items.REDSTONE),4)),
                        List.of(new GenericStack(AEItemKey.of(ModItem.TIME_PROCESSOR.get()),4)));
                var processing = PatternDetailsHelper.decodePattern(processingEncoded,h.getLevel());
                craftingLogic.getPatternInv().setItemDirect(0,encoded); craftingLogic.updatePatterns();
                processingLogic.getPatternInv().setItemDirect(71,processingEncoded); processingLogic.updatePatterns();
                var materials = new KeyCounter();
                materials.add(AEItemKey.of(Items.IRON_INGOT),4000); materials.add(AEItemKey.of(ModItem.Time_Crystal),2000);
                materials.add(AEItemKey.of(AEBlocks.CHARGER),1000); materials.add(AEItemKey.of(ModItem.TIME_PROCESSOR.get()),8);
                materials.add(AEItemKey.of(ModItem.TIME_INFUSED_CIRCUIT.get()),1992);
                materials.add(AEItemKey.of(AEItems.SILICON_PRINT),1992); materials.add(AEItemKey.of(Items.REDSTONE),1992);
                submit(h,f,Map.of(crafting,1000L,processing,498L),materials,
                        org.ae2ts.ae2ts.injector.TimeInjectorRegistration.ITEM.get(),1000);
                h.assertTrue(f.cpu.craftingLogic.executeCrafting(4,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel()) > 0,
                        "Both marked providers dispatch through the real CPU before the click");
                h.assertTrue(!org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(assembler).isEmpty(),
                        "The extended molecular assembler is processing a crafting recipe");
                h.assertTrue(!org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(crystal).isEmpty(),
                        "The crystal assembler is processing the processor recipe");
                ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
                ImmediateExecution.start(f.cpu.craftingLogic,List.of(AEItemKey.of(ModItem.TIME_PROCESSOR.get()),
                        AEItemKey.of(org.ae2ts.ae2ts.injector.TimeInjectorRegistration.ITEM.get())));
                ImmediateExecution.tick(f.cpu.craftingLogic);
                h.runAfterDelay(35, () -> {
                    var crystalContents = org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(crystal);
                    h.assertTrue(crystalContents.get(AEItemKey.of(Items.IRON_INGOT)) == 0
                                    && crystalContents.get(AEItemKey.of(ModItem.Time_Crystal)) == 0
                                    && crystalContents.get(AEItemKey.of(AEBlocks.CHARGER)) == 0,
                            "Immediate execution must never send workbench ingredients into the crystal assembler");
                    h.assertFalse(f.cpu.isBusy(), "A single click completes both the processor and crafting steps without leftovers");
                    h.assertTrue(f.storage.get(AEItemKey.of(org.ae2ts.ae2ts.injector.TimeInjectorRegistration.ITEM.get())) == 1000,
                            "The dependent two-provider job produces exactly one thousand machines");
                    h.assertTrue(crystalContents.isEmpty()
                                    && org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(assembler).isEmpty()
                                    && !processingLogic.isBusy() && !craftingLogic.isBusy(),
                            "Neither machine nor provider retains ingredients or duplicate output");
                    finish(h,f);
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 360,batch="instant_conjugateBridgeFinishesRealCpuJobWithoutImportBuses")
    public static void conjugateBridgeFinishesRealCpuJobWithoutImportBuses(GameTestHelper h) {
        setup(h, false, false, true, f -> {
            var logic = (org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic) f.provider.getLogic();
            logic.getMachineMarker().setItemDirect(0, AEBlocks.INSCRIBER.stack());
            logic.setNetworkBridge(true);
            var output = AEItems.ENGINEERING_PROCESSOR_PRINT.asItem();
            var pattern = pattern(h, Items.DIAMOND, output);
            logic.getPatternInv().setItemDirect(0, pattern.getDefinition().toStack());
            for (var pos : List.of(new BlockPos(4, 1, 3), new BlockPos(4, 1, 4))) {
                var machine = (InscriberBlockEntity) h.getBlockEntity(pos);
                machine.getInternalInventory().setItemDirect(0, AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
                for (int i = 0; i < 4; i++) machine.getUpgrades().addItems(AEItems.SPEED_CARD.stack());
            }
            var materials = new KeyCounter(); materials.add(AEItemKey.of(Items.DIAMOND), 4);
            submit(h, f, Map.of(pattern, 4L), materials, output, 4);
            f.cpu.craftingLogic.executeCrafting(4, f.service, f.cpu.getGrid().getEnergyService(), h.getLevel());
            h.runAfterDelay(150, () -> {
                h.assertFalse(f.cpu.isBusy(), "Real CPU completes naturally after remote machine products return");
                h.assertTrue(f.storage.get(AEItemKey.of(output)) == 4, "Exactly four crafted products reach ME storage without import buses or immediate execution");
                finish(h, f);
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 240,batch="instant_conjugateRemoteOwnedInputsFinishWithoutLeftovers")
    public static void conjugateRemoteOwnedInputsFinishWithoutLeftovers(GameTestHelper h) {
        conjugateRemoteFinish(h, false);
    }

    @GameTest(template = "empty", timeoutTicks = 240,batch="instant_conjugateModeSwitchKeepsEarlierRemoteWorkAttributable")
    public static void conjugateModeSwitchKeepsEarlierRemoteWorkAttributable(GameTestHelper h) {
        conjugateRemoteFinish(h, true);
    }

    private static void conjugateRemoteFinish(GameTestHelper h, boolean switchToNormal) {
        setup(h, false, false, true, f -> {
            var logic = (org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic) f.provider.getLogic();
            logic.getMachineMarker().setItemDirect(0, AEBlocks.INSCRIBER.stack());
            logic.setNetworkBridge(true);
            var output = AEItems.ENGINEERING_PROCESSOR_PRINT.asItem();
            var pattern = pattern(h, Items.DIAMOND, output);
            logic.getPatternInv().setItemDirect(0, pattern.getDefinition().toStack()); logic.updatePatterns();
            var machines = List.of((InscriberBlockEntity) h.getBlockEntity(new BlockPos(4, 1, 3)),
                    (InscriberBlockEntity) h.getBlockEntity(new BlockPos(4, 1, 4)));
            for (var machine : machines) machine.getInternalInventory().setItemDirect(0, AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            var materials = new KeyCounter(); materials.add(AEItemKey.of(Items.DIAMOND), 10);
            submit(h, f, Map.of(pattern, 10L), materials, output, 10);
            int dispatched = f.cpu.craftingLogic.executeCrafting(1, f.service, f.cpu.getGrid().getEnergyService(), h.getLevel());
            dispatched += f.cpu.craftingLogic.executeCrafting(1, f.service, f.cpu.getGrid().getEnergyService(), h.getLevel());
            h.startSequence().thenWaitUntil(()->{
            h.assertTrue(f.cpu.craftingLogic.getWaitingFor(AEItemKey.of(output))>=2,
                    "The real CPU dispatches two operations through the remote provider across time slices");
            }).thenExecute(()->{
            for (var machine : machines) h.assertTrue(machine.getInternalInventory().getStackInSlot(2).getCount() >= 1,
                    "Both distant inscribers contain their own operation before clicking");
            if (switchToNormal) {
                logic.setNetworkBridge(false);
                h.setBlock(4, 1, 1, AEBlocks.INSCRIBER.block());
                ((InscriberBlockEntity) h.getBlockEntity(new BlockPos(4, 1, 1))).getInternalInventory().setItemDirect(0,
                        AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            }
            ((ImmediateExecutionBridge) f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertFalse(f.cpu.isBusy(), "Immediate execution discovers and settles remote owned work");
            h.assertTrue(f.storage.get(AEItemKey.of(output)) == 10 && !logic.isBusy(), "Exactly ten products enter storage");
            for (var machine : machines) h.assertTrue(machine.getInternalInventory().getStackInSlot(2).isEmpty()
                    && machine.getInternalInventory().getStackInSlot(0).is(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()),
                    "Owned remote ingredients disappear while reusable templates remain installed");
            }).thenIdle(25).thenExecute(() -> {
                h.assertTrue(f.storage.get(AEItemKey.of(output)) == 10, "No delayed remote output is duplicated");
                finish(h, f);
            });
        });
    }
    private static void submit(GameTestHelper h, Fixture f, Map<IPatternDetails,Long> patterns,
            KeyCounter materials, Item output,long count) {
        f.storage.addAll(materials);
        var plan = new CraftingPlan(new GenericStack(AEItemKey.of(output),count),64,false,false,
                materials,new KeyCounter(),new KeyCounter(),patterns);
        var result=f.service.submitJob(plan,null,f.cpu,false,IActionSource.empty());
        h.assertTrue(result.successful(),"Submit real AE crafting plan: "+result.errorCode());
        f.cpu=f.array.craftingCpu().tasks().getLast().cluster;
    }
    private static void finish(GameTestHelper h,Fixture f) {
        BrainInterfaceManager.uninstall(f.player);
        h.getLevel().getServer().getPlayerList().remove(f.player);
        h.succeed();
    }

    private static List<Long> completionSoundTicks(GameTestHelper h, Fixture f) {
        var ticks = new java.util.ArrayList<Long>();
        f.player.connection.getConnection().channel().pipeline().addLast(new io.netty.channel.ChannelOutboundHandlerAdapter() {
            @Override public void write(io.netty.channel.ChannelHandlerContext context,Object message,io.netty.channel.ChannelPromise promise)
                    throws Exception {
                if (message instanceof net.minecraft.network.protocol.game.ClientboundSoundPacket packet
                        && packet.getSound().value() == net.minecraft.sounds.SoundEvents.UI_TOAST_IN
                        && packet.getSource() == net.minecraft.sounds.SoundSource.MASTER) ticks.add(h.getLevel().getGameTime());
                super.write(context,message,promise);
            }
        });
        return ticks;
    }

    @GameTest(template="empty",timeoutTicks=280,batch="instant_clickOrderAndFairRotationRemainStableUnderRepeatedRequests")
    public static void clickOrderAndFairRotationRemainStableUnderRepeatedRequests(GameTestHelper h) {
        setup(h,f->{
            var sounds=completionSoundTicks(h,f);
            h.setBlock(4,1,1,org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get());
            h.setBlock(3,1,2,AEBlocks.INSCRIBER.block());
            ((InscriberBlockEntity)h.getBlockEntity(new BlockPos(3,1,2))).getInternalInventory()
                    .setItemDirect(0,AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            var first=pattern(h,Items.DIAMOND,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem());
            var second=pattern(h,ModItem.FIXED_TIME_CIRCUIT.get(),ModItem.TIME_INFUSED_CIRCUIT.get());
            var third=pattern(h,Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get(),Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get());
            var order=List.of(AEItemKey.of(ModItem.TIME_INFUSED_CIRCUIT.get()),AEItemKey.of(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get()),
                    AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT));
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),10000);
            materials.add(AEItemKey.of(ModItem.FIXED_TIME_CIRCUIT.get()),10000);materials.add(AEItemKey.of(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get()),10000);
            for(int i=0;i<3;i++) f.provider.getLogic().getPatternInv().setItemDirect(i,List.of(first,second,third).get(i).getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            var last=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                    order.stream().map(key->new GenericStack(key,10000)).toList(),List.of(new GenericStack(AEItemKey.of(AEItems.SPEED_CARD),1))),h.getLevel());
            submit(h,f,Map.of(first,10000L,second,10000L,third,10000L,last,1L),materials,AEItems.SPEED_CARD.asItem(),1);
            var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,97,f.player.getInventory(),f.provider);
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.select(menu,f.cpu);f.player.containerMenu=menu;
            var request=new org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow(97,-1,new java.util.ArrayList<AEKey>(order));
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try {
                org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow.CODEC.encode(buffer,request);
                h.assertTrue(org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow.CODEC.decode(buffer).equals(request),"The single request preserves the complete click-time display order");
            } finally {buffer.release();}
            org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.handle(f.player,request);
            long start=h.getLevel().getGameTime();
            h.assertTrue(f.cpu.craftingLogic.getStored(order.getFirst())==10000,
                    "The first available product follows the requested display order");
            java.util.List<Long> completedAt=new java.util.ArrayList<>();
            for (var key:order) if (f.cpu.craftingLogic.getStored(key)==10000) completedAt.add(start);
            for(int i=0;i<20;i++) {
                org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.handle(f.player,request);
                ImmediateExecution.tick(f.cpu.craftingLogic);
            }
            h.assertTrue(sounds.size()==completedAt.size(),"Repeated requests cannot replay a completed product sound");
            var saved=new net.minecraft.nbt.CompoundTag();
            f.cpu.craftingLogic.writeToNBT(saved,h.getLevel().registryAccess());
            h.assertTrue(saved.getCompound("Ae2tsImmediateQueue").getUUID("requester").equals(f.player.getUUID())
                    && saved.getCompound("Ae2tsImmediateQueue").getList("notified",net.minecraft.nbt.Tag.TAG_COMPOUND).size()==completedAt.size(),
                    "The sound recipient and announced product types survive saving");
            f.cpu.craftingLogic.readFromNBT(saved,h.getLevel().registryAccess());
            for(int tick=1;tick<=10;tick++) h.runAfterDelay(tick,()->{
                ImmediateExecution.tick(f.cpu.craftingLogic);
                for(int i=completedAt.size();i<order.size();i++) {
                    if(f.cpu.craftingLogic.getStored(order.get(i))<10000)break;
                    completedAt.add(h.getLevel().getGameTime());
                }
            });
            h.runAfterDelay(12,()->{
                h.assertTrue(completedAt.size()==3,"All three product types complete from one request");
                h.assertTrue(completedAt.get(1)-completedAt.get(0)<=ImmediateExecution.PRODUCT_INTERVAL_TICKS+2
                                && completedAt.get(2)-completedAt.get(1)<=ImmediateExecution.PRODUCT_INTERVAL_TICKS+2,
                        "Sibling products advance without the former three-tick serialization delay");
                h.assertTrue(sounds.equals(completedAt),"One sound is sent for each completed product, with no replay after reload or sound for the unsupported final step");
                for(var key:order)h.assertTrue(f.cpu.craftingLogic.getStored(key)==10000 && f.storage.get(key)==0,"Exact intermediates stay inside the selected CPU");
                f.player.containerMenu=f.player.inventoryMenu;menu.removed(f.player);f.cpu.cancelJob();finish(h,f);
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_blockedFirstRowSkipsToDependenciesAndCompletesFromOneRequest")
    public static void blockedFirstRowSkipsToDependenciesAndCompletesFromOneRequest(GameTestHelper h) {
        setup(h,f->{
            h.setBlock(3,1,2,AEBlocks.INSCRIBER.block());
            h.setBlock(3,2,1,AEBlocks.INSCRIBER.block());
            ((InscriberBlockEntity)h.getBlockEntity(new BlockPos(3,1,2))).getInternalInventory()
                    .setItemDirect(0,AEItems.SILICON_PRESS.stack());
            ((InscriberBlockEntity)h.getBlockEntity(new BlockPos(3,2,1))).getInternalInventory()
                    .setItemDirect(0,AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            var engineering=pattern(h,Items.DIAMOND,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem());
            var silicon=pattern(h,AEItems.SILICON.asItem(),AEItems.SILICON_PRINT.asItem());
            var processor=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(
                    new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT),1),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),1),
                    new GenericStack(AEItemKey.of(Items.REDSTONE),1)),
                    List.of(new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR),1))),h.getLevel());
            for(int i=0;i<3;i++)f.provider.getLogic().getPatternInv().setItemDirect(i,
                    List.of(engineering,silicon,processor).get(i).getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),10000);
            materials.add(AEItemKey.of(AEItems.SILICON),10000);materials.add(AEItemKey.of(Items.REDSTONE),10000);
            submit(h,f,Map.of(engineering,10000L,silicon,10000L,processor,10000L),materials,
                    AEItems.ENGINEERING_PROCESSOR.asItem(),10000);
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.start(f.cpu.craftingLogic,List.of(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR),
                    AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT),AEItemKey.of(AEItems.SILICON_PRINT)));
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT))==10000,
                    "An unaffordable first row must not waste the update; complete its first available dependency");
            h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(AEItems.SILICON_PRINT))==10000,
                    "A sibling dependency progresses in the same immediate pass");
            h.runAfterDelay(12,()->{
                h.assertFalse(f.cpu.isBusy(),"The dependent chain finishes without a second click");
                h.assertTrue(f.storage.get(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR))==10000,
                        "Exactly 10000 processors, with no duplicated intermediates");
                h.assertTrue(f.cpu.craftingLogic.getInventory().list.isEmpty(),"No intermediate or input residue");
                finish(h,f);
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_nineThousandRemainingConsumesCpuMaterials")
    public static void nineThousandRemainingConsumesCpuMaterials(GameTestHelper h) {
        setup(h,f->{
            var sounds=completionSoundTicks(h,f);
            var input=AEItemKey.of(Items.DIAMOND);
            var output=AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT.asItem());
            var pattern=pattern(h,Items.DIAMOND,output.getItem());
            f.provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());
            f.inscriber.getInternalInventory().setItemDirect(0,new ItemStack(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()));
            f.provider.getLogic().updatePatterns();
            var materials=new KeyCounter();materials.add(input,10000);
            submit(h,f,Map.of(pattern,10000L),materials,output.getItem(),10000);
            // Represent the 1000 outputs already accepted before clicking.
            var progress=((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)
                    ((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)f.cpu.craftingLogic).ae2ts$getJob()).ae2ts$getTasks().get(pattern);
            ((org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor)progress).ae2ts$setValue(9000);
            f.cpu.craftingLogic.getInventory().extract(input,1000,Actionable.MODULATE);
            var job=(org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)
                    ((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)f.cpu.craftingLogic).ae2ts$getJob();
            job.ae2ts$getWaitingFor().insert(output,1000,Actionable.MODULATE);
            f.cpu.craftingLogic.insert(output,1000,Actionable.MODULATE);
            f.storage.add(output,1000);
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.start(f.cpu.craftingLogic,List.of(output),f.player.getUUID());
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertFalse(f.cpu.isBusy(),"Immediate execution must finish only the remaining 9000");
            h.assertTrue(f.storage.get(output)==10000 && f.storage.get(input)==0,"Exactly 10000 total outputs, no refunded materials");
            h.assertTrue(f.inscriber.getInternalInventory().getStackInSlot(0).is(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()),"Reusable press must stay installed");
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertTrue(f.storage.get(output)==10000,"Repeated tick/click must never duplicate output");
            h.assertTrue(sounds.size()==1,"Finishing the final product sends one sound even though the CPU job is already cleared");
            finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_ownedInFlightWorkIsRemovedButUnknownMaterialsRemain")
    public static void ownedInFlightWorkIsRemovedButUnknownMaterialsRemain(GameTestHelper h) {
        setup(h,f->{
            var output=AEItems.ENGINEERING_PROCESSOR_PRINT.asItem();
            var pattern=pattern(h,Items.DIAMOND,output);
            f.provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());
            f.inscriber.getInternalInventory().setItemDirect(0,new ItemStack(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()));
            f.provider.getLogic().updatePatterns();
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),10);
            submit(h,f,Map.of(pattern,10L),materials,output,10);
            h.assertTrue(f.cpu.craftingLogic.executeCrafting(1,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel())==1,"One real dispatch must succeed");
            h.assertTrue(f.inscriber.getInternalInventory().getStackInSlot(2).getCount()==1,"Machine must contain dispatched input");
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertFalse(f.cpu.isBusy(),"Owned physical work and CPU work must both complete");
            h.assertTrue(f.inscriber.getInternalInventory().getStackInSlot(2).isEmpty(),"Owned machine input must be consumed");
            h.assertTrue(f.storage.get(AEItemKey.of(output))==10,"In-flight input must not create an extra result");
            h.runAfterDelay(25,()->{
                h.assertTrue(f.storage.get(AEItemKey.of(output))==10 && f.inscriber.getInternalInventory().getStackInSlot(3).isEmpty(),"Stopped machine must not generate a duplicate later");
                finish(h,f);
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_vanillaInscriberDustRunningBeforeClickFinishesWithoutRemainder")
    public static void vanillaInscriberDustRunningBeforeClickFinishesWithoutRemainder(GameTestHelper h) {
        setup(h, f -> {
            var output = AEItems.CERTUS_QUARTZ_DUST.asItem();
            var details = pattern(h, AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(), output);
            f.provider.getLogic().getPatternInv().setItemDirect(0, details.getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            var materials = new KeyCounter(); materials.add(AEItemKey.of(AEItems.CERTUS_QUARTZ_CRYSTAL), 50);
            submit(h, f, Map.of(details, 50L), materials, output, 50);
            h.runAfterDelay(30, () -> {
                h.assertTrue(f.inscriber.getProcessingTime() > 0 || f.inscriber.isSmash(),
                        "Real vanilla dust recipe is running before the click");
                ((ImmediateExecutionBridge) f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
                ImmediateExecution.tick(f.cpu.craftingLogic);
                h.assertFalse(f.cpu.isBusy(), "Vanilla running dust and pending inputs must finish together");
                h.assertTrue(f.storage.get(AEItemKey.of(output)) == 50, "Exactly 50 dust, including in-flight inputs");
                h.assertTrue(f.inscriber.getInternalInventory().isEmpty() && !f.inscriber.isSmash()
                        && f.inscriber.getProcessingTime() == 0, "Stop vanilla inscriber and clear its real inventories");
                h.runAfterDelay(25, () -> {
                    h.assertTrue(f.storage.get(AEItemKey.of(output)) == 50
                            && f.inscriber.getInternalInventory().isEmpty(), "No delayed dust or leftover ingredients");
                    finish(h, f);
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_timeWheelCpuRejectsImmediateWithoutArray")
    public static void timeWheelCpuRejectsImmediateWithoutArray(GameTestHelper h) {
        optionalCpuInscriber(h, false);
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_quantumCpuRejectsImmediateWithoutArray")
    public static void quantumCpuRejectsImmediateWithoutArray(GameTestHelper h) {
        optionalCpuInscriber(h, true);
    }

    private static void optionalCpuInscriber(GameTestHelper h, boolean quantum) {
        if (!hasCompatMods(h, quantum ? "advanced_ae" : "ae2lt")) return;
        setup(h, quantum, f -> {
            var output = AEItems.CERTUS_QUARTZ_DUST.asItem();
            var details = pattern(h, AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(), output);
            f.provider.getLogic().getPatternInv().setItemDirect(0, details.getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            var materials = new KeyCounter(); materials.add(AEItemKey.of(AEItems.CERTUS_QUARTZ_CRYSTAL), 50);
            f.storage.addAll(materials);
            var cpu = quantum
                    ? org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.quantum(h.getBlockEntity(new BlockPos(1,1,2)))
                    : org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.timeWheel(h.getLevel(), f.cpu.getGrid());
            var plan = new CraftingPlan(new GenericStack(AEItemKey.of(output), 50), 64, false, false,
                    materials, new KeyCounter(), new KeyCounter(), Map.of(details, 50L));
            h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.submit(cpu, f.cpu.getGrid(), plan).successful(),
                    "Submit dust job to the selected addon CPU");
            h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.dispatchSingle(cpu, f.cpu.getGrid(), h.getLevel()) == 1,
                    "Addon CPU dispatches a real ordinary provider operation");
            h.assertTrue(f.inscriber.getInternalInventory().getStackInSlot(2).getCount() == 1,
                    "One dust ingredient has left the CPU before the click");
            // Keep the waiting operation in its machine while pending CPU work settles.
            org.ae2ts.ae2ts.crafting.OptionalImmediateCpus.request(cpu);
            h.assertTrue(cpu.isBusy()&&!org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(cpu),"Addon CPU cannot inherit array instant capability");
            h.assertTrue(f.storage.get(AEItemKey.of(output))==0&&f.inscriber.getInternalInventory().getStackInSlot(2).getCount()==1,"Denied request preserves dispatched input");
            org.ae2ts.ae2ts.crafting.MachineReflection.call(cpu,"cancelJob");finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_nonAeMachineAndUnknownInventoryAreNeverCleared")
    public static void nonAeMachineAndUnknownInventoryAreNeverCleared(GameTestHelper h) {
        setup(h,f->{
            var pattern=pattern(h,Items.DIAMOND,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem());
            f.provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            h.setBlock(4,1,1,Blocks.FURNACE);
            var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
            furnace.setItem(0,new ItemStack(Items.IRON_ORE,3));
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),10);
            submit(h,f,Map.of(pattern,10L),materials,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem(),10);
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertTrue(f.cpu.isBusy() && f.cpu.craftingLogic.getStored(AEItemKey.of(Items.DIAMOND))==10,"Non-AE processing must remain pending");
            h.assertTrue(furnace.getItem(0).getCount()==3 && f.storage.get(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT))==0,"Foreign inventory and output must be untouched");
            f.cpu.cancelJob();finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_intermediateItemsContinueInsideSelectedCpu")
    public static void intermediateItemsContinueInsideSelectedCpu(GameTestHelper h) {
        setup(h,f->{
            var first=pattern(h,Items.DIAMOND,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem());
            var second=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT),1),
                            new GenericStack(AEItemKey.of(AEItems.SILICON_PRESS),1)),
                    List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),1))),h.getLevel());
            f.provider.getLogic().getPatternInv().setItemDirect(0,first.getDefinition().toStack());
            f.provider.getLogic().getPatternInv().setItemDirect(1,second.getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            f.inscriber.getInternalInventory().setItemDirect(0,new ItemStack(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()));
            // Second step is deliberately not an AE recipe; it must receive the intermediate in the CPU.
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),20);materials.add(AEItemKey.of(AEItems.SILICON_PRESS),20);
            submit(h,f,Map.of(first,20L,second,20L),materials,Items.GOLD_INGOT,20);
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertTrue(f.cpu.isBusy(),"A remaining unsupported step must keep the job alive");
            h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT))==20,"Intermediate outputs belong to this CPU");
            h.assertTrue(f.storage.get(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT))==0,"Intermediate outputs must not leak into network storage");
            h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(Items.DIAMOND))==0,"Inputs must be consumed exactly once");
            f.cpu.cancelJob();finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_sharedMachineUnattributedMaterialsAreSkipped")
    public static void sharedMachineUnattributedMaterialsAreSkipped(GameTestHelper h) {
        setup(h,f->{
            var pattern=pattern(h,Items.DIAMOND,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem());
            f.provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            f.inscriber.getInternalInventory().setItemDirect(0,new ItemStack(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()));
            f.inscriber.getInternalInventory().setItemDirect(2,new ItemStack(Items.DIAMOND,5));
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),10);
            submit(h,f,Map.of(pattern,10L),materials,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem(),10);
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertFalse(f.cpu.isBusy(),"Only current CPU's unissued materials should complete");
            h.assertTrue(f.inscriber.getInternalInventory().getStackInSlot(2).getCount()==5,"Unknown or another CPU's machine input must survive");
            h.assertTrue(f.storage.get(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT))==10,"Do not claim someone else's five inputs");
            finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_addonRecipesAndLargeBatchesMatchTheirRealRatios")
    public static void addonRecipesAndLargeBatchesMatchTheirRealRatios(GameTestHelper h) {
        if (!hasCompatMods(h, "extendedae", "ae2cs", "ae2lt")) return;
        setup(h,f->{
            record Case(String block, List<GenericStack> inputs, Item output, int perOperation) {}
            var circuit=ModItem.TIME_INFUSED_CIRCUIT.get();
            var output=ModItem.TIME_PROCESSOR.get();
            var silicon=net.minecraft.core.registries.BuiltInRegistries.ITEM.getTag(
                    net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                            net.minecraft.resources.ResourceLocation.parse("c:storage_blocks/silicon"))).orElseThrow().iterator().next().value();
            var cases=List.of(
                    new Case("extendedae:crystal_assembler",List.of(new GenericStack(AEItemKey.of(circuit),4),new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),new GenericStack(AEItemKey.of(Items.REDSTONE),4)),output,4),
                    new Case("ae2cs:crystal_aggregator",List.of(new GenericStack(AEItemKey.of(circuit),32),new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),32),new GenericStack(AEItemKey.of(Items.REDSTONE),32)),output,32),
                    new Case("ae2lt:overload_processing_factory",List.of(new GenericStack(AEItemKey.of(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get()),9),new GenericStack(AEItemKey.of(Items.REDSTONE_BLOCK),4),new GenericStack(AEItemKey.of(silicon),4)),output,36),
                    new Case("ae2ts:time_engraver",List.of(new GenericStack(AEItemKey.of(Items.DIAMOND_BLOCK),1)),AEItems.ENGINEERING_PROCESSOR.asItem(),9),
                    new Case("extendedae:circuit_cutter",List.of(new GenericStack(AEItemKey.of(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get()),1)),ModItem.FIXED_TIME_CIRCUIT.get(),9),
                    new Case("ae2ts:time_injector",List.of(new GenericStack(AEItemKey.of(ModItem.FIXED_TIME_CIRCUIT.get()),1)),ModItem.TIME_INFUSED_CIRCUIT.get(),1)
            );
            for(var entry:cases) {
                var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(entry.block));
                h.assertTrue(block!=Blocks.AIR,"Optional addon machine must be present in compat test: "+entry.block);
                h.setBlock(4,1,1,block);
                var encoded=PatternDetailsHelper.encodeProcessingPattern(entry.inputs,List.of(new GenericStack(AEItemKey.of(entry.output),entry.perOperation)));
                var details=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
                f.provider.getLogic().getPatternInv().setItemDirect(0,encoded);
                f.provider.getLogic().updatePatterns();
                var materials=new KeyCounter();
                for(var input:entry.inputs)materials.add(input.what(),input.amount()*3000L);
                long previous=f.storage.get(AEItemKey.of(entry.output));
                submit(h,f,Map.of(details,3000L),materials,entry.output,entry.perOperation*3000L);
                ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
                ImmediateExecution.tick(f.cpu.craftingLogic);
                h.assertFalse(f.cpu.isBusy(),"Addon machine must support immediate execution: "+entry.block);
                h.assertTrue(f.storage.get(AEItemKey.of(entry.output))-previous==entry.perOperation*3000L,"Real recipe ratio must be preserved: "+entry.block);
            }
            finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=2400,batch="instant_molecularAssemblerKeepsExactCounts")
    public static void molecularAssemblerKeepsExactCounts(GameTestHelper h) {
        setup(h,f->{
            h.setBlock(4,1,1,AEBlocks.MOLECULAR_ASSEMBLER.block());
            var recipe=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("minecraft:gold_ingot_from_gold_block")).orElseThrow();
            @SuppressWarnings("unchecked") var crafting=(net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>)(Object)recipe;
            var inputs=new ItemStack[9];java.util.Arrays.fill(inputs,ItemStack.EMPTY);inputs[0]=new ItemStack(Items.GOLD_BLOCK);
            var encoded=PatternDetailsHelper.encodeCraftingPattern(crafting,inputs,new ItemStack(Items.GOLD_INGOT,9),false,false);
            var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            f.provider.getLogic().getPatternInv().setItemDirect(0,encoded);f.provider.getLogic().updatePatterns();
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.GOLD_BLOCK),2000);
            submit(h,f,Map.of(pattern,2000L),materials,Items.GOLD_INGOT,18000);
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertTrue(f.cpu.isBusy()&&f.storage.get(AEItemKey.of(Items.GOLD_INGOT))==0,"Undispatched workbench materials stay in CPU");
            h.succeedWhen(()->{
                h.assertFalse(f.cpu.isBusy(),"Actual molecular assembler finishes the bounded physical order: "+f.cpu.craftingLogic.getWaitingFor(AEItemKey.of(Items.GOLD_INGOT))+" inventory="+f.cpu.craftingLogic.getInventory().list+" output="+f.storage.get(AEItemKey.of(Items.GOLD_INGOT)));
                f.cpu.craftingLogic.storeItems();
                h.assertTrue(f.storage.get(AEItemKey.of(Items.GOLD_INGOT))==18000 && f.storage.get(AEItemKey.of(Items.GOLD_BLOCK))==0,"Crafting pattern must keep 1:9 yield");
                BrainInterfaceManager.uninstall(f.player);h.getLevel().getServer().getPlayerList().remove(f.player);
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_fullNetworkPreservesCompletedOutputInsideCpu")
    public static void fullNetworkPreservesCompletedOutputInsideCpu(GameTestHelper h) {
        setup(h,f->{
            var pattern=pattern(h,Items.DIAMOND,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem());
            f.provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            f.inscriber.getInternalInventory().setItemDirect(0,new ItemStack(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()));
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),20);
            submit(h,f,Map.of(pattern,20L),materials,AEItems.ENGINEERING_PROCESSOR_PRINT.asItem(),20);
            f.full[0]=true;
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertFalse(f.cpu.isBusy(),"Recipe can finish while storage is full");
            h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT))==20,"Completed output must remain safe in CPU");
            h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(Items.DIAMOND))==0,"Consumed input must not be refunded");
            f.full[0]=false;f.cpu.craftingLogic.storeItems();
            h.assertTrue(f.storage.get(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT))==20,"Output must enter storage when space becomes available");
            finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_optionalCpusCannotInheritArrayInstantPermission")
    public static void optionalCpusCannotInheritArrayInstantPermission(GameTestHelper h) {
        if (!hasCompatMods(h, "advanced_ae", "ae2lt")) return;
        setup(h,true,f->{
            var output=AEItems.ENGINEERING_PROCESSOR_PRINT.asItem();
            var pattern=pattern(h,Items.DIAMOND,output);
            f.provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());
            f.provider.getLogic().updatePatterns();
            f.inscriber.getInternalInventory().setItemDirect(0,new ItemStack(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()));
            var materials=new KeyCounter();materials.add(AEItemKey.of(Items.DIAMOND),10000);
            var plan=new CraftingPlan(new GenericStack(AEItemKey.of(output),10000),64,false,false,
                    materials,new KeyCounter(),new KeyCounter(),Map.of(pattern,10000L));
            var cpus=List.of(
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.quantum(h.getBlockEntity(new BlockPos(1,1,2))),
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.timeWheel(h.getLevel(),f.cpu.getGrid()));
            // A separate CPU owns an identical task. Its materials and progress must stay untouched.
            submit(h,f,Map.of(pattern,10000L),materials,output,10000);
            var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,
                    91,f.player.getInventory(),f.provider);
            for(var cpu:cpus) {
                f.storage.addAll(materials);
                var result=org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.submit(cpu,f.cpu.getGrid(),plan);
                h.assertTrue(result.successful(),"Optional CPU accepts ordinary AE recipe: "+cpu.getClass().getName()+" "+result.errorCode());
                org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.select(menu,cpu);
                h.assertTrue(((org.ae2ts.ae2ts.crafting.SelectedCraftingCpu)menu).ae2ts$getSelectedCraftingCpu()==cpu,
                        "Selection survives the addon's cancellable menu injection");
                long before=f.storage.get(AEItemKey.of(output));
                org.ae2ts.ae2ts.crafting.OptionalImmediateCpus.request(cpu);
                h.assertTrue(cpu.isBusy()&&!org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(cpu),"Optional CPU cannot inherit instant execution: "+cpu.getClass().getName());
                h.assertTrue(f.storage.get(AEItemKey.of(output))==before,"Denied request produces no output");
                h.assertTrue(f.cpu.isBusy() && f.cpu.craftingLogic.getStored(AEItemKey.of(Items.DIAMOND))==10000,
                        "Another CPU's identical task must remain unchanged");
                org.ae2ts.ae2ts.crafting.MachineReflection.call(cpu,"cancelJob");
            }
            menu.removed(f.player);
            f.cpu.cancelJob();finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="instant_ownedAddonChambersStopWithoutDeletingUpgrades")
    public static void ownedAddonChambersStopWithoutDeletingUpgrades(GameTestHelper h) {
        if (!hasCompatMods(h, "extendedae", "ae2cs")) return;
        setup(h,f->{
            record Case(String block,List<GenericStack> inputs,Item output,int yield) {}
            var circuit=ModItem.TIME_INFUSED_CIRCUIT.get();
            var output=ModItem.TIME_PROCESSOR.get();
            var cases=List.of(
                    new Case("ae2:charger",List.of(new GenericStack(AEItemKey.of(AEItems.CERTUS_QUARTZ_CRYSTAL),1)),AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED.asItem(),1),
                    new Case("extendedae:crystal_assembler",List.of(new GenericStack(AEItemKey.of(circuit),4),
                            new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),new GenericStack(AEItemKey.of(Items.REDSTONE),4)),output,4),
                    new Case("ae2cs:crystal_aggregator",List.of(new GenericStack(AEItemKey.of(circuit),32),
                            new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),32),new GenericStack(AEItemKey.of(Items.REDSTONE),32)),output,32),
                    new Case("ae2ts:time_engraver",List.of(new GenericStack(AEItemKey.of(Items.DIAMOND_BLOCK),1)),AEItems.ENGINEERING_PROCESSOR.asItem(),9),
                    new Case("extendedae:circuit_cutter",List.of(new GenericStack(AEItemKey.of(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get()),1)),ModItem.FIXED_TIME_CIRCUIT.get(),9),
                    new Case("ae2ts:time_injector",List.of(new GenericStack(AEItemKey.of(ModItem.FIXED_TIME_CIRCUIT.get()),1)),ModItem.TIME_INFUSED_CIRCUIT.get(),1));
            for(var entry:cases) {
                h.setBlock(4,1,1,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(entry.block)));
                var machine=h.getBlockEntity(new BlockPos(4,1,1));
                if(machine instanceof appeng.api.upgrades.IUpgradeableObject upgrades)
                    upgrades.getUpgrades().setItemDirect(0,new ItemStack(AEItems.SPEED_CARD));
                var encoded=PatternDetailsHelper.encodeProcessingPattern(entry.inputs,List.of(new GenericStack(AEItemKey.of(entry.output),entry.yield)));
                var details=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
                f.provider.getLogic().getPatternInv().setItemDirect(0,encoded);f.provider.getLogic().updatePatterns();
                var materials=new KeyCounter();for(var input:entry.inputs)materials.add(input.what(),input.amount()*10);
                long before=f.storage.get(AEItemKey.of(entry.output));
                submit(h,f,Map.of(details,10L),materials,entry.output,entry.yield*10);
                h.assertTrue(f.cpu.craftingLogic.executeCrafting(1,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel())==1,
                        "One physical dispatch succeeds: "+entry.block);
                ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();ImmediateExecution.tick(f.cpu.craftingLogic);
                h.assertFalse(f.cpu.isBusy(),"Owned physical work clears and completes: "+entry.block);
                h.assertTrue(f.storage.get(AEItemKey.of(entry.output))-before==entry.yield*10L,"No extra output for owned work: "+entry.block);
                if(machine instanceof appeng.api.upgrades.IUpgradeableObject upgrades)
                    h.assertTrue(upgrades.getUpgrades().getStackInSlot(0).is(AEItems.SPEED_CARD.asItem()),"Installed upgrades remain: "+entry.block);
            }
            finish(h,f);
        });
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_wirelessOverloadedProviderCompletesTrackedAndPendingMaterials")
    public static void wirelessOverloadedProviderCompletesTrackedAndPendingMaterials(GameTestHelper h) {
        wirelessCompletion(h,false,false);
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_wirelessAdaptiveBatchPreservesExactOutput")
    public static void wirelessAdaptiveBatchPreservesExactOutput(GameTestHelper h) {
        wirelessCompletion(h,true,false);
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_wirelessSharedMachineKeepsUnattributedInputs")
    public static void wirelessSharedMachineKeepsUnattributedInputs(GameTestHelper h) {
        wirelessCompletion(h,true,true);
    }

    private static void wirelessCompletion(GameTestHelper h,boolean adaptive,boolean unknown) {
        if (!hasCompatMods(h, "extendedae", "ae2lt", "thunderbolt")) return;
        setup(h,false,true,f->{
            if(adaptive) org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.adaptiveBatch(f.provider);
            if(unknown) org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.fillUnknownCalculationMaterials(h.getBlockEntity(WIRELESS_TARGETS.getFirst()));
            var output=AEItems.CALCULATION_PROCESSOR.asItem();
            var inputs=List.of(new GenericStack(AEItemKey.of(AEItems.CALCULATION_PROCESSOR_PRINT),4),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),new GenericStack(AEItemKey.of(Items.REDSTONE),4));
            var encoded=PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(AEItemKey.of(output),4)));
            var details=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            f.provider.getLogic().getPatternInv().setItemDirect(0,encoded);f.provider.getLogic().updatePatterns();
            var materials=new KeyCounter();for(var input:inputs)materials.add(input.what(),3000);
            submit(h,f,Map.of(details,750L),materials,output,3000);
            // Calls the real Thunderbolt batch path, which the previous single-push hook never saw.
            f.cpu.craftingLogic.tickCraftingLogic(f.cpu.getGrid().getEnergyService(),f.service);
            long dispatched=WIRELESS_TARGETS.stream().mapToLong(pos ->
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineInputs(h.getBlockEntity(pos))).sum();
            h.assertTrue(dispatched>0,"Actual wireless batch dispatch must put materials inside remote machines");
            var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,94,f.player.getInventory(),f.provider);
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.select(menu,f.cpu);
            f.player.containerMenu=menu;
            org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.handle(f.player,
                    new org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow(94,-1));
            h.assertTrue(!f.cpu.isBusy() || ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$isImmediateExecutionRequested(),
                    "Button packet settles or marks only the selected job");
            ImmediateExecution.tick(f.cpu.craftingLogic);
            if(unknown) {
                h.assertTrue(f.cpu.isBusy(),"Ambiguous in-flight work remains with the original machine");
                h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineInputs(h.getBlockEntity(WIRELESS_TARGETS.getFirst()))>=4,
                        "Unknown input is never cleared even when current-task inputs use the same machine");
                h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(AEItems.CALCULATION_PROCESSOR_PRINT))==0,
                        "Unissued CPU materials can still complete with an ambiguous shared chamber");
                f.cpu.cancelJob();
            } else {
                h.assertFalse(f.cpu.isBusy(),"Wireless in-flight and pending work must both finish");
                h.assertTrue(f.storage.get(AEItemKey.of(output))==3000,"Generate exactly 3000, including the dispatched copies");
                for(var pos:WIRELESS_TARGETS) h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineInputs(h.getBlockEntity(pos))==0,
                        "Owned inputs are removed from every wireless machine");
            }
            f.player.containerMenu=f.player.inventoryMenu;menu.removed(f.player);
            h.runAfterDelay(25,()->{
                if(!unknown) h.assertTrue(f.storage.get(AEItemKey.of(output))==3000,"Later machine ticks cannot duplicate results");
                finish(h,f);
            });
        });
    }

    private static boolean hasCompatMods(GameTestHelper h, String... ids) {
        for (var id : ids) if (!net.neoforged.fml.ModList.get().isLoaded(id)) { h.succeed(); return false; }
        return true;
    }

    @GameTest(template="empty",timeoutTicks=280,batch="instant_mixedProcessorRecipesKeepTheirOwnInputsAndOutputs")
    public static void mixedProcessorRecipesKeepTheirOwnInputsAndOutputs(GameTestHelper h) {
        mixedProcessors(h,false,false);
    }

    @GameTest(template="empty",timeoutTicks=360,batch="instant_mixedProcessorsRunningBeforeClickLeaveNoRemainder")
    public static void mixedProcessorsRunningBeforeClickLeaveNoRemainder(GameTestHelper h) {
        mixedProcessors(h,true,false);
    }

    @GameTest(template="empty",timeoutTicks=360,batch="instant_mixedProcessorsWithAdaptiveBatchLeaveNoRemainder")
    public static void mixedProcessorsWithAdaptiveBatchLeaveNoRemainder(GameTestHelper h) {
        mixedProcessors(h,true,true);
    }

    @GameTest(template="empty",timeoutTicks=360,batch="instant_queuedMixedProductsSurviveCpuSaveAndReload")
    public static void queuedMixedProductsSurviveCpuSaveAndReload(GameTestHelper h) {
        mixedProcessors(h,false,false,1);
    }

    @GameTest(template="empty",timeoutTicks=360,batch="instant_cancelImmediatelyAfterReloadPreservesQueuedMixedProducts")
    public static void cancelImmediatelyAfterReloadPreservesQueuedMixedProducts(GameTestHelper h) {
        mixedProcessors(h,false,false,2);
    }

    @GameTest(template="empty",timeoutTicks=300,batch="instant_partiallyBufferedWirelessDeliverySettlesWithItsMachine")
    public static void partiallyBufferedWirelessDeliverySettlesWithItsMachine(GameTestHelper h) {
        if (!hasCompatMods(h,"extendedae","ae2lt","thunderbolt")) return;
        setup(h,false,true,f->{
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.adaptiveBatch(f.provider);
            var prints=List.of(AEItems.LOGIC_PROCESSOR_PRINT.asItem(),AEItems.ENGINEERING_PROCESSOR_PRINT.asItem(),AEItems.CALCULATION_PROCESSOR_PRINT.asItem());
            var outputs=List.of(AEItems.LOGIC_PROCESSOR.asItem(),AEItems.ENGINEERING_PROCESSOR.asItem(),AEItems.CALCULATION_PROCESSOR.asItem());
            var patterns=new java.util.LinkedHashMap<IPatternDetails,Long>();
            var materials=new KeyCounter();
            for(int i=0;i<3;i++) {
                var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(prints.get(i)),4),
                        new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),new GenericStack(AEItemKey.of(Items.REDSTONE),4)),
                        List.of(new GenericStack(AEItemKey.of(outputs.get(i)),4)));
                patterns.put(PatternDetailsHelper.decodePattern(encoded,h.getLevel()),2500L);
                f.provider.getLogic().getPatternInv().setItemDirect(i,encoded);
                materials.add(AEItemKey.of(prints.get(i)),10000);
            }
            materials.add(AEItemKey.of(AEItems.SILICON_PRINT),30000);materials.add(AEItemKey.of(Items.REDSTONE),30000);
            f.provider.getLogic().updatePatterns();
            var last=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                    outputs.stream().map(item->new GenericStack(AEItemKey.of(item),10000)).toList(),
                    List.of(new GenericStack(AEItemKey.of(AEItems.SPEED_CARD),1))),h.getLevel());
            var plan=new java.util.LinkedHashMap<>(patterns);plan.put(last,1L);
            submit(h,f,plan,materials,AEItems.SPEED_CARD.asItem(),1);
            var tasks=((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)
                    ((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)f.cpu.craftingLogic).ae2ts$getJob()).ae2ts$getTasks();
            // Control recipe scheduling, while using the real provider and CPU dispatch for every delivery.
            for(var pattern:patterns.keySet()) {
                var saved=new java.util.HashMap<>(tasks);tasks.clear();tasks.put(pattern,saved.get(pattern));
                h.assertTrue(f.cpu.craftingLogic.executeCrafting(8,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel())>0,
                        "Deliver each distinct recipe to the shared remote machines");
                tasks.clear();tasks.putAll(saved);
            }
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.dispatchBatch(f.cpu);
            // Run real machine cycles between refills so shared ingredient slots fill unevenly.
            // The ordinary provider path accepts the copy and buffers its uninserted tail.
            boolean buffered=false;
            for(int i=0;i<100 && !buffered;i++) {
                for(var pos:WIRELESS_TARGETS)
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.finishCrystalRecipe(h.getBlockEntity(pos));
                f.cpu.craftingLogic.executeCrafting(33,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel());
                org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.dispatchBatch(f.cpu);
                buffered=WIRELESS_TARGETS.stream().anyMatch(pos->!org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.wirelessPending(
                        f.provider,h.getBlockEntity(pos)).isEmpty());
            }
            h.assertTrue(buffered,"A real partial delivery must leave material in the wireless provider buffer");
            var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,96,f.player.getInventory(),f.provider);
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.select(menu,f.cpu);f.player.containerMenu=menu;
            org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.handle(f.player,
                    new org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow(96,-1));
            h.runAfterDelay(16,()->{
            for(var output:outputs) h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(output))==10000
                            && f.cpu.craftingLogic.getWaitingFor(AEItemKey.of(output))==0,
                    "Buffered and inserted parts settle exactly once for every recipe");
            for(var pos:WIRELESS_TARGETS) h.assertTrue(
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(pos)).isEmpty()
                            && org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.wirelessPending(f.provider,h.getBlockEntity(pos)).isEmpty(),
                    "Clear the owned machine inventory and its delayed delivery together");
            f.player.containerMenu=f.player.inventoryMenu;menu.removed(f.player);f.cpu.cancelJob();
            h.runAfterDelay(25,()->{
                for(var output:outputs) h.assertTrue(f.storage.get(AEItemKey.of(output))==10000,"No delayed buffer refill duplicates the result");
                finish(h,f);
            });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=260,batch="instant_requestHoldsBothDispatchPathsBeforeSettlement")
    public static void requestHoldsBothDispatchPathsBeforeSettlement(GameTestHelper h) {
        if (!hasCompatMods(h,"extendedae","ae2lt","thunderbolt")) return;
        setup(h,false,true,f->{
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.adaptiveBatch(f.provider);
            var output=AEItems.CALCULATION_PROCESSOR.asItem();
            var inputs=List.of(new GenericStack(AEItemKey.of(AEItems.CALCULATION_PROCESSOR_PRINT),4),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),new GenericStack(AEItemKey.of(Items.REDSTONE),4));
            var encoded=PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(AEItemKey.of(output),4)));
            var details=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            f.provider.getLogic().getPatternInv().setItemDirect(0,encoded);f.provider.getLogic().updatePatterns();
            var materials=new KeyCounter();for(var input:inputs)materials.add(input.what(),10000);
            submit(h,f,Map.of(details,2500L),materials,output,10000);
            h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.dispatchBatch(f.cpu)>0,
                    "Real bulk executor delivers the last pre-click materials");
            long before=f.cpu.craftingLogic.getStored(AEItemKey.of(AEItems.CALCULATION_PROCESSOR_PRINT));
            h.assertTrue(before<10000 && before>0,"Both issued and unissued materials exist at the click boundary");
            ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
            h.assertTrue(f.cpu.craftingLogic.executeCrafting(33,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel())==0,
                    "Single dispatch cannot issue more material after the hold");
            h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.dispatchBatch(f.cpu)==0,
                    "Bulk dispatch cannot issue more material after the hold");
            h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(AEItems.CALCULATION_PROCESSOR_PRINT))==before,
                    "Blocked dispatch restores all temporarily extracted CPU material");
            ImmediateExecution.tick(f.cpu.craftingLogic);
            h.assertFalse(f.cpu.isBusy(),"Pre-click bulk materials and unissued material settle together");
            for(var pos:WIRELESS_TARGETS) h.assertTrue(
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(pos)).isEmpty(),
                    "The last pre-click delivery leaves no material or product in the machine");
            h.assertTrue(f.storage.get(AEItemKey.of(output))==10000,"Boundary handling preserves exact output");
            h.runAfterDelay(25,()->{
                h.assertTrue(f.storage.get(AEItemKey.of(output))==10000,"No late duplicate output after boundary settlement");
                finish(h,f);
            });
        });
    }

    private static void mixedProcessors(GameTestHelper h,boolean running,boolean adaptive) {
        mixedProcessors(h,running,adaptive,0);
    }

    private static void mixedProcessors(GameTestHelper h,boolean running,boolean adaptive,int reload) {
        if (!hasCompatMods(h,"extendedae","ae2lt","thunderbolt")) return;
        setup(h,false,true,f->{
            if(adaptive) org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.adaptiveBatch(f.provider);
            if(running) org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.returnMode(f.provider,"AUTO");
            if(running) for(var pos:WIRELESS_TARGETS) {
                var machine=(appeng.api.upgrades.IUpgradeableObject)h.getBlockEntity(pos);
                for(int i=0;i<4;i++)machine.getUpgrades().setItemDirect(i,new ItemStack(AEItems.SPEED_CARD));
            }
            var prints=List.of(AEItems.LOGIC_PROCESSOR_PRINT.asItem(),AEItems.ENGINEERING_PROCESSOR_PRINT.asItem(),
                    AEItems.CALCULATION_PROCESSOR_PRINT.asItem());
            var outputs=List.of(AEItems.LOGIC_PROCESSOR.asItem(),AEItems.ENGINEERING_PROCESSOR.asItem(),
                    AEItems.CALCULATION_PROCESSOR.asItem());
            var tasks=new java.util.LinkedHashMap<IPatternDetails,Long>();
            var materials=new KeyCounter();
            for(int i=0;i<3;i++) {
                var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(
                        new GenericStack(AEItemKey.of(prints.get(i)),4),new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),
                        new GenericStack(AEItemKey.of(Items.REDSTONE),4)),List.of(new GenericStack(AEItemKey.of(outputs.get(i)),4)));
                var details=PatternDetailsHelper.decodePattern(encoded,h.getLevel());tasks.put(details,2500L);
                f.provider.getLogic().getPatternInv().setItemDirect(i,encoded);
                materials.add(AEItemKey.of(prints.get(i)),10000);
            }
            materials.add(AEItemKey.of(AEItems.SILICON_PRINT),30000);materials.add(AEItemKey.of(Items.REDSTONE),30000);
            f.provider.getLogic().updatePatterns();
            // The final step is deliberately unavailable, so intermediate results must stay in this CPU.
            var finalPattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                    outputs.stream().map(item->new GenericStack(AEItemKey.of(item),10000)).toList(),
                    List.of(new GenericStack(AEItemKey.of(AEItems.SPEED_CARD),1))),h.getLevel());
            tasks.put(finalPattern,1L);submit(h,f,tasks,materials,AEItems.SPEED_CARD.asItem(),1);
            // Three different recipes are delivered to the very same remote chambers before clicking.
            for(int i=0;i<3;i++) h.assertTrue(f.cpu.craftingLogic.executeCrafting(8,f.service,
                    f.cpu.getGrid().getEnergyService(),h.getLevel())>0,"Mixed recipe dispatch succeeds");
            if(reload>0) {
                var active=((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)
                        ((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)f.cpu.craftingLogic).ae2ts$getJob()).ae2ts$getTasks();
                for(var pattern:tasks.keySet()) if(pattern!=finalPattern) {
                    var saved=new java.util.HashMap<>(active);active.clear();active.put(pattern,saved.get(pattern));
                    for(int i=0;i<WIRELESS_TARGETS.size();i++) h.assertTrue(f.cpu.craftingLogic.executeCrafting(1,f.service,
                            f.cpu.getGrid().getEnergyService(),h.getLevel())==1,"Every remote chamber receives each recipe before save");
                    active.clear();active.putAll(saved);
                }
            }
            Runnable click=()->{
            if(running) {
                h.assertTrue(outputs.stream().mapToLong(item->f.cpu.craftingLogic.getStored(AEItemKey.of(item))
                        +f.storage.get(AEItemKey.of(item))+WIRELESS_TARGETS.stream().mapToLong(pos->
                        org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(pos)).get(AEItemKey.of(item))).sum()).sum()>0,
                        "Real processing cycles have finished before the mixed-recipe click");
                // Dispatch again immediately before the packet, including any output collection.
                f.cpu.craftingLogic.executeCrafting(33,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel());
            }
            var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,
                    95,f.player.getInventory(),f.provider);
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.select(menu,f.cpu);f.player.containerMenu=menu;
            org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.handle(f.player,
                    new org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow(95,-1));
            ImmediateExecution.tick(f.cpu.craftingLogic);
            if(reload>0) {
                var saved=new net.minecraft.nbt.CompoundTag();f.cpu.craftingLogic.writeToNBT(saved,h.getLevel().registryAccess());
                h.assertTrue(!saved.getCompound("Ae2tsImmediateQueue").getList("completed",net.minecraft.nbt.Tag.TAG_COMPOUND).isEmpty(),
                        "A mixed chamber has consumed materials and queued other product types for later intervals");
                f.cpu.craftingLogic.readFromNBT(saved,h.getLevel().registryAccess());
                if(reload==2) {
                    f.player.containerMenu=f.player.inventoryMenu;menu.removed(f.player);f.cpu.cancelJob();
                    h.runAfterDelay(25,()->{
                        long processors=0;
                        for(int i=0;i<outputs.size();i++) {
                            long completed=f.storage.get(AEItemKey.of(outputs.get(i)));processors+=completed;
                            h.assertTrue(completed+f.storage.get(AEItemKey.of(prints.get(i)))==10000,
                                    "Cancel after reload returns queued products plus only unconsumed recipe inputs");
                        }
                        h.assertTrue(f.storage.get(AEItemKey.of(AEItems.SILICON_PRINT))+processors==30000
                                        && f.storage.get(AEItemKey.of(Items.REDSTONE))+processors==30000,
                                "Consumed shared ingredients cannot also be refunded when cancelling a queue");
                        finish(h,f);
                    });
                    return;
                }
            }
            Runnable verify=()->{
            for(var item:outputs) {
                h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(item))==10000,"Every processor type completes exactly 10000: "+item
                        +" stored="+f.cpu.craftingLogic.getStored(AEItemKey.of(item))+" waiting="+f.cpu.craftingLogic.getWaitingFor(AEItemKey.of(item)));
                h.assertTrue(f.cpu.craftingLogic.getWaitingFor(AEItemKey.of(item))==0,"No processor remains in flight: "+item);
                h.assertTrue(f.storage.get(AEItemKey.of(item))==0,"Intermediate processors stay in the selected CPU");
            }
            h.assertTrue(f.cpu.isBusy(),"Unavailable final step continues normally");
            for(var pos:WIRELESS_TARGETS) h.assertTrue(
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(pos)).isEmpty(),
                    "No owned recipe material or finished output stays in a remote machine");
            f.player.containerMenu=f.player.inventoryMenu;menu.removed(f.player);
            f.cpu.cancelJob();
            h.runAfterDelay(25,()->{
                for(var item:outputs)h.assertTrue(f.storage.get(AEItemKey.of(item))==10000,"No delayed extra processors");
                finish(h,f);
            });
            };
            h.runAfterDelay(16,verify);
            };
            if(running) h.runAfterDelay(50,click); else click.run();
        });
    }

    @GameTest(template="empty",timeoutTicks=320,batch="instant_wirelessRefillAfterCompletedOutputLeavesNoRemainder")
    public static void wirelessRefillAfterCompletedOutputLeavesNoRemainder(GameTestHelper h) {
        wirelessRefill(h,false);
    }

    @GameTest(template="empty",timeoutTicks=320,batch="instant_wirelessAdaptiveRefillAfterCompletedOutputLeavesNoRemainder")
    public static void wirelessAdaptiveRefillAfterCompletedOutputLeavesNoRemainder(GameTestHelper h) {
        wirelessRefill(h,true);
    }

    private static void wirelessRefill(GameTestHelper h,boolean adaptive) {
        if (!hasCompatMods(h, "extendedae", "ae2lt", "thunderbolt")) return;
        setup(h,false,true,f->{
            if(adaptive) org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.adaptiveBatch(f.provider);
            var inputs=List.of(new GenericStack(AEItemKey.of(AEItems.CALCULATION_PROCESSOR_PRINT),4),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),new GenericStack(AEItemKey.of(Items.REDSTONE),4));
            var output=AEItems.CALCULATION_PROCESSOR.asItem();
            var encoded=PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(AEItemKey.of(output),4)));
            var details=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            f.provider.getLogic().getPatternInv().setItemDirect(0,encoded);f.provider.getLogic().updatePatterns();
            var materials=new KeyCounter();for(var input:inputs)materials.add(input.what(),5000);
            submit(h,f,Map.of(details,1250L),materials,output,5000);
            f.cpu.craftingLogic.tickCraftingLogic(f.cpu.getGrid().getEnergyService(),f.service);
            h.assertTrue(WIRELESS_TARGETS.stream().mapToLong(pos ->
                    org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineInputs(h.getBlockEntity(pos))).sum()>=32,
                    "Initial wireless dispatch populates every target");
            f.cpu.craftingLogic.setJobSuspended(true);
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.returnMode(f.provider,"OFF");
            for(var pos:WIRELESS_TARGETS) {
                var machine=h.<net.minecraft.world.level.block.entity.BlockEntity>getBlockEntity(pos);
                h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.finishCrystalRecipe(machine)>=4,
                        "A real machine recipe produces output before clicking");
            }
            h.runAfterDelay(1,()->{
                org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.returnMode(f.provider,"AUTO");
                if(adaptive) {
                    f.cpu.craftingLogic.setJobSuspended(false);
                    f.cpu.craftingLogic.tickCraftingLogic(f.cpu.getGrid().getEnergyService(),f.service);
                } else h.assertTrue(f.cpu.craftingLogic.executeCrafting(33,f.service,f.cpu.getGrid().getEnergyService(),h.getLevel())>0,
                            "Refill with automatic collection succeeds");
                ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
                ImmediateExecution.tick(f.cpu.craftingLogic);
                for(var pos:WIRELESS_TARGETS) h.assertTrue(
                        org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineInputs(h.getBlockEntity(pos))==0,
                        "No owned materials remain in the machines");
                // Already completed items can still be in the provider's return buffer for a tick.
                h.runAfterDelay(5,()->{
                    h.assertFalse(f.cpu.isBusy(),"Collection/refill lost ownership: waiting="+f.cpu.craftingLogic.getWaitingFor(AEItemKey.of(output)));
                    h.assertTrue(f.storage.get(AEItemKey.of(output))==5000,"Exactly 5000 outputs after running then clicking");
                });
                h.runAfterDelay(25,()->{
                    h.assertTrue(f.storage.get(AEItemKey.of(output))==5000,"Machine ticks cannot produce duplicates");
                    finish(h,f);
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=340,batch="instant_wirelessRunningMachinesWithFullUpgradesFinishImmediately")
    public static void wirelessRunningMachinesWithFullUpgradesFinishImmediately(GameTestHelper h) {
        if (!hasCompatMods(h, "extendedae", "ae2lt", "thunderbolt")) return;
        setup(h,false,true,f->{
            var output=AEItems.CALCULATION_PROCESSOR.asItem();
            var inputs=List.of(new GenericStack(AEItemKey.of(AEItems.CALCULATION_PROCESSOR_PRINT),4),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),4),new GenericStack(AEItemKey.of(Items.REDSTONE),4));
            var encoded=PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(AEItemKey.of(output),4)));
            var details=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            f.provider.getLogic().getPatternInv().setItemDirect(0,encoded);f.provider.getLogic().updatePatterns();
            org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.returnMode(f.provider,"AUTO");
            for(var pos:WIRELESS_TARGETS) {
                var machine=(appeng.api.upgrades.IUpgradeableObject)h.getBlockEntity(pos);
                for(int i=0;i<4;i++)machine.getUpgrades().setItemDirect(i,new ItemStack(AEItems.SPEED_CARD));
            }
            var materials=new KeyCounter();for(var input:inputs)materials.add(input.what(),5000);
            submit(h,f,Map.of(details,1250L),materials,output,5000);
            h.runAfterDelay(50,()->{
                h.assertTrue(f.cpu.isBusy(),"The 5000-item job is still running before clicking");
                h.assertTrue(f.cpu.craftingLogic.getStored(AEItemKey.of(output))+f.storage.get(AEItemKey.of(output))>0,
                        "Several fully upgraded machine cycles completed before clicking");
                h.assertTrue(WIRELESS_TARGETS.stream().mapToLong(pos ->
                        org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineInputs(h.getBlockEntity(pos))).sum()>0,
                        "Machines contain in-flight work when clicking");
                ((ImmediateExecutionBridge)f.cpu.craftingLogic).ae2ts$requestImmediateExecution();
                ImmediateExecution.tick(f.cpu.craftingLogic);
                for(var pos:WIRELESS_TARGETS)h.assertTrue(
                        org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineInputs(h.getBlockEntity(pos))==0,
                        "Immediately clear every owned in-flight input");
                h.runAfterDelay(5,()->{
                    h.assertFalse(f.cpu.isBusy(),"Running a machine before clicking must not leave outstanding output");
                    h.assertTrue(f.storage.get(AEItemKey.of(output))==5000,"Exactly 5000 final outputs, including normal completions");
                });
                h.runAfterDelay(30,()->{
                    h.assertTrue(f.storage.get(AEItemKey.of(output))==5000,"No delayed duplicate outputs");
                    finish(h,f);
                });
            });
        });
    }
}
