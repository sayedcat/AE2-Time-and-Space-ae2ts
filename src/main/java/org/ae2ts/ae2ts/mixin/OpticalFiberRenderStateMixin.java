package org.ae2ts.ae2ts.mixin;

import appeng.parts.CableBusContainer;
import appeng.api.parts.IPart;
import appeng.client.render.cablebus.CableBusRenderState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.ae2ts.ae2ts.fiber.OpticalFiberPart;
import org.ae2ts.ae2ts.fiber.client.OpticalFiberRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CableBusContainer.class)
public abstract class OpticalFiberRenderStateMixin {
    @Shadow public abstract IPart getPart(net.minecraft.core.Direction side);
    @ModifyExpressionValue(method="getRenderState",at=@At(value="NEW",target="appeng/client/render/cablebus/CableBusRenderState"))
    private CableBusRenderState optical(CableBusRenderState original) {
        return getPart(null) instanceof OpticalFiberPart ? new OpticalFiberRenderState() : original;
    }
}
