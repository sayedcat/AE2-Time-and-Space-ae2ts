package org.ae2ts.ae2ts.meinterface;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

public final class InterfaceFormRecipe extends ShapelessRecipe {
    private final Ingredient input;
    private final ItemStack output;
    public InterfaceFormRecipe(Ingredient input, ItemStack output) {
        super("", CraftingBookCategory.MISC, output, NonNullList.of(Ingredient.EMPTY, input));
        this.input = input;
        this.output = output;
    }
    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        var result = output.copy();
        for (int slot = 0; slot < input.size(); slot++) if (!input.getItem(slot).isEmpty()) {
            result.applyComponents(input.getItem(slot).getComponentsPatch());
            break;
        }
        return result;
    }
    @Override public RecipeSerializer<?> getSerializer() { return TimeTechInterfaceRegistration.FORM_SERIALIZER.get(); }
    public static final class Serializer implements RecipeSerializer<InterfaceFormRecipe> {
        private static final MapCodec<InterfaceFormRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(recipe -> recipe.input),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.output)
        ).apply(instance, InterfaceFormRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, InterfaceFormRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.input,
                ItemStack.STREAM_CODEC, recipe -> recipe.output, InterfaceFormRecipe::new);
        @Override public MapCodec<InterfaceFormRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, InterfaceFormRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
