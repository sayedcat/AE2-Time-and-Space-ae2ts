package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="cn.dancingsnow.neoecoae.blocks.entity.ECOIntegratedWorkingStationBlockEntity",remap=false)
public abstract class HyperEcoRecipeMixin {
    @Shadow public abstract int getMaxProcessingTime();

    @ModifyVariable(method={"lambda$tickingRequest$1","advanceStandaloneProcessing"},
            at=@At("STORE"),ordinal=0,require=1,allow=1)
    private int ae2ts$speed(int speed){
        return HyperspacetimeCard.installed(this)?Math.max(1,getMaxProcessingTime()):speed;
    }
}
