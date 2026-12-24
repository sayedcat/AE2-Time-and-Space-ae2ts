package org.ae2ts.ae2ts.mixin;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Pseudo @Mixin(targets={"com.extendedae_plus.content.crystal.SuperCrystalAssemblerBlockEntity","com.extendedae_plus.content.cutter.SuperCircuitCutterBlockEntity"},remap=false)
public abstract class HyperSuperRecipeMixin {
    @ModifyExpressionValue(method="tickingRequest",at=@At(value="INVOKE",target="Lcom/extendedae_plus/content/crystal/SuperCrystalAssemblerBlockEntity;speedFor(I)I"),require=0)
    private int ae2ts$speed(int speed){return HyperspacetimeCard.installed(this)?200:speed;}
    @ModifyExpressionValue(method="tickingRequest",at=@At(value="INVOKE",target="Lcom/extendedae_plus/content/cutter/SuperCircuitCutterBlockEntity;speedFor(I)I"),require=0)
    private int ae2ts$cutterSpeed(int speed){return HyperspacetimeCard.installed(this)?200:speed;}
}
