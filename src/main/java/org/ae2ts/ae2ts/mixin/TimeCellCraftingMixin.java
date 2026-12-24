package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import org.ae2ts.ae2ts.compat.TimeCellComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ShapedRecipe.class,ShapelessRecipe.class})
public abstract class TimeCellCraftingMixin {
    @Inject(method="assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",at=@At("RETURN"),cancellable=true)
    private void ae2ts$component(CraftingInput input,HolderLookup.Provider registries,CallbackInfoReturnable<ItemStack> cir){
        cir.setReturnValue(org.ae2ts.ae2ts.compat.CraftingComponentOrigins.assemble(input,TimeCellComponents.assembled(input,cir.getReturnValue()),registries));
    }
}
