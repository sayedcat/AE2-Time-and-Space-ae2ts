package org.ae2ts.ae2ts.mixin;
@org.spongepowered.asm.mixin.Mixin(appeng.me.service.TickManagerService.class)
public abstract class ControllerDeviceTickMixin {
 @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="unsafeTickingRequest")
 private appeng.api.networking.ticking.TickRateModulation sample(appeng.me.service.helpers.TickTracker tracker,int diff,com.llamalad7.mixinextras.injector.wrapoperation.Operation<appeng.api.networking.ticking.TickRateModulation> original){
  var node=tracker.getNode();if(!org.ae2ts.ae2ts.controller.DeviceTickSamples.enabled(node))return original.call(tracker,diff);
  long start=System.nanoTime();try{return original.call(tracker,diff);}finally{org.ae2ts.ae2ts.controller.DeviceTickSamples.record(node,System.nanoTime()-start);}
 }
}
