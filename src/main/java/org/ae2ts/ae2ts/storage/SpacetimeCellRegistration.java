package org.ae2ts.ae2ts.storage;

import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpacetimeCellRegistration {
    public static final DeferredItem<SpacetimeCellItem> ITEM = Ae2ts.ITEMS.register("spacetime_cell",
            () -> new SpacetimeCellItem(new Item.Properties().stacksTo(1)));
    private static final ICellHandler HANDLER = new ICellHandler() {
        @Override public boolean isCell(ItemStack stack) { return stack.is(ITEM.get()); }
        @Override public StorageCell getCellInventory(ItemStack stack, ISaveProvider host) {
            return isCell(stack) ? new SpacetimeCellInventory(stack) : null;
        }
    };

    public static void register(IEventBus bus) {
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> StorageCells.addCellHandler(HANDLER)));
    }

    private SpacetimeCellRegistration() {}
}
