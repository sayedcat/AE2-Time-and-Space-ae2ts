package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.WorkTimeCollection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity",remap=false)
public abstract class OccultismWorkTimeMixin {
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getGameTime()J"),require=0)
    private long ae2ts$machineClock(net.minecraft.world.level.Level level,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<Long> original) {
        return org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.machineTime((BlockEntity)(Object)this, original.call(level));
    }
    @Shadow public int currentTime;
    @Unique private int ae2ts$previousWork;
    @Inject(method="tick",at=@At("HEAD"),require=0)
    private void start(CallbackInfo ci) { ae2ts$previousWork=currentTime; }
    @Inject(method="tick",at=@At(value="FIELD",target="Lcom/klikli_dev/occultism/common/blockentity/GoldenSacrificialBowlBlockEntity;currentTime:I",opcode=181,shift=At.Shift.AFTER),require=0)
    private void advance(CallbackInfo ci) {
        long delta=(long)currentTime-ae2ts$previousWork;
        ae2ts$previousWork=currentTime;
        if(delta>0)WorkTimeCollection.progressed((BlockEntity)(Object)this,delta*20);
    }
}
