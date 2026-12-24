package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.crafting.ICraftingCPU;
import appeng.menu.me.crafting.CraftingCPUMenu;
import org.ae2ts.ae2ts.crafting.SelectedCraftingCpu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = CraftingCPUMenu.class, remap = false)
public abstract class SelectedCraftingCpuMixin implements SelectedCraftingCpu,org.ae2ts.ae2ts.crafting.ImmediateExecutionMenu {
    @Unique private ICraftingCPU ae2ts$selectedCpu;
    @Unique @appeng.menu.guisync.GuiSync(30001) public boolean ae2ts$immediateAllowed;
    @Override public boolean ae2ts$canExecuteImmediately(){return ae2ts$immediateAllowed;}
    @org.spongepowered.asm.mixin.injection.Inject(method="broadcastChanges",at=@org.spongepowered.asm.mixin.injection.At("HEAD"))
    private void syncImmediate(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        if(!((CraftingCPUMenu)(Object)this).isClientSide())
            ae2ts$immediateAllowed=org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(ae2ts$selectedCpu);
    }
    @WrapMethod(method = "setCPU")
    private void rememberSelectedCpu(ICraftingCPU cpu, Operation<Void> original) {
        ae2ts$selectedCpu = cpu;
        ae2ts$immediateAllowed=false;
        original.call(cpu);
    }
    @Override public ICraftingCPU ae2ts$getSelectedCraftingCpu() { return ae2ts$selectedCpu; }
}
