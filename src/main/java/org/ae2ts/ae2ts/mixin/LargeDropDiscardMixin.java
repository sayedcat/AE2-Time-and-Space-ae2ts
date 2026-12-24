package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.entity.Entity;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class LargeDropDiscardMixin {
    @Inject(method="discard",at=@At("HEAD"),cancellable=true)
    private void consumed(CallbackInfo ci){
        if((Object)this instanceof LargeDrop drop&&drop.ae2ts$consumedWindow())ci.cancel();
    }
}
