package org.ae2ts.ae2ts;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.meinterface.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeInterfaceReturnGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 1);
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT);
    private static final AEItemKey GOLD = AEItemKey.of(Items.GOLD_INGOT);

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void timeReturnBuffer(GameTestHelper h) { network(h, 0); }
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void catchupReturnBuffer(GameTestHelper h) { network(h, 1); }
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void surpassReturnBuffer(GameTestHelper h) { network(h, 2); }

    private static void network(GameTestHelper h, int variant) {
        var block = switch (variant) {
            case 0 -> TimeTechInterfaceRegistration.TIME_BLOCK.get();
            case 1 -> TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();
            default -> TimeTechInterfaceRegistration.SURPASS_BLOCK.get();
        };
        h.setBlock(1, 1, 1, appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS, block);
        h.runAtTickTime(100, () -> {
            var be = (TimeTechInterfaceBlockEntity) h.getBlockEntity(POS);
            var buffer = be.getReturnInventory();
            var grid = be.getMainNode().getGrid();
            h.assertTrue(be.getMainNode().isActive(), "Real interface node online");
            var received = new KeyCounter();
            long[] room = {0};
            long[] tickAmount = {0};
            grid.getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage() {
                @Override public Component getDescription() { return Component.literal("Bounded return test"); }
                @Override public long insert(AEKey key, long amount, Actionable mode, IActionSource source) {
                    long n = Math.min(amount, room[0]);
                    if (mode == Actionable.MODULATE) {
                        received.add(key, n); room[0] -= n; tickAmount[0] += n;
                    }
                    return n;
                }
                @Override public void getAvailableStacks(KeyCounter out) { out.addAll(received); }
            }));
            var automation = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), Direction.UP);
            int stockSlots = be.getStorage().size();
            h.assertTrue(automation.getSlots() == stockSlots + 9, "Appended nine real return slots");
            h.assertTrue(automation.insertItem(stockSlots, new ItemStack(Items.IRON_INGOT, 7), true).isEmpty()
                    && buffer.isEmpty(), "Simulation cannot change real buffer");
            h.assertTrue(automation.insertItem(stockSlots, new ItemStack(Items.IRON_INGOT, 7), false).isEmpty(),
                    "Adjacent automation inserts into return buffer");
            h.assertTrue(automation.extractItem(stockSlots, 7, false).isEmpty(), "Automation cannot extract returns");
            be.returnItemsToNetwork();
            h.assertTrue(buffer.getAmount(0) == 7 && received.get(IRON) == 0, "Full network keeps all seven items");
            room[0] = 3;
            be.returnItemsToNetwork();
            h.assertTrue(buffer.getAmount(0) == 4 && received.get(IRON) == 3, "Partial network space removes only accepted items");

            buffer.setStack(0, new GenericStack(IRON, Integer.MAX_VALUE));
            buffer.setStack(1, new GenericStack(GOLD, Integer.MAX_VALUE));
            var restored = new TimeTechInterfaceBlockEntity(be.getBlockPos(), be.getBlockState());
            restored.setLevel(h.getLevel());
            try {
                restored.loadWithComponents(be.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
                h.assertTrue(restored.getReturnInventory().getAmount(0) == Integer.MAX_VALUE
                        && restored.getReturnInventory().getAmount(1) == Integer.MAX_VALUE,
                        "Two int-max real item amounts survive save/load exactly");
                restored.returnItemsToNetwork();
                h.assertTrue(restored.getReturnInventory().getAmount(0) == Integer.MAX_VALUE,
                        "Offline node keeps persisted material");
            } finally { restored.setRemoved(); }

            var packedDrops = net.minecraft.world.level.block.Block.getDrops(be.getBlockState(), h.getLevel(),
                    be.getBlockPos(), be, null, new ItemStack(Items.IRON_PICKAXE));
            be.addAdditionalDrops(h.getLevel(), be.getBlockPos(), packedDrops);
            h.assertTrue(packedDrops.size() == 1 && packedDrops.getFirst().is(block.asItem()),
                    "Large buffer drops exactly one packed interface, not millions of entities or a duplicate block");
            var placed = new TimeTechInterfaceBlockEntity(be.getBlockPos(), be.getBlockState());
            placed.setLevel(h.getLevel());
            try {
                placed.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM, packedDrops.getFirst().getComponents(), null);
                h.assertTrue(placed.getReturnInventory().getAmount(0) == Integer.MAX_VALUE
                        && placed.getReturnInventory().getAmount(1) == Integer.MAX_VALUE,
                        "Re-placing the packed interface restores every real item");
            } finally { placed.setRemoved(); }

            room[0] = Long.MAX_VALUE;
            tickAmount[0] = 0;
            long before = received.get(IRON) + received.get(GOLD);
            // Let the registered block ticker run, rather than calling the method twice in a tick.
            h.runAfterDelay(1, () -> {
                h.assertTrue(tickAmount[0] == Integer.MAX_VALUE, "One real server tick moves exactly the shared int maximum");
                h.assertTrue(buffer.getAmount(0) + buffer.getAmount(1) == Integer.MAX_VALUE,
                        "All return slots share one tick budget");
                h.runAfterDelay(1, () -> {
                    h.assertTrue(buffer.isEmpty() && received.get(IRON) + received.get(GOLD)
                            == before + 2L * Integer.MAX_VALUE, "Next tick drains remainder without overflow or duplication");
                    // Guard a return callback routing into this same automation inventory.
                    buffer.setStack(0, new GenericStack(IRON, 8));
                    var generic = h.getLevel().getCapability(AECapabilities.GENERIC_INTERNAL_INV, be.getBlockPos(), Direction.UP);
                    buffer.returnToNetwork(new MEStorage() {
                        @Override public Component getDescription() { return Component.literal("Self route"); }
                        @Override public long insert(AEKey key, long n, Actionable mode, IActionSource src) {
                            return generic.insert(stockSlots + 1, key, n, mode);
                        }
                    }, IActionSource.empty());
                    h.assertTrue(buffer.getAmount(0) == 8 && buffer.getAmount(1) == 0, "Self insertion cannot delete or duplicate returns");
                    h.assertTrue(buffer.insert(1, GOLD, Long.MAX_VALUE, Actionable.SIMULATE) == Integer.MAX_VALUE,
                            "Long.MAX_VALUE insertion request cannot overflow");
                    var drops = new java.util.ArrayList<ItemStack>();
                    be.addAdditionalDrops(h.getLevel(), be.getBlockPos(), drops);
                    h.assertTrue(drops.stream().filter(s -> s.is(Items.IRON_INGOT)).mapToInt(ItemStack::getCount).sum() == 8,
                            "Breaking retains small buffer contents exactly");
                    be.clearContent();
                    h.assertTrue(buffer.isEmpty(), "Dismantle clears the dropped buffer once");
                    h.succeed();
                });
            });
        });
    }
}
