package org.ae2ts.ae2ts.mixin;

import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.BrainCpuBridge;
import org.ae2ts.ae2ts.BrainInterfaceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftingCPUCluster.class, remap = false)
public abstract class BrainCpuMixin implements BrainCpuBridge {
    @Unique private BrainInterfaceManager.RuntimeCpu ae2ts$host;
    @Override public BrainInterfaceManager.RuntimeCpu ae2ts$getHost() { return ae2ts$host; }
    @Override public void ae2ts$setHost(BrainInterfaceManager.RuntimeCpu host) { ae2ts$host = host; }

    @Inject(method="isBusy",at=@At("HEAD"),cancellable=true)
    private void damageBusy(CallbackInfoReturnable<Boolean> cir){if(ae2ts$host!=null&&ae2ts$host.damageBusy())cir.setReturnValue(true);}
    @Inject(method = "getNode", at = @At("HEAD"), cancellable = true)
    private void brainNode(CallbackInfoReturnable<IGridNode> cir) {
        if (ae2ts$host != null) cir.setReturnValue(ae2ts$host.node());
    }
    @Inject(method = "getLevel", at = @At("HEAD"), cancellable = true)
    private void brainLevel(CallbackInfoReturnable<Level> cir) {
        if (ae2ts$host != null) cir.setReturnValue(ae2ts$host.level());
    }
    @Inject(method = "getSrc", at = @At("HEAD"), cancellable = true)
    private void brainSource(CallbackInfoReturnable<IActionSource> cir) {
        if (ae2ts$host != null) cir.setReturnValue(ae2ts$host.source());
    }
    @Inject(method = "getAvailableStorage", at = @At("HEAD"), cancellable = true)
    private void brainStorage(CallbackInfoReturnable<Long> cir) {
        if (ae2ts$host != null) cir.setReturnValue(512L * 1024 * 1024);
    }
    @Inject(method = "getCoProcessors", at = @At("HEAD"), cancellable = true)
    private void brainParallel(CallbackInfoReturnable<Integer> cir) {
        // AE2 executes co-processors + 1 operations: 32 + 1 = 33 parallel operations.
        if (ae2ts$host != null) cir.setReturnValue(32);
    }
    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void brainName(CallbackInfoReturnable<Component> cir) {
        if (ae2ts$host != null) cir.setReturnValue(ae2ts$host.damageBusy()?Component.literal("人体工学 · 伤害转化（"+ae2ts$host.damageBytes()+" B）"):Component.translatable("cpu.ae2ts.ergonomic"));
    }
    @Inject(method = "markDirty", at = @At("HEAD"), cancellable = true)
    private void brainSave(CallbackInfo ci) {
        if (ae2ts$host != null) { ae2ts$host.save(); ci.cancel(); }
    }
    @Inject(method = "breakCluster", at = @At("HEAD"), cancellable = true)
    private void brainBreak(CallbackInfo ci) {
        if (ae2ts$host != null) ci.cancel();
    }
}
