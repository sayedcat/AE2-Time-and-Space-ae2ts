package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity",remap=false)
public abstract class OccultTimeBowlMixin extends com.klikli_dev.occultism.common.blockentity.SacrificialBowlBlockEntity implements TimeMagicHost {
    protected OccultTimeBowlMixin(BlockEntityType<?> t,BlockPos p,BlockState s){super(t,p,s);}

    @Unique private TimeMagicState ae2ts$magic;
    public TimeMagicState ae2ts$timeMagic(){if(ae2ts$magic==null)ae2ts$magic=new TimeMagicState(this);return ae2ts$magic;}
    @Inject(method="saveAdditional",at=@At("TAIL")) private void magicSave(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){ae2ts$timeMagic().write(tag,r,level!=null&&level.isClientSide);}
    @Inject(method="loadAdditional",at=@At("TAIL")) private void magicLoad(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){ae2ts$timeMagic().read(tag,r,level!=null&&level.isClientSide);}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){var tag=super.getUpdateTag(r);ae2ts$timeMagic().write(tag,r,true);return tag;}
    @Override public void setRemoved(){ae2ts$timeMagic().destroy();super.setRemoved();}

    @org.spongepowered.asm.mixin.gen.Invoker("restoreRemainingAdditionalIngredients") public abstract void ae2ts$refresh();
    @Inject(method="onChunkUnloaded",at=@At("HEAD")) private void unload(CallbackInfo ci){ae2ts$timeMagic().destroy();}
    @Inject(method="tick",at=@At("HEAD"),cancellable=true) private void before(CallbackInfo ci){if(!TimeMagicNative.beforeTick(this))ci.cancel();}
    @Inject(method="tick",at=@At("TAIL")) private void after(CallbackInfo ci){TimeMagicNative.afterTick(this);}
    @Inject(method="loadNetwork",at=@At("TAIL")) private void networkLoad(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){ae2ts$timeMagic().read(tag,r,true);}
    @Inject(method="saveNetwork",at=@At("RETURN")) private void networkSave(CompoundTag tag,HolderLookup.Provider r,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<CompoundTag> ci){ae2ts$timeMagic().write(ci.getReturnValue(),r,true);}
}
