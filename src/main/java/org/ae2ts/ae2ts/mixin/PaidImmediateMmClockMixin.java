package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.crafting.PaidImmediateWork;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="com.appliedmoremachines.processing.MachineTime",remap=false)
public abstract class PaidImmediateMmClockMixin {
    @Inject(method="scheduled",at=@At("HEAD"),cancellable=true,require=0)
    private static void scheduled(BlockEntity b,Object duplicate,java.util.function.Supplier<?> tick,CallbackInfoReturnable<Object> ci){if(PaidImmediateWork.pumping(b))ci.setReturnValue(tick.get());}
    @Inject(method="enter",at=@At("HEAD"),cancellable=true,require=0)
    private static void enter(BlockEntity b,CallbackInfoReturnable<Boolean> ci){if(PaidImmediateWork.pumping(b))ci.setReturnValue(true);}
    @Inject(method="rate",at=@At("HEAD"),cancellable=true,require=0)
    private static void rate(CallbackInfoReturnable<Integer> ci){if(PaidImmediateWork.pumping())ci.setReturnValue(1);}
}
