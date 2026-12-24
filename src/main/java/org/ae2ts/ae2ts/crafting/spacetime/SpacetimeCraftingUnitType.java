package org.ae2ts.ae2ts.crafting.spacetime;

import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.world.item.Item;

public enum SpacetimeCraftingUnitType implements ICraftingUnitType {
    INSTANCE;
    @Override public long getStorageBytes() { return Long.MAX_VALUE; }
    // AE2 rejects >16 threads on a storage type; the cluster adapter supplies the full value.
    @Override public int getAcceleratorThreads() { return 0; }
    @Override public Item getItemFromType() { return SpacetimeCraftingRegistration.ITEM.get(); }
}
