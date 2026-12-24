package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKey;
import org.ae2ts.ae2ts.storage.cosmic.CosmicCounterScope;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="appeng.api.stacks.VariantCounter",remap=false)
public abstract class CosmicVariantCounterMixin {
    @Shadow public abstract long get(AEKey key);
    @Shadow public abstract void set(AEKey key,long amount);
    @Inject(method="add",at=@At("HEAD"),cancellable=true)
    private void cosmicPositiveOverflow(AEKey key,long amount,CallbackInfo ci){
        if(!CosmicCounterScope.active()||amount<=0)return;
        long current=get(key);
        if(current>=0&&amount>Long.MAX_VALUE-current){set(key,Long.MAX_VALUE);ci.cancel();}
    }
}
