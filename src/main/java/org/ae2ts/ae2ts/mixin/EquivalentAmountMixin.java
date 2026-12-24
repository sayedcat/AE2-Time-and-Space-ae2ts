package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.crafting.CraftAmountMenu;
import org.ae2ts.ae2ts.crafting.amount.ExactCount;
import org.ae2ts.ae2ts.spatial.EquivalentMatter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=CraftAmountMenu.class,remap=false)
public abstract class EquivalentAmountMixin {
    @Inject(method="confirm",at=@At("HEAD"),cancellable=true)
    private void equivalent(int amount,boolean missing,boolean autoStart,CallbackInfo ci){
        if(amount>0&&EquivalentMatter.amount((CraftAmountMenu)(Object)this,ExactCount.of(amount),missing))ci.cancel();
    }
}
