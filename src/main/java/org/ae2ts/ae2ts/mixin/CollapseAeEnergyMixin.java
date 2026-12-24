package org.ae2ts.ae2ts.mixin;
import appeng.me.Grid;
import appeng.me.service.EnergyService;
import appeng.api.config.*;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.ae2ts.ae2ts.fiber.OpticalLightNetwork;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EnergyService.class)
public abstract class CollapseAeEnergyMixin {
 @Shadow @Final private Grid grid;
 @Unique private final java.util.Set<appeng.api.networking.IGridNode> ae2ts$restricted=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
 @Inject(method="addNode",at=@At("HEAD"))private void add(appeng.api.networking.IGridNode node,net.minecraft.nbt.CompoundTag data,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){OpticalLightNetwork.topologyChanged();if(CollapseRules.inside(node.getLevel()))ae2ts$restricted.add(node);}
 @Inject(method="removeNode",at=@At("HEAD"))private void remove(appeng.api.networking.IGridNode node,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){OpticalLightNetwork.topologyChanged();ae2ts$restricted.remove(node);}
 @Unique private boolean ae2ts$blocked(){return !ae2ts$restricted.isEmpty();}
 @Unique private boolean ae2ts$opticalLit;
 @Inject(method="extractAEPower",at=@At("HEAD"),cancellable=true)
 private void optical(double amount,Actionable mode,PowerMultiplier multiplier,CallbackInfoReturnable<Double> ci){
  if(ae2ts$blocked())ci.setReturnValue(OpticalLightNetwork.of(grid).extract(grid,amount,mode,multiplier));
 }
 @Inject(method="extractProviderPower",at=@At("HEAD"),cancellable=true)
 private void extract(CallbackInfoReturnable<Double> ci){if(ae2ts$blocked())ci.setReturnValue(0.0);}
 @Inject(method={"injectPower","injectProviderPower"},at=@At("HEAD"),cancellable=true)
 private void inject(double amount,Actionable mode,CallbackInfoReturnable<Double> ci){if(ae2ts$blocked())ci.setReturnValue(amount);}
 @Inject(method="onServerStartTick",at=@At("HEAD"))
 private void opticalState(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
  if(ae2ts$blocked()){
   boolean lit=OpticalLightNetwork.of(grid).illuminated(grid);
   if(lit!=ae2ts$opticalLit){ae2ts$opticalLit=lit;grid.getPathingService().repath();}
  }
 }
 @Inject(method="isNetworkPowered",at=@At("RETURN"),cancellable=true)
 private void powered(CallbackInfoReturnable<Boolean> ci){
  if(ae2ts$blocked()&&!OpticalLightNetwork.of(grid).illuminated(grid))ci.setReturnValue(false);
 }
}
