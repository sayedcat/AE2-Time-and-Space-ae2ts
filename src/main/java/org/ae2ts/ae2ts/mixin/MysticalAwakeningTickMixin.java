package org.ae2ts.ae2ts.mixin;
import com.blakebr0.mysticalagriculture.tileentity.AwakeningAltarTileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.mystical.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="com.blakebr0.mysticalagriculture.tileentity.AwakeningAltarTileEntity",remap=false)
public abstract class MysticalAwakeningTickMixin {
 @Inject(method="tick",at=@At("HEAD"),cancellable=true)
 private static void before(Level level,BlockPos pos,BlockState state,AwakeningAltarTileEntity tile,CallbackInfo ci){
  if(!level.isClientSide&&!TimeAltarNative.beforeTick((TimeAltarHost)tile)){TimeAltarNative.afterTick((TimeAltarHost)tile);ci.cancel();}
 }
 @Inject(method="tick",at=@At("TAIL"))
 private static void after(Level level,BlockPos pos,BlockState state,AwakeningAltarTileEntity tile,CallbackInfo ci){if(!level.isClientSide)TimeAltarNative.afterTick((TimeAltarHost)tile);}
}
