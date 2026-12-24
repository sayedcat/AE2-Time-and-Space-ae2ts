package org.ae2ts.ae2ts.mixin;

import appeng.blockentity.misc.InscriberBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.WorkTimeCollection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InscriberBlockEntity.class)
public abstract class InscriberWorkTimeMixin {
    @Shadow public abstract int getProcessingTime();
    @Shadow public abstract int getMaxProcessingTime();
    @Inject(method="setProcessingTime",at=@At("HEAD"))
    private void work(int value,CallbackInfo ci) {
        int delta=Math.min(value,getMaxProcessingTime())-getProcessingTime();
        if (delta>0) WorkTimeCollection.progressedMilliBuckets((BlockEntity)(Object)this,delta*250L);
    }
    @Inject(method="tickingRequest",at=@At(value="FIELD",target="Lappeng/blockentity/misc/InscriberBlockEntity;finalStep:I",opcode=181,ordinal=0,shift=At.Shift.AFTER))
    private void press(appeng.api.networking.IGridNode node,int elapsed,CallbackInfoReturnable<appeng.api.networking.ticking.TickRateModulation> ci) {
        WorkTimeCollection.progressed((BlockEntity)(Object)this,1);
    }
}
