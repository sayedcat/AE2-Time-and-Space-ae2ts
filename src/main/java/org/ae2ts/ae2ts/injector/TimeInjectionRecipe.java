package org.ae2ts.ae2ts.injector;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public record TimeInjectionRecipe(Ingredient ingredient, ItemStack result, int ticks) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<TimeInjectionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(TimeInjectionRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(TimeInjectionRecipe::result),
            Codec.intRange(1, 32767).fieldOf("ticks").forGetter(TimeInjectionRecipe::ticks)
    ).apply(instance, TimeInjectionRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, TimeInjectionRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, TimeInjectionRecipe::ingredient,
            ItemStack.STREAM_CODEC, TimeInjectionRecipe::result,
            ByteBufCodecs.VAR_INT, TimeInjectionRecipe::ticks, TimeInjectionRecipe::new);
    @Override public boolean matches(SingleRecipeInput input, Level level) { return ingredient.test(input.item()); }
    @Override public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, ingredient); }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return TimeInjectorRegistration.SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return TimeInjectorRegistration.RECIPE_TYPE.get(); }
    public static final class Serializer implements RecipeSerializer<TimeInjectionRecipe> {
        @Override public MapCodec<TimeInjectionRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, TimeInjectionRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
