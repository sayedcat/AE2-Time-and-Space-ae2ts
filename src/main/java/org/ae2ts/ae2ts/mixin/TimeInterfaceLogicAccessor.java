package org.ae2ts.ae2ts.mixin;

import appeng.helpers.InterfaceLogic;
import appeng.util.ConfigInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = InterfaceLogic.class, remap = false)
public interface TimeInterfaceLogicAccessor {
    @Mutable @Accessor("config") void ae2ts$setConfig(ConfigInventory inventory);
    @Mutable @Accessor("storage") void ae2ts$setStorage(ConfigInventory inventory);
    @Invoker("onConfigRowChanged") void ae2ts$configChanged();
    @Invoker("onStorageChanged") void ae2ts$storageChanged();
    @Invoker("isAllowedInStorageSlot") boolean ae2ts$allowed(int slot, appeng.api.stacks.AEKey key);
    @Invoker("updateStorage") boolean ae2ts$updateStorage();
}
