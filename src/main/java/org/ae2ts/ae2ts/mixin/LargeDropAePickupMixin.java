package org.ae2ts.ae2ts.mixin;

import appeng.parts.automation.ItemPickupStrategy;
import net.minecraft.world.entity.item.ItemEntity;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=ItemPickupStrategy.class,remap=false)
public abstract class LargeDropAePickupMixin {
    @Inject(method="handleOverflow",at=@At("HEAD"),cancellable=true)
    private void withdraw(ItemEntity entity,int inserted,CallbackInfoReturnable<Boolean> cir){
        var drop=(LargeDrop)entity;
        if(!drop.ae2ts$hasReserve())return;
        if(inserted<=0){cir.setReturnValue(false);return;}
        drop.ae2ts$count(Math.max(0,drop.ae2ts$count()-inserted));
        if(drop.ae2ts$count()==0)entity.discard();
        cir.setReturnValue(true);
    }
}
