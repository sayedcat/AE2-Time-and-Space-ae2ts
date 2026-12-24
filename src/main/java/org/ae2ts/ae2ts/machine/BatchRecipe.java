package org.ae2ts.ae2ts.machine;

import java.util.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public record BatchRecipe(String machine,List<Input> inputs,ItemStack result,int ticks,double energy,long time) implements Recipe<SingleRecipeInput> {
    public record Input(Ingredient ingredient,int count) {
        public static final Codec<Input> CODEC=RecordCodecBuilder.create(i->i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Input::ingredient),
                Codec.intRange(1,100000).fieldOf("count").forGetter(Input::count)).apply(i,Input::new));
        public static final StreamCodec<RegistryFriendlyByteBuf,Input> STREAM=StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC,Input::ingredient,ByteBufCodecs.VAR_INT,Input::count,Input::new);
    }
    private static final Codec<ItemStack> RESULT=RecordCodecBuilder.create(i->i.group(
            ItemStack.SINGLE_ITEM_CODEC.fieldOf("item").forGetter(s->s.copyWithCount(1)),
            Codec.intRange(1,65536).fieldOf("count").forGetter(ItemStack::getCount)).apply(i,ItemStack::copyWithCount));
    public static final MapCodec<BatchRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Codec.STRING.fieldOf("machine").forGetter(BatchRecipe::machine),
            Input.CODEC.listOf(1,9).fieldOf("inputs").forGetter(BatchRecipe::inputs),
            RESULT.fieldOf("result").forGetter(BatchRecipe::result),
            Codec.intRange(1,32767).fieldOf("ticks").forGetter(BatchRecipe::ticks),
            Codec.doubleRange(0,Double.MAX_VALUE).fieldOf("energy").forGetter(BatchRecipe::energy),
            Codec.LONG.validate(v->v>=0?DataResult.success(v):DataResult.error(()->"Negative time")).optionalFieldOf("time_mb",0L).forGetter(BatchRecipe::time)
    ).apply(i,BatchRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf,BatchRecipe> STREAM=StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,BatchRecipe::machine,Input.STREAM.apply(ByteBufCodecs.list(9)),BatchRecipe::inputs,
            ItemStack.STREAM_CODEC,BatchRecipe::result,ByteBufCodecs.VAR_INT,BatchRecipe::ticks,
            ByteBufCodecs.DOUBLE,BatchRecipe::energy,ByteBufCodecs.VAR_LONG,BatchRecipe::time,BatchRecipe::new);
    public BatchRecipe {
        inputs=List.copyOf(inputs);result=result.copy();
        if(!Set.of("injector","engraver","assembly").contains(machine)||inputs.isEmpty()||inputs.size()>9
                ||inputs.stream().anyMatch(i->i.count()<1||i.count()>(machine.equals("assembly")?100000:65536))
                ||result.isEmpty()||result.getCount()>65536||ticks<1||ticks>32767||!Double.isFinite(energy)||energy<0||time<0)
            throw new IllegalArgumentException("Invalid batch recipe");
    }
    @Override public boolean matches(SingleRecipeInput input,Level level){return false;}
    @Override public ItemStack assemble(SingleRecipeInput input,HolderLookup.Provider r){return result.copy();}
    @Override public ItemStack getResultItem(HolderLookup.Provider r){return result.copy();}
    @Override public boolean canCraftInDimensions(int w,int h){return true;}
    @Override public boolean isSpecial(){return true;}
    @Override public RecipeSerializer<?> getSerializer(){return BatchRegistration.SERIALIZER.get();}
    @Override public RecipeType<?> getType(){return BatchRegistration.TYPE.get();}
    public static final class Serializer implements RecipeSerializer<BatchRecipe> {
        public MapCodec<BatchRecipe> codec(){return CODEC;}
        public StreamCodec<RegistryFriendlyByteBuf,BatchRecipe> streamCodec(){return STREAM;}
    }
}
