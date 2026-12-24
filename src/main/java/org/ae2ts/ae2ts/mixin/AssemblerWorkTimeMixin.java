package org.ae2ts.ae2ts.mixin;

import appeng.blockentity.crafting.MolecularAssemblerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MolecularAssemblerBlockEntity.class)
public abstract class AssemblerWorkTimeMixin {
    @Shadow private double progress;
    @Inject(method="userPower",at=@At("RETURN"))
    private void work(int elapsed,int bonus,double tax,CallbackInfoReturnable<Integer> cir) {
        var machine=(BlockEntity)(Object)this;
        if (WorkTimeCollection.watched(machine)) {
            long points=(long)Math.max(0, Math.min(100-progress,cir.getReturnValueI()));
            WorkTimeCollection.progressedMilliBuckets(machine,points*50);
        }
    }
}
