package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="com.glodblock.github.extendedae.common.me.InscriberThread",remap=false)
public abstract class HyperExtendedPressMixin {
    @Unique private boolean ae2ts$finishing;
    @Unique private boolean ae2ts$enabled(){return HyperspacetimeCard.installed(OptionalWorkAdapters.field(this,"host"));}
    @ModifyVariable(method="lambda$tick$1",at=@At("STORE"),ordinal=0,require=1)
    private int ae2ts$speed(int speed){return ae2ts$enabled()?201:speed;}
    @Inject(method="tick",at=@At("RETURN"),require=1)
    private void ae2ts$finish(CallbackInfoReturnable<appeng.api.networking.ticking.TickRateModulation> ci){
        if(ae2ts$finishing||!ae2ts$enabled()||!Boolean.TRUE.equals(OptionalWorkAdapters.field(this,"smash")))return;
        ae2ts$finishing=true;try{if(OptionalWorkAdapters.number(this,"finalStep",0)<8){MachineReflection.set(this,"finalStep",7);MachineReflection.call(this,"tick");}MachineReflection.set(this,"finalStep",15);MachineReflection.call(this,"tick");}finally{ae2ts$finishing=false;}
    }
}
