package org.ae2ts.ae2ts.vector;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

public final class VectorBulkExtraction {
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();
    public static boolean active() { return Boolean.TRUE.equals(ACTIVE.get()); }
    public static ItemStack extract(IItemHandler handler, int slot, int amount, boolean simulate) {
        var previous = ACTIVE.get();
        ACTIVE.set(true);
        try { return handler.extractItem(slot, amount, simulate); }
        finally { if (previous == null) ACTIVE.remove(); else ACTIVE.set(previous); }
    }
    private VectorBulkExtraction() {}
}
