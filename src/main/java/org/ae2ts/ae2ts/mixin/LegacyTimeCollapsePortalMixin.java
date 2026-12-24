package org.ae2ts.ae2ts.mixin;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.dimension.portal.LegacyTimeCollapsePortal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityType.class)
public abstract class LegacyTimeCollapsePortalMixin {
    @Inject(method="create(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",at=@At("HEAD"),cancellable=true)
    private static void ae2ts$migrateField(CompoundTag tag,Level level,CallbackInfoReturnable<Optional<Entity>> ci) {
        if(!"ae2ts:time_collapse_portal".equals(tag.getString("id"))) return;
        if(level instanceof ServerLevel server) LegacyTimeCollapsePortal.schedule(server,tag);
        ci.setReturnValue(Optional.empty());
    }
}
