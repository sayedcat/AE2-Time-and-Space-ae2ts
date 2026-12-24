package org.ae2ts.ae2ts.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.compat.java25.SharedRandomGuard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
public abstract class Java25WorldRandomMixin {
    @Shadow @Final public RandomSource random;
    @Inject(method="<init>",at=@At("RETURN"))
    private void ae2ts$worldRandom(CallbackInfo ci) {
        if ((Object)this instanceof ServerLevel) SharedRandomGuard.protect(random);
    }
}
