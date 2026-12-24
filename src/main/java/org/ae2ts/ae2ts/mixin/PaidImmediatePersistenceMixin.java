package org.ae2ts.ae2ts.mixin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.crafting.PaidImmediateWork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BlockEntity.class)
public abstract class PaidImmediatePersistenceMixin {
    @Inject(method="saveWithoutMetadata",at=@At("RETURN"))
    private void save(HolderLookup.Provider lookup,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<CompoundTag> ci){PaidImmediateWork.save((BlockEntity)(Object)this,ci.getReturnValue());}
    @Inject(method="loadWithComponents",at=@At("TAIL"))
    private void load(CompoundTag tag,HolderLookup.Provider lookup,CallbackInfo ci){PaidImmediateWork.load((BlockEntity)(Object)this,tag);}
}
