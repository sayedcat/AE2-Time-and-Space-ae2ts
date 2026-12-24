package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import org.ae2ts.ae2ts.compat.java25.SharedRandomGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LegacyRandomSource.class)
public abstract class Java25SharedRandomMixin implements SharedRandomGuard {
    @Unique private volatile boolean ae2ts$sharedRandom;
    @Override public void ae2ts$guardSharedRandom() { ae2ts$sharedRandom = true; }

    @WrapMethod(method="next")
    private int ae2ts$next(int bits,Operation<Integer> original) {
        if (!ae2ts$sharedRandom) return original.call(bits);
        synchronized (this) { return original.call(bits); }
    }

    @WrapMethod(method="setSeed")
    private void ae2ts$setSeed(long seed,Operation<Void> original) {
        if (!ae2ts$sharedRandom) { original.call(seed); return; }
        synchronized (this) { original.call(seed); }
    }

    @WrapMethod(method="nextGaussian")
    private double ae2ts$gaussian(Operation<Double> original) {
        if (!ae2ts$sharedRandom) return original.call();
        // The Gaussian cache shares the same lock, including reentrant calls to next().
        synchronized (this) { return original.call(); }
    }
}
