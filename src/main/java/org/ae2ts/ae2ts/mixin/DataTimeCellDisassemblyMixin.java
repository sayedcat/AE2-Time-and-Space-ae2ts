package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.compat.TimeCellComponents;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.fish_dan_.data_energistics.common.item.cell.DigitalStorageCellItem",remap=false)
public abstract class DataTimeCellDisassemblyMixin {
    @Inject(method="getStorageComponent",at=@At("RETURN"),cancellable=true)
    private static void ae2ts$refund(ItemStack cell,CallbackInfoReturnable<ItemStack> cir){
        cir.setReturnValue(TimeCellComponents.refund(cell,cir.getReturnValue()));
    }
}
