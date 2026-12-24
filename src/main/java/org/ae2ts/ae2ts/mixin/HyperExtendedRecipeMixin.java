package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="com.glodblock.github.extendedae.util.RecipeExecutor",remap=false)
public abstract class HyperExtendedRecipeMixin {
    @Shadow @Final private int maxTime;
    @Unique private Object ae2ts$machine(){return OptionalWorkAdapters.field(this,"machine");}
    @ModifyVariable(method="execute",at=@At("HEAD"),argsOnly=true,ordinal=0,require=1)
    private int ae2ts$speed(int speed){var m=ae2ts$machine();return HyperspacetimeCard.installed(m)?Math.max(1,maxTime-OptionalWorkAdapters.number(m,"progress",0)):speed;}
    @Inject(method="execute",at=@At("HEAD"),require=1)
    private void ae2ts$find(int speed,boolean power,CallbackInfoReturnable<appeng.api.networking.ticking.TickRateModulation> ci){
        var m=ae2ts$machine();if(!HyperspacetimeCard.installed(m))return;var ctx=MachineReflection.call(m,"getContext");
        if(OptionalWorkAdapters.field(ctx,"currentRecipe")==null&&Boolean.TRUE.equals(MachineReflection.call(ctx,"shouldTick")))MachineReflection.call(ctx,"findRecipe");
    }
}
