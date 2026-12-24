package org.ae2ts.ae2ts.mixin;

import appeng.recipes.game.StorageCellUpgradeRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import org.ae2ts.ae2ts.compat.TimeCellComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StorageCellUpgradeRecipe.class)
public abstract class TimeCellUpgradeMixin {
    @Inject(method="assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",at=@At("RETURN"),cancellable=true)
    private void ae2ts$newComponent(CraftingInput input,HolderLookup.Provider registries,CallbackInfoReturnable<ItemStack> cir){
        var recipe=(StorageCellUpgradeRecipe)(Object)this;
        for(int i=0;i<input.size();i++)if(input.getItem(i).is(recipe.getInputComponent())){
            cir.setReturnValue(TimeCellComponents.upgraded(cir.getReturnValue(),input.getItem(i)));return;
        }
    }
    @Inject(method="getRemainingItems(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/core/NonNullList;",at=@At("RETURN"))
    private void ae2ts$oldComponent(CraftingInput input,CallbackInfoReturnable<NonNullList<ItemStack>> cir){
        var recipe=(StorageCellUpgradeRecipe)(Object)this;
        for(int i=0;i<input.size();i++)if(input.getItem(i).is(recipe.getInputCell()))
            cir.getReturnValue().set(i,TimeCellComponents.refund(input.getItem(i),cir.getReturnValue().get(i)));
    }
}
