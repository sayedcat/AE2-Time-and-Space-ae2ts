package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKeyType;
import appeng.api.storage.MEStorage;
import appeng.parts.storagebus.StorageBusPart;
import org.ae2ts.ae2ts.compat.faa.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Map;

@Mixin(value=StorageBusPart.class,remap=false)
public abstract class ForbiddenEssenceStorageBusMixin {
    @Inject(method="findExternalStorages",at=@At("RETURN"))
    private void oneBalance(Map<AEKeyType,MEStorage> storages,CallbackInfo ci){
        if(storages.get(EssenceKeyType.INSTANCE) instanceof ForbiddenEssenceStorage)storages.remove(AEKeyType.fluids());
    }
}
