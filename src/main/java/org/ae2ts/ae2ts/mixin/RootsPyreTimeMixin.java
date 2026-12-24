package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Pseudo @Mixin(targets="mysticmods.roots.blockentity.PyreBlockEntity",remap=false)
public abstract class RootsPyreTimeMixin extends mysticmods.roots.blockentity.template.UseDelegatedBlockEntity implements TimeMagicHost {
    protected RootsPyreTimeMixin(BlockEntityType<?> t,BlockPos p,BlockState s){super(t,p,s);}
    @Unique private TimeMagicState ae2ts$magic;
    public TimeMagicState ae2ts$timeMagic(){if(ae2ts$magic==null)ae2ts$magic=new TimeMagicState(this);return ae2ts$magic;}
    @Inject(method="saveAdditional",at=@At("TAIL")) private void save(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){var state=ae2ts$timeMagic();state.write(tag,r,level!=null&&level.isClientSide);if(state.task)tag.putString("last_recipe",state.recipe);}
    @Inject(method="loadAdditional",at=@At("TAIL")) private void load(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){ae2ts$timeMagic().read(tag,r,level!=null&&level.isClientSide);}
    @Override public void setRemoved(){ae2ts$timeMagic().destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){ae2ts$timeMagic().destroy();super.onChunkUnloaded();}
    @Inject(method="serverTick",at=@At("HEAD"),cancellable=true) private void before(net.minecraft.server.level.ServerLevel l,BlockPos p,BlockState s,CallbackInfo ci){if(!TimeMagicNative.beforeTick(this))ci.cancel();}
    @Inject(method="serverTick",at=@At("TAIL")) private void after(net.minecraft.server.level.ServerLevel l,BlockPos p,BlockState s,CallbackInfo ci){TimeMagicNative.afterTick(this);}
    // Native bound-inventory refill must not pull a second, unaccounted AE batch.
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="serverTick",at=@At(value="INVOKE",target="Lmysticmods/roots/blockentity/PyreBlockEntity;tryRefill(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean refill(mysticmods.roots.blockentity.PyreBlockEntity c,net.minecraft.server.level.ServerLevel l,BlockPos p,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original){return !RootsTimeAdapter.routing(this)&&original.call(c,l,p);}
}
