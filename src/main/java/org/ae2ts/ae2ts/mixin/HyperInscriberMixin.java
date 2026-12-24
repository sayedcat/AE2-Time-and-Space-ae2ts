package org.ae2ts.ae2ts.mixin;

import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=InscriberBlockEntity.class,remap=false)
public abstract class HyperInscriberMixin {
    @Shadow private int finalStep;
    @Shadow public abstract boolean isSmash();
    @Shadow public abstract TickRateModulation tickingRequest(IGridNode node,int elapsed);
    @Unique private boolean ae2ts$finishing;
    @ModifyVariable(method="lambda$tickingRequest$1",at=@At("STORE"),ordinal=0,require=1)
    private int ae2ts$wholeRecipe(int speed){return HyperspacetimeCard.installed(this)?201:speed;}
    @Inject(method="tickingRequest",at=@At("RETURN"))
    private void ae2ts$finishPress(IGridNode node,int elapsed,CallbackInfoReturnable<TickRateModulation> ci){
        if(ae2ts$finishing||!HyperspacetimeCard.installed(this)||!isSmash())return;
        ae2ts$finishing=true;
        try{if(finalStep<8){finalStep=7;tickingRequest(node,0);}finalStep=15;tickingRequest(node,0);}finally{ae2ts$finishing=false;}
    }
}
