package org.ae2ts.ae2ts.transform;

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

public record TimeTransformRecipe(Ingredient ingredient, ItemStack result, int ticks) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<TimeTransformRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(TimeTransformRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(TimeTransformRecipe::result),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("ticks", 1200).forGetter(TimeTransformRecipe::ticks)
    ).apply(instance, TimeTransformRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, TimeTransformRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, TimeTransformRecipe::ingredient,
            ItemStack.STREAM_CODEC, TimeTransformRecipe::result,
            ByteBufCodecs.VAR_INT, TimeTransformRecipe::ticks, TimeTransformRecipe::new);

    @Override public boolean matches(SingleRecipeInput input, Level level) { return ingredient.test(input.item()); }
    @Override public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, ingredient); }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return TimeTransformRegistration.SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return TimeTransformRegistration.TYPE.get(); }

    public static final class Serializer implements RecipeSerializer<TimeTransformRecipe> {
        @Override public MapCodec<TimeTransformRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, TimeTransformRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
