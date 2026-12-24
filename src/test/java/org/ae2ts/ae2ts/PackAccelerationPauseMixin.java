package org.ae2ts.ae2ts.packtest.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Test-only isolation: the saved JDTE wand batch prevents the first world tick finishing. */
@Pseudo @Mixin(targets="com.jdte.common.manager.ExtendedTimeAccelerationManager",remap=false)
public abstract class PackAccelerationPauseMixin {
    @Inject(method="onServerTickPost",at=@At("HEAD"),cancellable=true,require=1)
    private static void pause(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event,CallbackInfo ci){if(Boolean.getBoolean("ae2ts.actualPack"))ci.cancel();}
}
