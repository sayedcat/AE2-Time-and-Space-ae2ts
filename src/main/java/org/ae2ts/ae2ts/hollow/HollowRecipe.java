package org.ae2ts.ae2ts.hollow;

import java.util.*;
import appeng.api.stacks.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public record HollowRecipe(List<GenericStack> inputs,List<GenericStack> outputs,int ticks,double aeEnergy) implements Recipe<SingleRecipeInput> {
    private static final Codec<List<GenericStack>> STACKS=GenericStack.CODEC.listOf(1,64);
    public static final MapCodec<HollowRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        STACKS.fieldOf("inputs").forGetter(HollowRecipe::inputs),STACKS.fieldOf("outputs").forGetter(HollowRecipe::outputs),
        Codec.intRange(1,Integer.MAX_VALUE).fieldOf("ticks").forGetter(HollowRecipe::ticks),
        Codec.doubleRange(0,Double.MAX_VALUE).fieldOf("ae_energy").forGetter(HollowRecipe::aeEnergy)
    ).apply(i,HollowRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf,HollowRecipe> STREAM=StreamCodec.composite(
        GenericStack.STREAM_CODEC.apply(ByteBufCodecs.list(64)),HollowRecipe::inputs,
        GenericStack.STREAM_CODEC.apply(ByteBufCodecs.list(64)),HollowRecipe::outputs,
        ByteBufCodecs.VAR_INT,HollowRecipe::ticks,ByteBufCodecs.DOUBLE,HollowRecipe::aeEnergy,HollowRecipe::new);
    public HollowRecipe {
        inputs=List.copyOf(inputs);outputs=List.copyOf(outputs);
        if(inputs.isEmpty()||inputs.size()>64||outputs.isEmpty()||outputs.size()>64||ticks<1||!Double.isFinite(aeEnergy)||aeEnergy<0)throw new IllegalArgumentException("Invalid hollow recipe");
        validate(inputs);validate(outputs);
    }
    private static void validate(List<GenericStack> stacks){
        var counts=new HashMap<AEKey,Long>();for(var stack:stacks){
            if(stack.amount()<=0)throw new IllegalArgumentException("Nonpositive hollow amount");
            counts.merge(stack.what(),stack.amount(),Math::addExact);
        }
    }
    @Override public boolean matches(SingleRecipeInput input,Level level){return false;}
    @Override public ItemStack assemble(SingleRecipeInput input,HolderLookup.Provider registries){return getResultItem(registries);}
    @Override public ItemStack getResultItem(HolderLookup.Provider registries){return outputs.getFirst().what() instanceof AEItemKey item?item.toStack((int)Math.min(64,outputs.getFirst().amount())):ItemStack.EMPTY;}
    @Override public boolean canCraftInDimensions(int width,int height){return true;}
    @Override public boolean isSpecial(){return true;}
    @Override public RecipeSerializer<?> getSerializer(){return HollowRegistration.SERIALIZER.get();}
    @Override public RecipeType<?> getType(){return HollowRegistration.TYPE.get();}
    public static final class Serializer implements RecipeSerializer<HollowRecipe>{
        @Override public MapCodec<HollowRecipe> codec(){return CODEC;}
        @Override public StreamCodec<RegistryFriendlyByteBuf,HollowRecipe> streamCodec(){return STREAM;}
    }
}
