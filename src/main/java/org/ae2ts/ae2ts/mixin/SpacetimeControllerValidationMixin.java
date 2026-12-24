package org.ae2ts.ae2ts.mixin;
import java.util.*;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.api.networking.pathing.ControllerState;
import org.ae2ts.ae2ts.block.SpacetimeControllerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(appeng.me.pathfinding.ControllerValidator.class)
public abstract class SpacetimeControllerValidationMixin {
 private static final ThreadLocal<Boolean> REENTER=ThreadLocal.withInitial(()->false);
 @Inject(method="calculateState",at=@At("HEAD"),cancellable=true)
 private static void validate(Collection<ControllerBlockEntity> all,CallbackInfoReturnable<ControllerState> cir){
  if(REENTER.get()||all.stream().noneMatch(c->c instanceof SpacetimeControllerEntity))return;
  REENTER.set(true);
  try{
   all.forEach(c->{if(c instanceof SpacetimeControllerEntity s)s.fallback(false);});
   var state=appeng.me.pathfinding.ControllerValidator.calculateState(all);
   if(state==ControllerState.CONTROLLER_CONFLICT){
    all.forEach(c->{if(c instanceof SpacetimeControllerEntity s)s.fallback(true);});
    state=appeng.me.pathfinding.ControllerValidator.calculateState(all.stream().filter(c->!(c instanceof SpacetimeControllerEntity)).toList());
   }
   cir.setReturnValue(state);
  }finally{REENTER.remove();}
 }
 @Inject(method="visitNode",at=@At("HEAD"),cancellable=true)
 private void skip(appeng.api.networking.IGridNode n,CallbackInfoReturnable<Boolean> cir){if(n.getOwner() instanceof SpacetimeControllerEntity s&&s.fallback())cir.setReturnValue(false);}
}
