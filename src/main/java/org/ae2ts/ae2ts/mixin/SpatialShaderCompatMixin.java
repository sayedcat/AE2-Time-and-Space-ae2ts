package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.renderer.ShaderInstance;
import org.ae2ts.ae2ts.block.client.SpatialShaderCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShaderInstance.class)
public abstract class SpatialShaderCompatMixin {
    @Inject(method="iris$shouldSkipThis",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void ae2ts$spatialMaterial(CallbackInfoReturnable<Boolean> cir){
        String name=((ShaderInstance)(Object)this).getName();
        if(name.equals("ae2ts:time_array_rings")||name.equals("ae2ts:spatial_structure")||name.equals("ae2ts:spatial_effects")
                ||name.equals("ae2ts:hollow_structure")||name.equals("ae2ts:time_collapse_field")||name.equals("ae2ts:lens_beam")
                ||name.equals("ae2ts:ripper_core"))
            cir.setReturnValue(SpatialShaderCompat.shadowPass());
    }
}
