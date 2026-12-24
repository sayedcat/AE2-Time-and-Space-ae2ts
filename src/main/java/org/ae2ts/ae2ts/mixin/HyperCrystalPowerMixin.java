package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.IManagedGridNode;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="io.github.lounode.ae2cs.common.block.entity.AENetworkedSelfPoweredBlockEntity",remap=false)
public abstract class HyperCrystalPowerMixin {
    @Inject(method="extractAEPower(DLappeng/api/config/Actionable;)D",at=@At("RETURN"),cancellable=true,require=1)
    private void ae2ts$gridPower(double amount,Actionable mode,CallbackInfoReturnable<Double> ci){
        if(!HyperspacetimeCard.installed(this)||ci.getReturnValue()>=amount)return;
        var node=(IManagedGridNode)MachineReflection.call(this,"getMainNode");
        if(node.getGrid()!=null)ci.setReturnValue(ci.getReturnValue()+node.getGrid().getEnergyService()
            .extractAEPower(amount-ci.getReturnValue(),mode,PowerMultiplier.ONE));
    }
}
