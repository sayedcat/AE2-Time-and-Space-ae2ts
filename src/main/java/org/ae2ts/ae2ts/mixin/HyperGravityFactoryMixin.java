package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapoperation.*;

@Pseudo @Mixin(targets="com.lumina.ae2_gvt.blockentities.GravityFactoryBlockEntity",remap=false)
public abstract class HyperGravityFactoryMixin {
    @Shadow private int progress;
    @ModifyVariable(method="step",at=@At("STORE"),ordinal=0,require=1)
    private boolean ae2ts$last(boolean last){return HyperspacetimeCard.installed(this)||last;}
    @ModifyVariable(method="step",at=@At("STORE"),ordinal=1,require=1)
    private long ae2ts$remainingEnergy(long perStep,@Local(ordinal=0) long total,@Local(ordinal=0) int time){
        return HyperspacetimeCard.installed(this)?total-total/time*progress:perStep;
    }
    @WrapOperation(method="step",at=@At(value="FIELD",target="Lcom/lumina/ae2_gvt/blockentities/GravityFactoryBlockEntity;progress:I",opcode=181,ordinal=0),require=1)
    private void ae2ts$complete(@Coerce Object factory,int value,Operation<Void> original,@Local(ordinal=0) int time){
        original.call(factory,HyperspacetimeCard.installed(this)?time:value);
    }
    @ModifyConstant(method="drawPower",constant=@Constant(longValue=1000000L),require=1)
    private long ae2ts$input(long original){return HyperspacetimeCard.installed(this)?Integer.MAX_VALUE:original;}
}
