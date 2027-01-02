package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.IGridNode;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.moakiee.thunderbolt.core.channel.BorrowedCapacityCalculator", remap = false)
public abstract class ThunderboltControllerTransitMixin {
    // Match AE2's path traversal: the fallback is an ordinary dense relay even
    // though its block entity still inherits from ControllerBlockEntity.
    @WrapOperation(method = {"discoverNetwork", "tryEnqueue", "solve"}, require = 0,
            at = @At(value = "INVOKE", target = "Lappeng/api/networking/IGridNode;getOwner()Ljava/lang/Object;"))
    private static Object ae2ts$transitOwner(IGridNode node, Operation<Object> original) {
        var owner = original.call(node);
        return owner instanceof SpacetimeControllerEntity s && s.fallback() ? node : owner;
    }
}
