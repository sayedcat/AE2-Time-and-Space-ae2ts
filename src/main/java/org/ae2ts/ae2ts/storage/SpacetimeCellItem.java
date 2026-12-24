package org.ae2ts.ae2ts.storage;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import appeng.api.config.FuzzyMode;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.items.AEBaseItem;
import appeng.items.contents.CellConfig;
import appeng.items.storage.StorageCellTooltipComponent;
import appeng.util.ConfigInventory;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

public final class SpacetimeCellItem extends AEBaseItem implements ICellWorkbenchItem {
    public SpacetimeCellItem(Properties properties) { super(properties); }

    @Override public ConfigInventory getConfigInventory(ItemStack stack) {
        return CellConfig.create(Set.of(AEKeyType.items()), stack);
    }

    @Override public FuzzyMode getFuzzyMode(ItemStack stack) { return FuzzyMode.IGNORE_ALL; }
    @Override public void setFuzzyMode(ItemStack stack, FuzzyMode mode) {}

    @Override public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        var contents = getConfigInventory(stack).keySet().stream().limit(9)
                .map(key -> new GenericStack(key, 1)).toList();
        return Optional.of(new StorageCellTooltipComponent(List.of(), contents,
                getConfigInventory(stack).keySet().size() > contents.size(), false));
    }
}
