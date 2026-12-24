package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LevelChunk.class)
public abstract class CollapseChunkPlacementMixin {
 @Inject(method="setBlockState",at=@At("HEAD"),cancellable=true)
 private void limit(BlockPos p,BlockState s,boolean moving,CallbackInfoReturnable<BlockState> ci){if(!s.isAir()&&CollapseRules.inside(((LevelChunk)(Object)this).getLevel())&&CollapseRules.outside(p))ci.setReturnValue(null);}
}
