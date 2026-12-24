package org.ae2ts.ae2ts.mixin;
import appeng.api.networking.IGridNode;
import appeng.me.service.helpers.TickTracker;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=TickTracker.class,remap=false)
public abstract class HyperTickRateMixin {
    @Shadow @Final private IGridNode node;
    @ModifyVariable(method="setCurrentRate",at=@At("HEAD"),argsOnly=true)
    private int ae2ts$one(int value){return node!=null&&HyperspacetimeCard.installed(node.getOwner())?1:value;}
    @Inject(method="getCurrentRate",at=@At("HEAD"),cancellable=true)
    private void ae2ts$rate(CallbackInfoReturnable<Integer> ci){if(node!=null&&HyperspacetimeCard.installed(node.getOwner()))ci.setReturnValue(1);}
    @Inject(method="getNextTick",at=@At("HEAD"),cancellable=true)
    private void ae2ts$next(CallbackInfoReturnable<Long> ci){if(node!=null&&HyperspacetimeCard.installed(node.getOwner()))ci.setReturnValue(((TickTracker)(Object)this).getLastTick()+1);}
}
