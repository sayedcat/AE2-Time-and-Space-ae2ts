package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.capabilities.*;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=EntityCapability.class,remap=false)
public abstract class CollapseEntityCapabilityMixin {
 @Inject(method="getCapability",at=@At("RETURN"),cancellable=true)
 private void protect(Entity entity,Object context,CallbackInfoReturnable<Object> ci){ci.setReturnValue(CollapseRules.protect((BaseCapability<?,?>)(Object)this,ci.getReturnValue(),()->CollapseRules.inside(entity.level())));}
}
