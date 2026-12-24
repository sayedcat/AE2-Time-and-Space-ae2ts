package org.ae2ts.ae2ts.mixin;
@org.spongepowered.asm.mixin.Mixin(value=appeng.crafting.execution.CraftingCpuLogic.class,remap=false)
public abstract class BrainDamageAdmissionMixin {
 @org.spongepowered.asm.mixin.injection.Inject(method="trySubmitJob",at=@org.spongepowered.asm.mixin.injection.At("HEAD"),cancellable=true)
 private void reject(appeng.api.networking.IGrid grid,appeng.api.networking.crafting.ICraftingPlan plan,appeng.api.networking.security.IActionSource source,appeng.api.networking.crafting.ICraftingRequester requester,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<appeng.api.networking.crafting.ICraftingSubmitResult> cir){
  var cpu=((CraftingCpuLogicAccessor)this).ae2ts$getCluster();
  if((Object)cpu instanceof org.ae2ts.ae2ts.BrainCpuBridge bridge&&bridge.ae2ts$getHost()!=null&&bridge.ae2ts$getHost().damageBusy())cir.setReturnValue(appeng.crafting.execution.CraftingSubmitResult.CPU_BUSY);
 }
}
