package org.ae2ts.ae2ts.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(appeng.me.Grid.class)
public abstract class SpacetimeControllerGridMixin {
 @Shadow @Final private com.google.common.collect.SetMultimap<Class<?>,appeng.api.networking.IGridNode> machines;
 @Inject(method="getMachineNodes",at=@At("HEAD"),cancellable=true)
 private void controllers(Class<?> type,CallbackInfoReturnable<Iterable<appeng.api.networking.IGridNode>> cir){
  if(type==appeng.blockentity.networking.ControllerBlockEntity.class){var nodes=new java.util.ArrayList<>(machines.get(type));nodes.addAll(machines.get(org.ae2ts.ae2ts.block.SpacetimeControllerEntity.class));cir.setReturnValue(nodes);}
 }
}
