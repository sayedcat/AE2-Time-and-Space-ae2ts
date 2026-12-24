package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Level.class)
public abstract class CollapsePlacementMixin {
 @Inject(method="setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at=@At("HEAD"),cancellable=true)
 private void limit(BlockPos p,BlockState s,int flags,int recursion,CallbackInfoReturnable<Boolean> ci){if(!s.isAir()&&CollapseRules.inside((Level)(Object)this)&&CollapseRules.outside(p))ci.setReturnValue(false);}
}
