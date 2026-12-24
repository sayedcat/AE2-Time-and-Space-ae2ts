package org.ae2ts.ae2ts.mixin;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="com.brandon3055.draconicevolution.api.modules.entities.EnergyLinkEntity",remap=false)
public abstract class CollapseDraconicLinkMixin {
 @Shadow private java.util.Optional<net.minecraft.core.GlobalPos> linkedPos;
 @Inject(method="tick",at=@At("HEAD"),cancellable=true)
 private void stop(@org.spongepowered.asm.mixin.injection.Coerce Object context,CallbackInfo ci){try{
  if(linkedPos.filter(pos->pos.dimension().equals(org.ae2ts.ae2ts.dimension.TimeCollapseDimension.KEY)).isPresent()){ci.cancel();return;}
  if(context.getClass().getName().equals("com.brandon3055.draconicevolution.api.modules.lib.StackModuleContext")){
   var entity=(net.minecraft.world.entity.LivingEntity)context.getClass().getMethod("getEntity").invoke(context);
   if(entity!=null&&CollapseRules.inside(entity.level()))ci.cancel();
  }
 }catch(ReflectiveOperationException ex){throw new IllegalStateException("Cannot resolve Draconic module level",ex);}}
}
