package org.ae2ts.ae2ts.meinterface;

import java.util.LinkedHashSet;
import java.util.List;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

final class MysticalCropProducts {
    private MysticalCropProducts() {}
    private static final String BASE = "com.blakebr0.mysticalagriculture.";
    private record Access(java.lang.reflect.Method crop, java.lang.reflect.Method essence,
            java.lang.reflect.Method seeds, java.lang.reflect.Field fertilizedChance, boolean inferium) {}
    private static final ClassValue<java.util.Optional<Access>> ACCESS = new ClassValue<>() {
        @Override protected java.util.Optional<Access> computeValue(Class<?> type) {
            boolean supported = false, inferium = false;
            for (var parent = type; parent != null; parent = parent.getSuperclass()) {
                supported |= parent.getName().equals(BASE + "block.MysticalCropBlock");
                inferium |= parent.getName().equals(BASE + "block.InferiumCropBlock");
            }
            if (!supported) return java.util.Optional.empty();
            try {
                var crop = type.getMethod("getCrop");
                var config = Class.forName(BASE + "config.ModConfigs", false, type.getClassLoader());
                return java.util.Optional.of(new Access(crop, crop.getReturnType().getMethod("getEssenceItem"),
                        crop.getReturnType().getMethod("getSeedsItem"),
                        config.getField("FERTILIZED_ESSENCE_DROP_CHANCE"), inferium));
            } catch (ReflectiveOperationException unsupportedVersion) {
                return java.util.Optional.empty();
            }
        }
    };

    /** Null means another crop; an unreadable MA definition never justifies payment. */
    static List<AEItemKey> products(Block block) {
        var access = ACCESS.get(block.getClass()).orElse(null);
        if (access == null) return null;
        try {
            var crop = access.crop.invoke(block);
            var result = new LinkedHashSet<AEItemKey>();
            add(result, access.essence.invoke(crop));
            add(result, access.seeds.invoke(crop));
            // Inferium's override never produces fertilized essence. A disabled
            // chance has no rare branch; secondary rolls only change quantities.
            if (!access.inferium) {
                var chance = access.fertilizedChance.get(null);
                var value = (Number) chance.getClass().getMethod("get").invoke(chance);
                if (value.doubleValue() > 0) {
                    var id = ResourceLocation.parse("mysticalagriculture:fertilized_essence");
                    if (BuiltInRegistries.ITEM.containsKey(id)) add(result, BuiltInRegistries.ITEM.get(id));
                }
            }
            return List.copyOf(result);
        } catch (ReflectiveOperationException | RuntimeException unsupportedVersion) {
            com.mojang.logging.LogUtils.getLogger().debug("Cannot enumerate MA crop {}", block, unsupportedVersion);
            return List.of();
        }
    }
    private static void add(LinkedHashSet<AEItemKey> result, Object value) {
        if (!(value instanceof Item item) || item == net.minecraft.world.item.Items.AIR)
            throw new IllegalArgumentException("Missing MA crop product");
        result.add(AEItemKey.of(item));
    }
}
