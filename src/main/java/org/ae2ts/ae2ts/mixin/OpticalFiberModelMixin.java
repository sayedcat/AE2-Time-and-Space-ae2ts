package org.ae2ts.ae2ts.mixin;

import java.util.List;
import appeng.client.render.cablebus.CableBusRenderState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.ae2ts.ae2ts.fiber.client.OpticalFiberTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.ae2ts.ae2ts.fiber.client.OpticalFiberRenderState;

@Mixin(targets="appeng.client.render.cablebus.CableBusBakedModel")
public abstract class OpticalFiberModelMixin {
    @Inject(method="addCableQuads",at=@At("RETURN"))
    private void texture(CableBusRenderState state,List<BakedQuad> quads,CallbackInfo ci) {
        OpticalFiberTextures.replace(state,quads);
    }
    @Inject(method="getParticleTextures",at=@At("RETURN"),cancellable=true)
    private void particles(CableBusRenderState state,CallbackInfoReturnable<List<TextureAtlasSprite>> cir) {
        if(state instanceof OpticalFiberRenderState)
            cir.setReturnValue(cir.getReturnValue().stream().map(OpticalFiberTextures::sprite).toList());
    }
}
