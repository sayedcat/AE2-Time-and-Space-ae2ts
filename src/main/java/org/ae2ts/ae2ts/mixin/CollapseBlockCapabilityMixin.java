package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.*;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=BlockCapability.class,remap=false)
public abstract class CollapseBlockCapabilityMixin {
 @Inject(method="getCapability",at=@At("RETURN"),cancellable=true)
 private void protect(Level l,BlockPos p,BlockState s,BlockEntity be,Object context,CallbackInfoReturnable<Object> ci){ci.setReturnValue(CollapseRules.protect((BaseCapability<?,?>)(Object)this,ci.getReturnValue(),()->CollapseRules.inside(l)));}
}
