package org.ae2ts.ae2ts.factory;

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

public record FactoryRecipe(List<GenericStack> inputs,List<GenericStack> outputs,int ticks,double aeEnergy) implements Recipe<SingleRecipeInput> {
    private static final Codec<List<GenericStack>> STACKS=GenericStack.CODEC.listOf(1,64);
    public static final MapCodec<FactoryRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        STACKS.fieldOf("inputs").forGetter(FactoryRecipe::inputs),STACKS.fieldOf("outputs").forGetter(FactoryRecipe::outputs),
        Codec.intRange(1,Integer.MAX_VALUE).fieldOf("ticks").forGetter(FactoryRecipe::ticks),
        Codec.doubleRange(0,Double.MAX_VALUE).fieldOf("ae_energy").forGetter(FactoryRecipe::aeEnergy)
    ).apply(i,FactoryRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf,FactoryRecipe> STREAM=StreamCodec.composite(
        GenericStack.STREAM_CODEC.apply(ByteBufCodecs.list(64)),FactoryRecipe::inputs,
        GenericStack.STREAM_CODEC.apply(ByteBufCodecs.list(64)),FactoryRecipe::outputs,
        ByteBufCodecs.VAR_INT,FactoryRecipe::ticks,ByteBufCodecs.DOUBLE,FactoryRecipe::aeEnergy,FactoryRecipe::new);
    public FactoryRecipe {
        inputs=List.copyOf(inputs);outputs=List.copyOf(outputs);
        if(inputs.isEmpty()||inputs.size()>64||outputs.isEmpty()||outputs.size()>64||ticks<1||!Double.isFinite(aeEnergy)||aeEnergy<0)throw new IllegalArgumentException("Invalid factory recipe");
        validate(inputs);validate(outputs);
    }
    private static void validate(List<GenericStack> stacks){
        var counts=new HashMap<AEKey,Long>();for(var stack:stacks){
            if(stack.amount()<=0)throw new IllegalArgumentException("Nonpositive factory amount");
            counts.merge(stack.what(),stack.amount(),Math::addExact);
        }
    }
    @Override public boolean matches(SingleRecipeInput input,Level level){return false;}
    @Override public ItemStack assemble(SingleRecipeInput input,HolderLookup.Provider registries){return getResultItem(registries);}
    @Override public ItemStack getResultItem(HolderLookup.Provider registries){return outputs.getFirst().what() instanceof AEItemKey item?item.toStack((int)Math.min(64,outputs.getFirst().amount())):ItemStack.EMPTY;}
    @Override public boolean canCraftInDimensions(int width,int height){return true;}
    @Override public boolean isSpecial(){return true;}
    @Override public RecipeSerializer<?> getSerializer(){return FactoryRegistration.SERIALIZER.get();}
    @Override public RecipeType<?> getType(){return FactoryRegistration.TYPE.get();}
    public static final class Serializer implements RecipeSerializer<FactoryRecipe>{
        @Override public MapCodec<FactoryRecipe> codec(){return CODEC;}
        @Override public StreamCodec<RegistryFriendlyByteBuf,FactoryRecipe> streamCodec(){return STREAM;}
    }
}
