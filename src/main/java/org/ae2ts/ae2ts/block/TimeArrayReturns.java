package org.ae2ts.ae2ts.block;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.crafting.execution.CraftingCpuLogic;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.crafting.amount.ExactCount;
import org.ae2ts.ae2ts.crafting.amount.ExactCpuJob;
import org.ae2ts.ae2ts.crafting.amount.ExactCpuState;
import org.ae2ts.ae2ts.storage.TimeCraftingAccess;

/** Stock left after cancellation. No job, link, module, or grid ownership is transferred. */
final class TimeArrayReturns {
    private static final String TAG = "TimeArrayReturns";
    private final LinkedHashMap<AEKey, ExactCount> stock = new LinkedHashMap<>();
    private final ListTag unresolved = new ListTag();

    boolean isEmpty() {
        return stock.isEmpty() && unresolved.isEmpty();
    }

    void collect(CraftingCpuLogic logic) {
        var inventory = logic.getInventory();
        for (var entry : inventory.list) {
            if (entry.getLongValue() > 0) {
                ExactCpuJob.add(stock, entry.getKey(), ExactCount.of(entry.getLongValue()));
            }
        }
        inventory.clear();
        // Cancellation stages only as much as fits in AE's long-valued inventory.
        if (logic instanceof ExactCpuState state && state.ae2ts$exactJob() != null) {
            var exact = state.ae2ts$exactJob();
            exact.inventory.forEach((key, count) -> ExactCpuJob.add(stock, key, count));
            exact.inventory.clear();
            state.ae2ts$exactJob(null);
        }
    }

    void retry(AccessPortBlockEntity port, IActionSource source) {
        if (stock.isEmpty() || !port.networkOnline()) return;
        var storage = port.mainNode().getGrid().getStorageService().getInventory();
        // Rotate blocked keys, and offer each at most once per pass even for amounts above Long.MAX_VALUE.
        int budget = Math.min(32, stock.size());
        for (int i = 0; i < budget; i++) {
            var entry = stock.firstEntry();
            var key = entry.getKey();
            long offer = entry.getValue().transferAmount(Long.MAX_VALUE);
            long accepted = TimeCraftingAccess.call(key, source,
                    () -> storage.insert(key, offer, Actionable.MODULATE, source));
            var left = accepted > 0 ? entry.getValue().subtract(accepted) : entry.getValue();
            if (left.isZero()) stock.remove(key);
            else stock.putLast(key, left);
            if (accepted > 0) port.setChanged();
        }
    }

    void save(CompoundTag tag, HolderLookup.Provider registries) {
        if (isEmpty()) return;
        var rows = unresolved.copy();
        stock.forEach((key, count) -> {
            var row = new CompoundTag();
            row.put("Key", key.toTagGeneric(registries));
            row.putString("Amount", count.encode());
            rows.add(row);
        });
        tag.put(TAG, rows);
    }

    void load(CompoundTag tag, HolderLookup.Provider registries) {
        stock.clear();
        unresolved.clear();
        for (var value : tag.getList(TAG, Tag.TAG_COMPOUND)) {
            var row = (CompoundTag) value;
            var key = AEKey.fromTagGeneric(registries, row.getCompound("Key"));
            if (key == null) {
                // A temporarily unavailable add-on must not erase its stored keys on the next save.
                unresolved.add(row.copy());
                continue;
            }
            var count = ExactCount.decode(row.getString("Amount"));
            if (count.signum() > 0) ExactCpuJob.add(stock, key, count);
        }
    }

    void dropPort(AccessPortBlockEntity port) {
        var stack = new ItemStack(port.getBlockState().getBlock());
        if (!isEmpty()) {
            var data = new CompoundTag();
            save(data, port.getLevel().registryAccess());
            BlockItem.setBlockEntityData(stack, port.getType(), data);
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.translatable("tooltip.ae2ts.time_array_returns", stock.size() + unresolved.size()))));
        }
        Block.popResource(port.getLevel(), port.getBlockPos(), stack);
        stock.clear();
        unresolved.clear();
    }
}
