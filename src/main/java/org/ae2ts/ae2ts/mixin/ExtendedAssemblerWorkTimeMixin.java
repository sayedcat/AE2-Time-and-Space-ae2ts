package org.ae2ts.ae2ts.mixin;

import appeng.blockentity.AEBaseBlockEntity;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Also inherited by matrix crafting threads; each thread has independent progress. */
@Pseudo
@Mixin(targets="com.glodblock.github.extendedae.common.me.CraftingThread",remap=false)
public abstract class ExtendedAssemblerWorkTimeMixin {
    @Shadow @Final private AEBaseBlockEntity host;
    @Shadow private double progress;
    @Inject(method="userPower",at=@At("RETURN"),require=0)
    private void work(int elapsed,int bonus,double tax,CallbackInfoReturnable<Integer> cir) {
        if (WorkTimeCollection.watched(host)) {
            long points=(long)Math.max(0,Math.min(100-progress,cir.getReturnValueI()));
            WorkTimeCollection.progressedMilliBuckets(host,points*25);
        }
    }
}
