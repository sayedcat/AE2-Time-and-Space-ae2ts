package org.ae2ts.ae2ts.mixin;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.IActionSource;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=appeng.crafting.execution.CraftingCpuHelper.class,remap=false)
public class TimeCraftingInitialMixin {
 @WrapOperation(method="tryExtractInitialItems",at=@At(value="INVOKE",target="Lappeng/api/storage/MEStorage;extract(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
 private static long extract(MEStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original){return org.ae2ts.ae2ts.storage.TimeCraftingAccess.call(key,source,()->original.call(storage,key,amount,mode,source));}
 @WrapOperation(method="tryExtractInitialItems",at=@At(value="INVOKE",target="Lappeng/api/storage/MEStorage;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
 private static long refund(MEStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original){return org.ae2ts.ae2ts.storage.TimeCraftingAccess.call(key,source,()->original.call(storage,key,amount,mode,source));}
}
