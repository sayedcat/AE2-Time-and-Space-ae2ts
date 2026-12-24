package org.ae2ts.ae2ts.mixin;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo @Mixin(targets="net.pedroksl.advanced_ae.common.entities.ReactionChamberEntity",remap=false)
public abstract class HyperReactionMixin {
    @ModifyVariable(method="lambda$tickingRequest$1",at=@At("STORE"),ordinal=0,require=1)
    private int ae2ts$speed(int speed){return HyperspacetimeCard.installed(this)?Math.max(1,((Number)MachineReflection.call(this,"getMaxProcessingTime")).intValue()):speed;}
}
