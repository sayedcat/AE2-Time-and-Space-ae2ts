package org.ae2ts.ae2ts.crafting.memory;

import appeng.api.stacks.AEItemKey;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The same recipe id can represent several wood types. Kept independent of JEI. */
public final class MemoryClient {
    private static final Map<AEItemKey, ResourceLocation> ROUTES = new HashMap<>();

    public static void sync(List<MemoryNetwork.Selection> selections) {
        ROUTES.clear();
        for (var entry : selections) ROUTES.put(AEItemKey.of(entry.output()), entry.recipe());
    }

    public static boolean remembered(ResourceLocation id, ItemStack stack) {
        return !stack.isEmpty() && id.equals(ROUTES.get(AEItemKey.of(stack)));
    }

    private MemoryClient() {}
}
