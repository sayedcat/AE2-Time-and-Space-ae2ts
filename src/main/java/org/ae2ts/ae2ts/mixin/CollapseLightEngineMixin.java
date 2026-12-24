package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.ae2ts.ae2ts.lens.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(BlockLightEngine.class)
public abstract class CollapseLightEngineMixin {
 @WrapOperation(method={"getEmission","lambda$propagateLightSources$0"},at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;getLightEmission(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I"))
 private int emission(BlockState s,BlockGetter getter,BlockPos p,Operation<Integer> original){
  int relay=org.ae2ts.ae2ts.vector.VectorSignals.light(getter,p);
  if(getter instanceof Level l&&CollapseRules.inside(l)&&!s.is(LensRegistration.LIGHT.get())&&!LensBeam.lens(s)&&!LensBeam.post(s))return relay;
  return Math.max(original.call(s,getter,p),relay);
 }
}
