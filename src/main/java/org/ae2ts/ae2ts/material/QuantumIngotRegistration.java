package org.ae2ts.ae2ts.material;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class QuantumIngotRegistration {
    public static final DeferredItem<Item> SPATIAL_INGOT = Ae2ts.ITEMS.registerSimpleItem("spatial_ingot");
    public static final DeferredItem<Item> TIME_INGOT = Ae2ts.ITEMS.registerSimpleItem("time_ingot");

    public static void register() {
    }

    private QuantumIngotRegistration() {}
}
