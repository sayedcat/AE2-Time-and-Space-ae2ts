package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.faa.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Coerce;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Pseudo @Mixin(targets="com.stal111.forbidden_arcanus.common.block.entity.forge.HephaestusForgeBlockEntity",remap=false)
public abstract class ForbiddenTimeForgeMixin extends BlockEntity implements TimeForgeHost {
    protected ForbiddenTimeForgeMixin(BlockEntityType<?> t,BlockPos p,BlockState s){super(t,p,s);}
    @Unique private TimeForgeState ae2ts$forge;
    @Override public TimeForgeState ae2ts$timeForge(){if(ae2ts$forge==null)ae2ts$forge=new TimeForgeState(this);return ae2ts$forge;}
    @Inject(method="saveAdditional",at=@At("TAIL")) private void save(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){ae2ts$timeForge().write(tag,registries);}
    @Inject(method="loadAdditional",at=@At("TAIL")) private void load(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){ae2ts$timeForge().read(tag,registries);}
    @Inject(method="getUpdateTag",at=@At("RETURN")) private void clientTag(HolderLookup.Provider registries,CallbackInfoReturnable<CompoundTag> cir){
        // FAA renders via its explicit indicator/duration/main-item fields. Its server-only
        // active ritual must not be revalidated midway through client inventory loading.
        if(ae2ts$timeForge().infiltrated)cir.getReturnValue().remove("active_ritual");
    }
    @Inject(method="serverTick",at=@At("TAIL")) private static void tick(Level l,BlockPos p,BlockState s,@Coerce Object be,CallbackInfo ci){((TimeForgeHost)be).ae2ts$timeForge().tick();}
    /** The native 20/80-world-tick maintenance must not run 1024 times at the same timestamp. */
    @ModifyExpressionValue(method="serverTick",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getGameTime()J"))
    private static long maintenanceTime(long time,Level l,BlockPos p,BlockState s,@Coerce Object be){
        // Only the two periodic branches read time here. Inputs and real ritual ticks still execute in full.
        return org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.accelerating((BlockEntity)be)?-1L:time;
    }
    @Override public void setRemoved(){ae2ts$timeForge().destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){ae2ts$timeForge().destroy();super.onChunkUnloaded();}
}
