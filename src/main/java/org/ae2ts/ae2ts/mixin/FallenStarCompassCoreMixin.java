package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.equipment.compass.FallenStarCompassData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LevelChunk.class)
public abstract class FallenStarCompassCoreMixin {
 @Inject(method="setBlockState",at=@At("RETURN"))
 private void changed(BlockPos p,BlockState s,boolean moving,CallbackInfoReturnable<BlockState> ci){
  if(ci.getReturnValue()!=null&&FallenStarCompassData.isCore(ci.getReturnValue())&&!FallenStarCompassData.isCore(s)&&((LevelChunk)(Object)this).getLevel() instanceof ServerLevel level)FallenStarCompassData.get(level).changed(p,s);
 }
}
