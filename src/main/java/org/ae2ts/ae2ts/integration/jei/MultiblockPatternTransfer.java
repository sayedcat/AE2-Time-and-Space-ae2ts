package org.ae2ts.ae2ts.integration.jei;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import appeng.api.stacks.*;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.machine.CountedPatternTransfer;

public final class MultiblockPatternTransfer {
    public static <R> void register(IRecipeTransferRegistration registration,RecipeType<R> type,
            Supplier<Map<Block,Integer>> materials,Supplier<ItemStack> controller){
        register(registration,type,recipe->materials.get(),controller);
    }
    public static <R> void register(IRecipeTransferRegistration registration,RecipeType<R> type,
            Function<R,Map<Block,Integer>> materials,Supplier<ItemStack> controller){
        new CountedPatternTransfer<R>(type,
                recipe->materials.apply(recipe).entrySet().stream()
                        .sorted(Comparator.comparing(e->BuiltInRegistries.BLOCK.getKey(e.getKey()).toString()))
                        .map(e->List.of(new GenericStack(AEItemKey.of(e.getKey()),e.getValue()))).toList(),
                recipe->List.of(new GenericStack(AEItemKey.of(controller.get()),1))).register(registration);
    }
    private MultiblockPatternTransfer(){}
}
