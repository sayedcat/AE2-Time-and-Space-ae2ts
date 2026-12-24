package org.ae2ts.ae2ts;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import appeng.api.config.Actionable;
import appeng.api.config.LockCraftingMode;
import appeng.api.config.Settings;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity;
import org.ae2ts.ae2ts.injector.TimeInjectorRegistration;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConjugateRecoveryGameTests {
    private static final BlockPos PROVIDER = new BlockPos(2, 1, 1);
    private static final BlockPos FIRST = new BlockPos(4, 1, 1), SECOND = new BlockPos(4, 1, 3);
    private static final BlockPos OFFLINE = new BlockPos(4, 3, 4);
    private record Fixture(PatternProviderBlockEntity be, ConjugatePatternProviderLogic logic,
            TimeInjectorBlockEntity first, TimeInjectorBlockEntity second, KeyCounter stored,
            long[] capacity, IPatternDetails pattern) {}

    private static void setup(GameTestHelper h, boolean extended, Consumer<Fixture> test) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(PROVIDER, extended ? ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get()
                : ConjugatePatternProviderRegistration.BLOCK.get());
        for (var pos : List.of(FIRST, SECOND, OFFLINE)) h.setBlock(pos, TimeInjectorRegistration.BLOCK.get());
        h.runAtTickTime(5, () -> {
            var energy = GridHelper.getNodeHost(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))).getGridNode(Direction.EAST);
            for (var pos : List.of(FIRST, SECOND))
                GridHelper.createConnection(energy, ((TimeInjectorBlockEntity) h.getBlockEntity(pos)).mainNode().getNode());
        });
        h.runAtTickTime(100, () -> {
            var be = (PatternProviderBlockEntity) h.getBlockEntity(PROVIDER);
            var logic = (ConjugatePatternProviderLogic) be.getLogic();
            var stored = new KeyCounter();
            long[] capacity = {Long.MAX_VALUE};
            be.getMainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage() {
                @Override public Component getDescription() { return Component.literal("Bridge recovery test storage"); }
                @Override public long insert(AEKey key, long amount, Actionable mode, IActionSource source) {
                    long accepted = Math.min(amount, capacity[0]);
                    if (mode == Actionable.MODULATE) {
                        stored.add(key, accepted);
                        if (capacity[0] != Long.MAX_VALUE) capacity[0] -= accepted;
                    }
                    return accepted;
                }
                @Override public void getAvailableStacks(KeyCounter out) { out.addAll(stored); }
            }));
            logic.getMachineMarker().setItemDirect(0, TimeInjectorRegistration.ITEM.toStack());
            var encoded = PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(AEItemKey.of(Item.ModItem.FIXED_TIME_CIRCUIT.get()), 1)),
                    List.of(new GenericStack(AEItemKey.of(Item.ModItem.TIME_INFUSED_CIRCUIT.get()), 1)));
            logic.getPatternInv().setItemDirect(logic.getPatternInv().size() - 1, encoded);
            logic.setNetworkBridge(true);
            var first = (TimeInjectorBlockEntity) h.getBlockEntity(FIRST);
            var second = (TimeInjectorBlockEntity) h.getBlockEntity(SECOND);
            h.assertTrue(first.outputMask() == 0 && second.outputMask() == 0
                    && !first.autoOutput() && !second.autoOutput(), "Fresh machines have no output faces and auto-output is disabled");
            test.accept(new Fixture(be, logic, first, second, stored, capacity,
                    PatternDetailsHelper.decodePattern(encoded, h.getLevel())));
        });
    }

    private static ItemStack product(int count) { return new ItemStack(Item.ModItem.TIME_INFUSED_CIRCUIT.get(), count); }
    private static AEItemKey productKey() { return AEItemKey.of(Item.ModItem.TIME_INFUSED_CIRCUIT.get()); }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void extendedAssemblerReturnsRemoteProductsInsteadOfFeedingAdjacentCrystalAssembler(GameTestHelper h) {
        remoteAssemblerOutput(h, "extendedae:ex_molecular_assembler");
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void vanillaAssemblerReturnsRemoteProductsInsteadOfFeedingAdjacentCrystalAssembler(GameTestHelper h) {
        remoteAssemblerOutput(h, "ae2:molecular_assembler");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void lightningAssemblerReturnsRemoteProducts(GameTestHelper h){ remoteAssemblerOutput(h,"ae2lt:pigmee_molecular_assembler", true, false); }

    private static void remoteAssemblerOutput(GameTestHelper h, String machineId) {
        remoteAssemblerOutput(h, machineId, false, false);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void remoteQuartzGlassSurvivesReloadAndFullNetworkWithoutEnteringCrystalAssembler(GameTestHelper h) {
        remoteAssemblerOutput(h, "extendedae:ex_molecular_assembler", true, false);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void remoteOneKComponentSurvivesReloadAndFullNetworkWithoutEnteringCrystalAssembler(GameTestHelper h) {
        remoteAssemblerOutput(h, "extendedae:ex_molecular_assembler", false, true);
    }

    private static void remoteAssemblerOutput(GameTestHelper h, String machineId, boolean quartz, boolean component) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var machineKey = net.minecraft.resources.ResourceLocation.parse(machineId);
        var crystalKey = net.minecraft.resources.ResourceLocation.parse("extendedae:crystal_assembler");
        if (!registry.containsKey(machineKey) || !registry.containsKey(crystalKey)) { h.succeed(); return; }
        setup(h, false, f -> {
            // DOWN is the first face offered to the dedicated crafting API. A remote
            // provider is not physically below this machine; the crystal assembler is.
            h.setBlock(FIRST, registry.get(machineKey));
            var below = FIRST.below();
            h.setBlock(below, registry.get(crystalKey));
            h.setBlock(3,1,3,ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
            h.runAfterDelay(5, () -> {
                var energy = f.be.getActionableNode();
                for (var pos : List.of(FIRST, below, new BlockPos(3,1,3))) {
                    var node = ((appeng.api.networking.security.IActionHost) h.getBlockEntity(pos)).getActionableNode();
                    if (node.getGrid() != energy.getGrid()) GridHelper.createConnection(energy,node);
                }
            });
            h.runAfterDelay(40, () -> {
                var other = (ConjugatePatternProviderLogic) ((PatternProviderBlockEntity) h.getBlockEntity(new BlockPos(3,1,3))).getLogic();
                other.getMachineMarker().setItemDirect(0,new ItemStack(registry.get(crystalKey))); other.setNetworkBridge(true);
                f.logic.getMachineMarker().setItemDirect(0,new ItemStack(registry.get(machineKey)));
                String recipeId = quartz ? "ae2:decorative/quartz_glass" : component
                        ? "ae2:network/cells/item_storage_components_cell_1k_part" : "minecraft:gold_ingot_from_gold_block";
                var holder = h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(recipeId)).orElseThrow();
                @SuppressWarnings("unchecked") var recipe = (net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>)(Object)holder;
                var grid = new ItemStack[9]; java.util.Arrays.fill(grid,ItemStack.EMPTY); grid[0]=new ItemStack(Items.GOLD_BLOCK);
                var output = new ItemStack(Items.GOLD_INGOT,9);
                if (quartz || component) {
                    for (int i=0;i<9;i++) grid[i] = i%2 == 0
                            ? (quartz ? AEItems.CERTUS_QUARTZ_DUST.stack() : new ItemStack(Items.REDSTONE))
                            : (quartz ? new ItemStack(Items.GLASS) : AEItems.CERTUS_QUARTZ_CRYSTAL.stack());
                    if (component) grid[4]=AEItems.LOGIC_PROCESSOR.stack();
                    output = quartz ? AEBlocks.QUARTZ_GLASS.stack(4) : AEItems.CELL_COMPONENT_1K.stack();
                    f.capacity[0]=0;
                }
                var expected = output.copy();
                var encoded = PatternDetailsHelper.encodeCraftingPattern(recipe,grid,output,false,false);
                f.logic.getPatternInv().clear(); f.logic.getPatternInv().setItemDirect(0,encoded); f.logic.updatePatterns();
                var pattern = PatternDetailsHelper.decodePattern(encoded,h.getLevel());
                var inputs = new KeyCounter[pattern.getInputs().length];
                for (int i=0;i<inputs.length;i++) {
                    inputs[i]=new KeyCounter(); var ingredient=pattern.getInputs()[i].getPossibleInputs()[0];
                    inputs[i].add(ingredient.what(),ingredient.amount()*pattern.getInputs()[i].getMultiplier());
                }
                h.assertTrue(f.logic.pushPattern(pattern,inputs),"Remote crafting job accepted");
                if (quartz || component) {
                    h.runAfterDelay(1, () -> {
                        var machine=h.getBlockEntity(FIRST); var registries=h.getLevel().registryAccess();
                        machine.loadWithComponents(machine.saveWithoutMetadata(registries),registries);
                        // A real chunk reload reconnects physical cables. Recreate this fixture's virtual link too.
                        h.runAfterDelay(5,()->{var node=((appeng.api.networking.security.IActionHost)machine).getActionableNode();if(node.getGrid()!=f.be.getMainNode().getGrid())GridHelper.createConnection(f.be.getMainNode().getNode(),node);});
                    });
                    h.runAfterDelay(40, () -> {
                        h.assertTrue(org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(below))
                                        .get(AEItemKey.of(expected)) == 0,
                                "Full ME storage must leave remote products in their own assembler after reload");
                        f.capacity[0]=Long.MAX_VALUE;
                    });
                }
                h.runAfterDelay(120, () -> {
                    var contents = org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(below));
                    h.assertTrue(contents.get(AEItemKey.of(expected)) == 0,
                            "Workbench products must not be pushed into the adjacent crystal assembler");
                    h.assertTrue(f.stored.get(AEItemKey.of(expected)) == expected.getCount(),
                            "All remote crafting products return to the ME network without immediate execution; id="+machineId+", count="+f.stored.get(AEItemKey.of(expected))+", machine="+org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(FIRST))+", nbt="+h.getBlockEntity(FIRST).saveWithoutMetadata(h.getLevel().registryAccess())+", return="+f.logic.getReturnInv().getAvailableStacks());
                    h.succeed();
                });
            });
        });
    }
    private static void assertCount(GameTestHelper h, Fixture f, long count) {
        h.assertTrue(f.stored.get(productKey()) == count, "Exactly " + count + " real products reach ME storage: " + f.stored.get(productKey()));
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void baseCollectsLateProductsWhileIdle(GameTestHelper h) { lateProducts(h, false); }
    @GameTest(template = "empty", timeoutTicks = 360)
    public static void extendedCollectsLateProductsFromHiddenPatternPage(GameTestHelper h) { lateProducts(h, true); }
    private static void lateProducts(GameTestHelper h, boolean extended) {
        setup(h, extended, f -> h.runAfterDelay(30, () -> {
            f.first.inventory().setStackInSlot(1, product(5));
            f.second.inventory().setStackInSlot(1, product(7));
            f.first.inventory().setStackInSlot(0, new ItemStack(Items.BEDROCK, 3));
            f.first.inventory().setStackInSlot(2, AEItems.SPEED_CARD.stack());
            ((TimeInjectorBlockEntity) h.getBlockEntity(OFFLINE)).inventory().setStackInSlot(1, product(9));
            for (var direction : Direction.values()) h.assertTrue(f.first.automation(direction).extractItem(1, 1, true).isEmpty(),
                    "Ordinary sided automation still respects the machine's unconfigured output faces");
            h.runAfterDelay(45, () -> {
                assertCount(h, f, 12);
                h.assertTrue(f.first.inventory().getStackInSlot(1).isEmpty() && f.second.inventory().getStackInSlot(1).isEmpty(),
                        "Both distant machines are drained with their own auto-output disabled");
                h.assertTrue(f.first.inventory().getStackInSlot(0).getCount() == 3
                        && f.first.inventory().getStackInSlot(2).is(AEItems.SPEED_CARD.asItem()), "Inputs and upgrades remain installed");
                h.assertTrue(((TimeInjectorBlockEntity) h.getBlockEntity(OFFLINE)).inventory().getStackInSlot(1).getCount() == 9,
                        "Matching machines outside the ME network are untouched");
                h.runAfterDelay(25, () -> { assertCount(h, f, 12); h.succeed(); });
            });
        }));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void modeMarkerAndPatternControlRecoveryWithoutOutputFaces(GameTestHelper h) {
        setup(h, false, f -> {
            f.logic.setNetworkBridge(false);
            f.first.inventory().setStackInSlot(1, product(4));
            h.runAfterDelay(25, () -> {
                assertCount(h, f, 0);
                f.logic.setNetworkBridge(true);
                f.logic.getMachineMarker().clear();
                h.runAfterDelay(25, () -> {
                    assertCount(h, f, 0);
                    f.logic.getMachineMarker().setItemDirect(0, TimeInjectorRegistration.ITEM.toStack());
                    f.logic.getPatternInv().setItemDirect(f.logic.getPatternInv().size() - 1, ItemStack.EMPTY);
                    h.runAfterDelay(25, () -> {
                        assertCount(h, f, 0);
                        f.logic.getPatternInv().setItemDirect(0, f.pattern.getDefinition().toStack());
                        h.runAfterDelay(30, () -> { assertCount(h, f, 4); h.succeed(); });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 280)
    public static void fullNetworkAndPartialSpacePreserveProducts(GameTestHelper h) {
        setup(h, true, f -> {
            f.capacity[0] = 0;
            f.first.inventory().setStackInSlot(1, product(40));
            h.runAfterDelay(25, () -> {
                assertCount(h, f, 0);
                h.assertTrue(f.first.inventory().getStackInSlot(1).getCount() == 40 && f.logic.getReturnInv().isEmpty(),
                        "A full network leaves all products in the machine");
                f.capacity[0] = 7;
                h.runAfterDelay(30, () -> {
                    assertCount(h, f, 7);
                    var saved = new net.minecraft.nbt.CompoundTag();
                    f.logic.writeToNBT(saved, h.getLevel().registryAccess());
                    long buffered = 0;
                    for (var raw : saved.getList("Ae2tsRecoveredProducts", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                        var stack = GenericStack.readTag(h.getLevel().registryAccess(), (net.minecraft.nbt.CompoundTag) raw);
                        buffered += stack.amount();
                    }
                    for (int slot = 0; slot < f.logic.getReturnInv().size(); slot++) buffered += f.logic.getReturnInv().getAmount(slot);
                    h.assertTrue(f.first.inventory().getStackInSlot(1).getCount() + buffered + 7 == 40,
                            "Partial insertion conserves every product in machine, buffer or network");
                    f.capacity[0] = Long.MAX_VALUE;
                    h.runAfterDelay(35, () -> {
                        assertCount(h, f, 40);
                        h.assertTrue(f.first.inventory().getStackInSlot(1).isEmpty() && f.logic.getReturnInv().isEmpty(),
                                "Recovery resumes automatically when network space becomes available");
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void recoveryUnlocksOriginalResultLock(GameTestHelper h) {
        setup(h, false, f -> {
            f.be.getConfigManager().putSetting(Settings.LOCK_CRAFTING_MODE, LockCraftingMode.LOCK_UNTIL_RESULT);
            var inputs = new KeyCounter(); inputs.add(AEItemKey.of(Item.ModItem.FIXED_TIME_CIRCUIT.get()), 1);
            h.assertTrue(f.logic.pushPattern(f.pattern, new KeyCounter[]{inputs}), "Remote dispatch starts an original AE2 result lock");
            h.assertTrue(f.logic.getCraftingLockedReason() != LockCraftingMode.NONE, "Provider is locked before output returns");
            f.first.inventory().setStackInSlot(1, product(1));
            h.runAfterDelay(30, () -> {
                assertCount(h, f, 1);
                h.assertTrue(f.logic.getCraftingLockedReason() == LockCraftingMode.NONE, "Recovered product unlocks the provider through AE2's return callback");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void savedRecoveryRemainderSurvivesModeChangesAndDrops(GameTestHelper h) {
        setup(h, false, f -> {
            f.capacity[0] = 0;
            var saved = new net.minecraft.nbt.CompoundTag();
            var registries = h.getLevel().registryAccess();
            f.logic.writeToNBT(saved, registries);
            var products = new net.minecraft.nbt.ListTag();
            products.add(GenericStack.writeTag(registries, new GenericStack(productKey(), 777)));
            saved.put("Ae2tsRecoveredProducts", products);
            f.logic.readFromNBT(saved, registries);
            f.logic.setNetworkBridge(false);
            f.logic.getMachineMarker().clear();
            h.runAfterDelay(25, () -> {
                var resaved = new net.minecraft.nbt.CompoundTag(); f.logic.writeToNBT(resaved, registries);
                f.logic.readFromNBT(resaved, registries);
                var drops = new ArrayList<ItemStack>(); f.logic.addDrops(drops);
                h.assertTrue(drops.stream().filter(stack -> stack.is(Item.ModItem.TIME_INFUSED_CIRCUIT.get()))
                        .mapToInt(ItemStack::getCount).sum() == 777, "Breaking after reload returns the complete buffered quantity exactly once");
                f.capacity[0] = Long.MAX_VALUE;
                f.logic.onMainNodeStateChanged();
                h.runAfterDelay(35, () -> {
                    assertCount(h, f, 777);
                    h.assertTrue(!f.logic.isNetworkBridge() && f.logic.getReturnInv().isEmpty(),
                            "Already extracted products finish returning even in normal mode with no marker");
                    f.logic.clearContent(); drops.clear(); f.logic.addDrops(drops);
                    h.assertTrue(drops.isEmpty(), "Clearing after drops cannot produce duplicate recovered items");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void cachedTargetsAreRejectedAfterDisconnect(GameTestHelper h) {
        setup(h, false, f -> {
            h.runAfterDelay(25, () -> {
                var target = f.first.mainNode().getNode();
                for (var connection : List.copyOf(target.getConnections())) connection.destroy();
                f.first.inventory().setStackInSlot(1, product(6));
                f.second.inventory().setStackInSlot(1, product(2));
                h.runAfterDelay(30, () -> {
                    assertCount(h, f, 2);
                    h.assertTrue(f.first.inventory().getStackInSlot(1).getCount() == 6,
                            "Cached machine is never extracted after leaving this ME grid");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void breakingCachedMachineDoesNotUseDestroyedGridNode(GameTestHelper h) {
        setup(h, false, f -> h.runAfterDelay(25, () -> {
            h.setBlock(FIRST, net.minecraft.world.level.block.Blocks.AIR);
            f.second.inventory().setStackInSlot(1, product(3));
            h.runAfterDelay(30, () -> { assertCount(h, f, 3); h.succeed(); });
        }));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void vanillaInscriberRecoversProductAndKeepsReusablePress(GameTestHelper h) {
        setup(h, false, f -> {
            h.setBlock(SECOND, AEBlocks.INSCRIBER.block());
            h.runAfterDelay(5, () -> {
                var machine = (InscriberBlockEntity) h.getBlockEntity(SECOND);
                GridHelper.createConnection(f.be.getMainNode().getNode(), machine.getActionableNode());
                f.logic.getMachineMarker().setItemDirect(0, AEBlocks.INSCRIBER.stack());
                var encoded = PatternDetailsHelper.encodeProcessingPattern(
                        List.of(new GenericStack(AEItemKey.of(Items.DIAMOND), 1)),
                        List.of(new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT), 1)));
                f.logic.getPatternInv().setItemDirect(0, encoded);
                var inv = machine.getInternalInventory();
                inv.setItemDirect(0, AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
                inv.setItemDirect(3, AEItems.ENGINEERING_PROCESSOR_PRINT.stack(11));
                h.runAfterDelay(35, () -> {
                    h.assertTrue(f.stored.get(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT)) == 11
                            && inv.getStackInSlot(3).isEmpty(), "Native AE2 inscriber outputs are returned remotely");
                    h.assertTrue(inv.getStackInSlot(0).is(AEItems.ENGINEERING_PROCESSOR_PRESS.asItem()),
                            "Reusable press stays in the machine");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void engraverLargeOutputReturnsAcrossMultipleTicks(GameTestHelper h) {
        setup(h, true, f -> {
            h.setBlock(SECOND, org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get());
            h.runAfterDelay(5, () -> {
                var machine = (org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity) h.getBlockEntity(SECOND);
                GridHelper.createConnection(f.be.getMainNode().getNode(), machine.mainNode().getNode());
                h.assertTrue(machine.outputMask() == 0 && !machine.autoOutput(),
                        "Large engraver output starts with no selected output face and auto-output disabled");
                f.logic.getMachineMarker().setItemDirect(0, org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.ITEM.toStack());
                machine.inventory().setStackInSlot(1, product(4096));
                machine.inventory().setStackInSlot(2, AEItems.SPEED_CARD.stack());
                h.runAfterDelay(80, () -> {
                    assertCount(h, f, 4096);
                    h.assertTrue(machine.inventory().getStackInSlot(1).isEmpty()
                            && machine.inventory().getStackInSlot(2).is(AEItems.SPEED_CARD.asItem()),
                            "Large machine output drains in bounded batches without extracting upgrades");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void baseIgnoresInjectorExportConfiguration(GameTestHelper h) { exportConfigurations(h, false, false); }
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void extendedIgnoresInjectorExportConfiguration(GameTestHelper h) { exportConfigurations(h, true, false); }
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void baseIgnoresEngraverExportConfiguration(GameTestHelper h) { exportConfigurations(h, false, true); }
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void extendedIgnoresEngraverExportConfiguration(GameTestHelper h) { exportConfigurations(h, true, true); }

    private static void exportConfigurations(GameTestHelper h, boolean extended, boolean engraver) {
        setup(h, extended, f -> {
            if (engraver) h.setBlock(SECOND, org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get());
            h.runAfterDelay(5, () -> {
                var block = h.getBlockEntity(SECOND);
                var inv = engraver ? ((org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity) block).inventory() : f.second.inventory();
                var data = engraver ? ((org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity) block).data : f.second.data;
                if (engraver) {
                    GridHelper.createConnection(f.be.getMainNode().getNode(),
                            ((org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity) block).mainNode().getNode());
                    f.logic.getMachineMarker().setItemDirect(0, org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.ITEM.toStack());
                }
                // The output item is deliberately also present in the input slot.
                // Matching the pattern output alone must never make that slot extractable.
                inv.setStackInSlot(0, product(7));
                inv.setStackInSlot(2, AEItems.SPEED_CARD.stack());
                for (int config = 0; config < 4; config++) {
                    final int current = config;
                    h.runAfterDelay(config * 30, () -> {
                        data.set(4, current & 1);
                        data.set(5, current < 2 ? 0 : 1 << 4);
                        inv.setStackInSlot(1, product(3));
                        h.runAfterDelay(25, () -> {
                            assertCount(h, f, (current + 1) * 3);
                            h.assertTrue(inv.getStackInSlot(1).isEmpty() && inv.getStackInSlot(0).getCount() == 7
                                            && inv.getStackInSlot(2).is(AEItems.SPEED_CARD.asItem()),
                                    "Bridge extracts only finished products for export configuration " + current);
                            h.assertTrue(data.get(4) == (current & 1) && data.get(5) == (current < 2 ? 0 : 1 << 4),
                                    "Bridge never changes the machine's export settings");
                            if (current == 3) h.succeed();
                        });
                    });
                }
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void optionalEaeAssemblerOutput(GameTestHelper h) { optionalOutput(h, "extendedae:crystal_assembler", "getOutput"); }
    @GameTest(template = "empty", timeoutTicks = 220)
    public static void optionalEaeCutterOutput(GameTestHelper h) { optionalOutput(h, "extendedae:circuit_cutter", "getOutput"); }
    @GameTest(template = "empty", timeoutTicks = 220)
    public static void optionalAaeReactionOutput(GameTestHelper h) { optionalOutput(h, "advanced_ae:reaction_chamber", "getOutput"); }
    @GameTest(template = "empty", timeoutTicks = 220)
    public static void optionalCrystalAggregatorOutput(GameTestHelper h) { optionalOutput(h, "ae2cs:crystal_aggregator", "getOutputInv"); }
    @GameTest(template = "empty", timeoutTicks = 220)
    public static void optionalOverloadFactoryOutput(GameTestHelper h) { optionalOutput(h, "ae2lt:overload_processing_factory", "getInventory"); }

    @GameTest(template="empty",timeoutTicks=240) public static void recovery_ae2cs_circuit_etcher(GameTestHelper h){optionalOutput(h,"ae2cs:circuit_etcher","getOutputInv");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_ae2cs_crystal_pulverizer(GameTestHelper h){optionalOutput(h,"ae2cs:crystal_pulverizer","getOutputInv");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_ae2cs_quartz_grindstone(GameTestHelper h){optionalOutput(h,"ae2cs:quartz_grindstone","getOutputInv");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_ae2cs_entropy_variation_reaction_chamber(GameTestHelper h){optionalOutput(h,"ae2cs:entropy_variation_reaction_chamber","getOutputInv");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_ae2lt_lightning_simulation_room(GameTestHelper h){optionalOutput(h,"ae2lt:lightning_simulation_room","getInventory");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_ae2lt_lightning_assembly_chamber(GameTestHelper h){optionalOutput(h,"ae2lt:lightning_assembly_chamber","getInventory");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_ae2lt_crystal_catalyzer(GameTestHelper h){optionalOutput(h,"ae2lt:crystal_catalyzer","getInventory");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_extendedae_plus_crystal_assembler_plus(GameTestHelper h){optionalOutput(h,"extendedae_plus:crystal_assembler_plus","getOutput");}
    @GameTest(template="empty",timeoutTicks=240) public static void recovery_extendedae_plus_circuit_cutter_plus(GameTestHelper h){optionalOutput(h,"extendedae_plus:circuit_cutter_plus","getOutput");}
    private static void optionalOutput(GameTestHelper h, String id, String outputMethod) {
        var key = net.minecraft.resources.ResourceLocation.parse(id);
        if (!net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(key)) { h.succeed(); return; }
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(key);
        setup(h, true, f -> {
            h.setBlock(SECOND, block);
            h.runAfterDelay(5, () -> {
                try {
                    var machine = h.getBlockEntity(SECOND);
                    var host = GridHelper.getNodeHost(h.getLevel(), machine.getBlockPos());
                    var targetNode = host.getGridNode(Direction.UP);
                    if (targetNode == null) for (var direction : Direction.values()) {
                        targetNode = host.getGridNode(direction);
                        if (targetNode != null) break;
                    }
                    GridHelper.createConnection(f.be.getMainNode().getNode(), targetNode);
                    f.logic.getMachineMarker().setItemDirect(0, new ItemStack(block));
                    disableOptionalExport(machine, id);
                    var output = machine.getClass().getMethod(outputMethod).invoke(machine);
                    if (id.startsWith("ae2lt:")) {
                        var inv = (appeng.api.inventories.InternalInventory) output;
                        int firstOutput;
                        try{firstOutput=output.getClass().getField("SLOT_OUTPUT_0").getInt(null);}catch(NoSuchFieldException single){firstOutput=output.getClass().getField("SLOT_OUTPUT").getInt(null);}
                        inv.setItemDirect(firstOutput, product(13));
                    } else if(output instanceof appeng.helpers.externalstorage.GenericStackInv inv) inv.setStack(0,new GenericStack(productKey(),13));
                    else if (output instanceof appeng.api.inventories.InternalInventory inv) inv.setItemDirect(0, product(13));
                    else {
                        var handler = (net.neoforged.neoforge.items.IItemHandlerModifiable) output;
                        int firstOutput;
                        try{firstOutput=handler.getClass().getField("SLOT_OUTPUT_0").getInt(null);}catch(NoSuchFieldException single){firstOutput=handler.getClass().getField("SLOT_OUTPUT").getInt(null);}
                        handler.setStackInSlot(firstOutput, product(13));
                    }
                    h.runAfterDelay(40, () -> { assertCount(h, f, 13); h.succeed(); });
                } catch (ReflectiveOperationException error) { throw new IllegalStateException(id, error); }
            });
        });
    }

    private static void disableOptionalExport(net.minecraft.world.level.block.entity.BlockEntity machine, String id)
            throws ReflectiveOperationException {
        if (machine instanceof appeng.api.util.IConfigurableObject configurable
                && configurable.getConfigManager().hasSetting(Settings.AUTO_EXPORT))
            configurable.getConfigManager().putSetting(Settings.AUTO_EXPORT, appeng.api.config.YesNo.NO);
        if (id.startsWith("extendedae:")||id.startsWith("extendedae_plus:")) {
            ((java.util.Set<?>) machine.getClass().getMethod("getOutputSides").invoke(machine)).clear();
        } else if (id.startsWith("ae2cs:")) {
            var container = machine.getClass().getMethod("getMachineComponents").invoke(machine);
            var sideType = Class.forName("io.github.lounode.ae2cs.common.machine.component.SideConfigComponent");
            var policyType = Class.forName("io.github.lounode.ae2cs.common.machine.component.SidePolicy");
            var sides = container.getClass().getMethod("get", Class.class).invoke(container, sideType);
            sideType.getMethod("setAutoExport", boolean.class).invoke(sides, false);
            var noAccess = policyType.getField("NONE").get(null);
            for (var direction : Direction.values())
                sideType.getMethod("set", Direction.class, policyType).invoke(sides, direction, noAccess);
        } else {
            machine.getClass().getMethod("updateOutputSides", java.util.EnumSet.class).invoke(machine,
                    java.util.EnumSet.noneOf(appeng.api.orientation.RelativeSide.class));
            if(id.startsWith("ae2lt:"))
                machine.getClass().getMethod("setAutoExportEnabled", boolean.class).invoke(machine, false);
        }
    }
}
