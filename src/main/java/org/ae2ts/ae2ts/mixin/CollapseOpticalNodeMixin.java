package org.ae2ts.ae2ts.mixin;

import appeng.me.GridNode;
import appeng.api.networking.IGridNode;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.ae2ts.ae2ts.fiber.OpticalLightNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GridNode.class)
public abstract class CollapseOpticalNodeMixin {
    @Inject(method={"addConnection","removeConnection","setGrid"},at={@At("HEAD"),@At("RETURN")})
    private void topology(CallbackInfo ci){OpticalLightNetwork.topologyChanged();}
    @Inject(method={"getMaxChannels","getUsedChannels"},at=@At("HEAD"),cancellable=true)
    private void channels(CallbackInfoReturnable<Integer> cir){
        var node=(IGridNode)(Object)this;
        if(CollapseRules.inside(node.getLevel())&&!OpticalLightNetwork.of(node.getGrid()).illuminated(node.getGrid()))cir.setReturnValue(0);
    }
    @Inject(method="meetsChannelRequirements",at=@At("HEAD"),cancellable=true)
    private void channelRequirements(CallbackInfoReturnable<Boolean> cir){
        var node=(IGridNode)(Object)this;
        if(CollapseRules.inside(node.getLevel())&&!OpticalLightNetwork.of(node.getGrid()).illuminated(node.getGrid()))cir.setReturnValue(false);
    }
}
