package org.ae2ts.ae2ts.mixin;
@org.spongepowered.asm.mixin.Mixin(appeng.me.service.PathingService.class)
public abstract class ControllerCableCostMixin {
 @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private appeng.me.Grid grid;
 @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="onServerEndTick")
 private void sample(com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
  if(!org.ae2ts.ae2ts.controller.DeviceTickSamples.manualActive(grid)){original.call();return;}
  long start=System.nanoTime();try{original.call();}finally{org.ae2ts.ae2ts.controller.DeviceTickSamples.cableWork(grid,System.nanoTime()-start);}
 }
}
