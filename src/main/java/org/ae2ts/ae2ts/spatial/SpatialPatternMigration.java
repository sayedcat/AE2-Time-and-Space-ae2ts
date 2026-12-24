package org.ae2ts.ae2ts.spatial;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import appeng.helpers.patternprovider.PatternContainer;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class SpatialPatternMigration {
    public record Result(int moved, int skipped, int full) {}

    public static Result migrate(ServerPlayer player, AccessPortBlockEntity port) {
        if (player == null || port == null || port.getLevel() != player.level() || port.isRemoved()
                || !port.isSpatialPort() || player.distanceToSqr(port.getBlockPos().getCenter()) > 64
                || !SpatialAccess.mayEdit(player, port.getBlockPos()) || !port.spatial().online()) {
            if (player != null) player.displayClientMessage(Component.translatable("message.ae2ts.spatial.transfer_offline"), true);
            return new Result(0, 0, 0);
        }
        IGrid grid = port.mainNode().getGrid();
        if (grid == null) return new Result(0, 0, 0);

        var destinations = new ArrayList<SpatialModuleBlockEntity>();
        for (var offset : SpatialStructure.patternOffsets()) {
            var pos = port.getBlockPos().offset(offset);
            if (port.getLevel().getBlockEntity(pos) instanceof SpatialModuleBlockEntity module && module.isPattern())
                destinations.add(module);
        }
        destinations.sort(Comparator.comparingLong(module -> module.getBlockPos().asLong()));
        if (destinations.isEmpty()) return new Result(0, 0, 0);

        var containers = SpatialMigrationSources.collect(grid);

        int moved = 0, skipped = 0, full = 0;
        var sourceSeen = Collections.newSetFromMap(new IdentityHashMap<InternalInventory, Boolean>());
        for (var container : containers) {
            InternalInventory source = container.inventory();
            if (source == null || !sourceSeen.add(source)) continue;
            for (int slot = source.size() - 1; slot >= 0; slot--) {
                ItemStack original = source.getStackInSlot(slot);
                if (original.isEmpty() || !SpatialPatternRules.accepts(original)) continue;
                try {
                    var details = PatternDetailsHelper.decodePattern(original, player.level());
                    if (!SpatialPatternRules.supports(details)) continue;
                } catch (RuntimeException malformed) { skipped++; continue; }

                boolean alreadyStored = destinations.stream().anyMatch(module -> contains(module.patterns, original));
                if (alreadyStored) {
                    // Keep the source untouched when the destination already has this pattern.
                    // Migration should never erase an existing network copy as a side effect.
                    skipped++;
                    continue;
                }
                SpatialModuleBlockEntity destination = null;
                int destinationSlot = -1;
                for (var module : destinations) {
                    int empty = emptySlot(module.patterns, original);
                    if (empty >= 0) { destination = module; destinationSlot = empty; break; }
                }
                if (destination == null) { full++; continue; }

                ItemStack one = original.copyWithCount(1);
                // Aggregated disk rows may be read-only; never insert a copy before proving extraction.
                ItemStack preview = source.extractItem(slot, 1, true);
                if (preview.getCount() != 1 || !ItemStack.isSameItemSameComponents(preview, one)) { skipped++; continue; }
                ItemStack remainder = destination.patterns.insertItem(destinationSlot, one, false);
                if (!remainder.isEmpty()) { skipped++; continue; }
                ItemStack removed = source.extractItem(slot, 1, false);
                if (removed.isEmpty() || !ItemStack.isSameItemSameComponents(removed, one)) {
                    destination.patterns.setItemDirect(destinationSlot, ItemStack.EMPTY);
                    skipped++;
                    continue;
                }
                moved++;
            }
        }
        port.spatial().invalidate();
        port.spatial().refresh();
        player.displayClientMessage(Component.translatable("message.ae2ts.spatial.transfer_result", moved, skipped, full), true);
        return new Result(moved, skipped, full);
    }

    private static boolean contains(InternalInventory inventory, ItemStack stack) {
        for (int i = 0; i < inventory.size(); i++)
            if (ItemStack.isSameItemSameComponents(inventory.getStackInSlot(i), stack)) return true;
        return false;
    }

    private static int emptySlot(InternalInventory inventory, ItemStack stack) {
        for (int i = 0; i < inventory.size(); i++)
            if (inventory.getStackInSlot(i).isEmpty() && inventory.isItemValid(i, stack)) return i;
        return -1;
    }

    private SpatialPatternMigration() {}
}
