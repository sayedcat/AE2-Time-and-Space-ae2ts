package org.ae2ts.ae2ts.storage;

import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

public final class TimeStorageCellRegistration {
    private static final ICellHandler HANDLER = new ICellHandler() {
        @Override public boolean isCell(ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof TimeStorageCellItem;
        }
        @Override public StorageCell getCellInventory(ItemStack stack, ISaveProvider host) {
            return isCell(stack) ? new TimeStorageCellInventory(stack, host) : null;
        }
    };

    public static void register(IEventBus bus) {
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> StorageCells.addCellHandler(HANDLER)));
    }
    private TimeStorageCellRegistration() { }
}
