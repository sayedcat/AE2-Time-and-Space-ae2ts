package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.level.block.entity.BlockEntityType;
import org.ae2ts.ae2ts.block.AccessPortRegistration;
import org.ae2ts.ae2ts.hollow.HollowRegistration;
import org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium Extras' controller-point cut-off must defer to these renderers' structure bounds. */
@Mixin(BlockEntityType.class)
public abstract class GiantStructureDistanceMixin {
    @Inject(method="embPlus$isAllowed",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void ae2ts$wholeStructureDistance(CallbackInfoReturnable<Boolean> cir){
        Object type=this;
        if(type==AccessPortRegistration.ENTITY.get()||type==HollowRegistration.ENTITY.get()||type==UnificationSquareControllerRegistration.ENTITY.get())cir.setReturnValue(true);
    }
}
