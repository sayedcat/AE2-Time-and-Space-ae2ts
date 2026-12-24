package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.SignalGetter;
import org.ae2ts.ae2ts.vector.VectorSignals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SignalGetter.class)
public interface VectorSignalGetterMixin {
    @Inject(method={"getSignal","getDirectSignal"},at=@At("RETURN"),cancellable=true)
    private void ae2ts$signal(BlockPos pos,Direction side,CallbackInfoReturnable<Integer> cir){
        cir.setReturnValue(Math.max(cir.getReturnValueI(),VectorSignals.redstone((SignalGetter)this,pos)));
    }
    @Inject(method="hasNeighborSignal",at=@At("HEAD"),cancellable=true)
    private void ae2ts$receiver(BlockPos pos,CallbackInfoReturnable<Boolean> cir){
        if(VectorSignals.redstone((SignalGetter)this,pos)>0)cir.setReturnValue(true);
    }
}
