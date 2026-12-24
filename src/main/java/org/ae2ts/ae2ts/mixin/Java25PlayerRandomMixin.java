package org.ae2ts.ae2ts.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import org.ae2ts.ae2ts.compat.java25.SharedRandomGuard;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class Java25PlayerRandomMixin {
    @Shadow @Final protected RandomSource random;
    @Inject(method="<init>",at=@At("RETURN"))
    private void ae2ts$playerRandom(CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer) SharedRandomGuard.protect(random);
    }
}
