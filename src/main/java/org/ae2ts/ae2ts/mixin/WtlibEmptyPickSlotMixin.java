package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets="de.mari_023.ae2wtlib.AE2wtlibEvents",remap=false)
public abstract class WtlibEmptyPickSlotMixin {
    @WrapOperation(method="pickBlock(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;)V",at=@At(value="INVOKE",target="Lappeng/api/storage/MEStorage;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private static long ae2ts$emptySlot(MEStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original){
        if(key==null&&amount==0)return 0;
        return original.call(storage,key,amount,mode,source);
    }
}
