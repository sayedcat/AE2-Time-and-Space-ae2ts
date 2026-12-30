package org.ae2ts.ae2ts.integration.jei;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IBookmarkManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Only the eye button creates a marked ingredient bookmark. JEI owns its normal identity and order. */
public interface MemoryBookmark {
    ResourceLocation ae2ts$recipe();
    void ae2ts$recipe(ResourceLocation id);

    static void add(IBookmarkManager manager, ITypedIngredient<ItemStack> ingredient, ResourceLocation id) {
        var previous = Pending.ADD.get();
        try {
            Pending.ADD.set(new Pending(ingredient.getIngredient(), id));
            manager.add(ingredient);
        } finally {
            if (previous == null) Pending.ADD.remove();
            else Pending.ADD.set(previous);
        }
    }

    record Pending(ItemStack output, ResourceLocation id) {
        private static final ThreadLocal<Pending> ADD = new ThreadLocal<>();
    }

    static ResourceLocation creating(ITypedIngredient<?> ingredient) {
        var pending = Pending.ADD.get();
        if (pending == null) return null;
        return ingredient.getItemStack().filter(stack -> ItemStack.isSameItemSameComponents(stack, pending.output()))
                .isPresent() ? pending.id() : null;
    }

    static <T> MapCodec<T> withOrigin(MapCodec<T> original) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                original.forGetter((T bookmark) -> bookmark),
                ResourceLocation.CODEC.optionalFieldOf("ae2ts_memory_recipe").forGetter((T bookmark) ->
                        bookmark instanceof MemoryBookmark memory ? Optional.ofNullable(memory.ae2ts$recipe()) : Optional.empty())
        ).apply(instance, (bookmark, id) -> {
            if (bookmark instanceof MemoryBookmark memory) memory.ae2ts$recipe(id.orElse(null));
            return bookmark;
        }));
    }
}
