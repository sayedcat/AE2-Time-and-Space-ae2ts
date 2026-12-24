package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.helpers.externalstorage.GenericStackInv;
import org.ae2ts.ae2ts.substance.TimeKeyType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GenericStackInv.class, remap = false)
public abstract class GenericTimeStorageMixin {
    @Shadow @Final protected GenericStackInv.Mode mode;
    @Inject(method = "isSupportedType(Lappeng/api/stacks/AEKeyType;)Z", at = @At("HEAD"), cancellable = true)
    private void rejectTimeStorage(AEKeyType type, CallbackInfoReturnable<Boolean> cir) {
        if (type == TimeKeyType.INSTANCE && mode == GenericStackInv.Mode.STORAGE) cir.setReturnValue(false);
    }
    @Inject(method = "setStack", at = @At("HEAD"), cancellable = true)
    private void rejectDirectTimeStorage(int slot, GenericStack stack, CallbackInfo ci) {
        if (stack != null && stack.what().getType() == TimeKeyType.INSTANCE && mode == GenericStackInv.Mode.STORAGE)
            ci.cancel();
    }
}
