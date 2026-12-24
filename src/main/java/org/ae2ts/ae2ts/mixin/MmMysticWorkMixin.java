package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.occultism.MysticProcessor",remap=false)
public abstract class MmMysticWorkMixin {
 @WrapOperation(method={"tick(Lnet/minecraft/server/level/ServerLevel;)V","processTick(Lnet/minecraft/server/level/ServerLevel;)V"},at=@At(value="INVOKE",target="Lnet/minecraft/nbt/CompoundTag;putInt(Ljava/lang/String;I)V"),require=1)
 private void work(net.minecraft.nbt.CompoundTag job,String key,int value,Operation<Void> original){int before=job.getInt(key),total=job.getInt("Duration");original.call(job,key,value);if(key.equals("Progress"))AddonWorkReports.progress(OptionalWorkAdapters.field(this,"owner"),before,value,total,total==1?1:160);}
}
