package org.ae2ts.ae2ts.mixin;
import appeng.api.networking.GridFlags;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
@Mixin(appeng.me.GridNode.class)
public abstract class SpacetimeControllerNodeMixin {
 @Shadow @Final private java.util.EnumSet<GridFlags> flags;
 @Shadow public abstract Object getOwner();
 @Inject(method="getMaxChannels",at=@At("HEAD"))
 private void capacity(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> cir){
  if(getOwner() instanceof SpacetimeControllerEntity s){if(s.fallback())flags.remove(GridFlags.CANNOT_CARRY);else flags.add(GridFlags.CANNOT_CARRY);}
 }
 @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="setControllerRoute",at=@At(value="INVOKE",target="Lappeng/me/GridNode;getOwner()Ljava/lang/Object;"))
 private Object parent(appeng.me.GridNode node,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Object> original){Object owner=original.call(node);return owner instanceof SpacetimeControllerEntity s&&s.fallback()?node:owner;}
}
