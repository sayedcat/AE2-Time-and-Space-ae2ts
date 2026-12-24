package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.compat.create.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity",remap=false)
public abstract class CreateTimeCrafterMixin implements TimeCrafterHost {
    @Unique private TimeCrafterState ae2ts$state;
    @Override public TimeCrafterState ae2ts$timeCrafter(){if(ae2ts$state==null)ae2ts$state=new TimeCrafterState(this);return ae2ts$state;}
    @Inject(method="write",at=@At("TAIL"))
    private void save(CompoundTag tag,HolderLookup.Provider registries,boolean packet,CallbackInfo ci){ae2ts$timeCrafter().write(tag,registries,packet);}
    @Inject(method="read",at=@At("RETURN"))
    private void load(CompoundTag tag,HolderLookup.Provider registries,boolean packet,CallbackInfo ci){ae2ts$timeCrafter().read(tag,registries,packet);}
    @Inject(method="tick",at=@At("TAIL"))
    private void tick(CallbackInfo ci){ae2ts$timeCrafter().tick();}
    @Inject(method="tick",at=@At("HEAD"))
    private void taskTick(CallbackInfo ci){ae2ts$timeCrafter().task.tick();}
    @Inject(method="tryInsert",at=@At("HEAD"),cancellable=true)
    private void returnProducts(CallbackInfo ci){if(CreateCrafterAccess.tryReturn(getBlockEntity()))ci.cancel();}
    @Inject(method="invalidate",at=@At("HEAD"))
    private void unload(CallbackInfo ci){ae2ts$timeCrafter().destroy();}
    @Inject(method="checkCompletedRecipe",at=@At("HEAD"),cancellable=true)
    private void atomicFill(boolean powered,CallbackInfo ci){if(CreateCrafterAccess.filling())ci.cancel();}
}
