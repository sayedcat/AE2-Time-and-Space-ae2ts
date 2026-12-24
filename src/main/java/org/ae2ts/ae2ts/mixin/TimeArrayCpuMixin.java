package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.block.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CraftingCPUCluster.class,remap=false)
public abstract class TimeArrayCpuMixin implements TimeArrayCpuBridge {
    @Unique private TimeArrayCraftingCpu ae2ts$arrayHost;
    @Override public TimeArrayCraftingCpu ae2ts$arrayHost(){return ae2ts$arrayHost;}
    @Override public void ae2ts$arrayHost(TimeArrayCraftingCpu host){ae2ts$arrayHost=host;}
    @Inject(method="submitJob",at=@At("HEAD"),cancellable=true)
    private void split(appeng.api.networking.IGrid grid,appeng.api.networking.crafting.ICraftingPlan plan,
            IActionSource source,appeng.api.networking.crafting.ICraftingRequester requester,
            CallbackInfoReturnable<appeng.api.networking.crafting.ICraftingSubmitResult> cir){
        // A terminal may have selected an already-running split child. Route
        // that admission back through the shared pool. During pool admission
        // itself the child is marked submitting, allowing exactly one native
        // call through and preventing recursive re-routing.
        if(ae2ts$arrayHost!=null&&!ae2ts$arrayHost.isSubmitting())
            cir.setReturnValue(ae2ts$arrayHost.pool().submit(grid,plan,source,requester));
    }
    @Inject(method="getNode",at=@At("HEAD"),cancellable=true)
    private void node(CallbackInfoReturnable<IGridNode> cir){if(ae2ts$arrayHost!=null)cir.setReturnValue(ae2ts$arrayHost.node());}
    @Inject(method="getLevel",at=@At("HEAD"),cancellable=true)
    private void level(CallbackInfoReturnable<Level> cir){if(ae2ts$arrayHost!=null)cir.setReturnValue(ae2ts$arrayHost.port().getLevel());}
    @Inject(method="getSrc",at=@At("HEAD"),cancellable=true)
    private void source(CallbackInfoReturnable<IActionSource> cir){if(ae2ts$arrayHost!=null)cir.setReturnValue(ae2ts$arrayHost.source());}
    @Inject(method="isActive",at=@At("HEAD"),cancellable=true)
    private void active(CallbackInfoReturnable<Boolean> cir){if(ae2ts$arrayHost!=null)cir.setReturnValue(ae2ts$arrayHost.active());}
    @Inject(method="getAvailableStorage",at=@At("HEAD"),cancellable=true)
    private void memory(CallbackInfoReturnable<Long> cir){if(ae2ts$arrayHost!=null)cir.setReturnValue(ae2ts$arrayHost.memory());}
    @Inject(method="getCoProcessors",at=@At("HEAD"),cancellable=true)
    private void parallelism(CallbackInfoReturnable<Integer> cir){
        // AE's native executor adds one baseline operation. Never advertise or execute an extra operation.
        // The native API is int-valued and adds one using int arithmetic.
        // Keep the actual long parallelism in the host and avoid native overflow.
        if(ae2ts$arrayHost!=null)cir.setReturnValue((int)Math.min(Integer.MAX_VALUE-1L,Math.max(0,ae2ts$arrayHost.parallelism()-1)));
    }
    @Inject(method="getName",at=@At("HEAD"),cancellable=true)
    private void name(CallbackInfoReturnable<Component> cir){if(ae2ts$arrayHost!=null)cir.setReturnValue(ae2ts$arrayHost.name());}
    @Inject(method="markDirty",at=@At("HEAD"),cancellable=true)
    private void dirty(CallbackInfo ci){if(ae2ts$arrayHost!=null){ae2ts$arrayHost.dirty();ci.cancel();}}
    @Inject(method="breakCluster",at=@At("HEAD"),cancellable=true)
    private void broken(CallbackInfo ci){if(ae2ts$arrayHost!=null)ci.cancel();}
}
