package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import org.ae2ts.ae2ts.meinterface.TimePartAttachedProduction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseSpawner.class)
public final class TimePartSpawnerMixin {
    @Inject(method="serverTick", at=@At("HEAD"), cancellable=true)
    private void ae2ts$stopSpawner(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        // A spawner minecart merely passing through the same position is not attached.
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity target
                && target.getSpawner() == (Object)this && TimePartAttachedProduction.frozen(level, pos)) ci.cancel();
    }
}
