package org.ae2ts.ae2ts.compat.faa;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import java.util.ArrayList;
import java.util.List;

public final class ForbiddenSpawnerProducts {
    private static final ResourceLocation SCRAP = ResourceLocation.fromNamespaceAndPath("forbidden_arcanus", "spawner_scrap");
    private ForbiddenSpawnerProducts() {}

    public static List<GenericStack> batch(int units) {
        if (!ModList.get().isLoaded("forbidden_arcanus")) return List.of();
        int essence, scrap;
        switch (units) {
            case 2048 -> { essence = 10; scrap = 1; }
            case 4096 -> { essence = 150; scrap = 10; }
            case 8192 -> { essence = 2000; scrap = 100; }
            default -> { return List.of(); }
        }
        var item = BuiltInRegistries.ITEM.get(SCRAP);
        if (item == Items.AIR) return List.of();
        var products = new ArrayList<GenericStack>(5);
        for (var key : EssenceKey.VALUES) products.add(new GenericStack(key, essence));
        products.add(new GenericStack(AEItemKey.of(item), scrap));
        return List.copyOf(products);
    }
}
