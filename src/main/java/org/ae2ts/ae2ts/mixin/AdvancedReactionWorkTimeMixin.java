package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="net.pedroksl.advanced_ae.common.entities.ReactionChamberEntity",remap=false)
public abstract class AdvancedReactionWorkTimeMixin {
    @Shadow private int processingTime;
    @Inject(method="setProcessingTime",at=@At("HEAD"),require=0)
    private void work(int value,CallbackInfo ci) {
        int delta=Math.min(200,value)-processingTime;
        if(delta>0)WorkTimeCollection.progressedMilliBuckets((BlockEntity)(Object)this,delta*250L);
    }
}
