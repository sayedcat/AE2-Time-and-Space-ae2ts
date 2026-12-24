package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlockEntity",remap=false)
public abstract class MalumTimeAltarMixin extends team.lodestar.lodestone.systems.blockentity.LodestoneBlockEntity implements TimeMagicHost {
    protected MalumTimeAltarMixin(BlockEntityType<?> t,BlockPos p,BlockState s){super(t,p,s);}

    @Unique private TimeMagicState ae2ts$magic;
    public TimeMagicState ae2ts$timeMagic(){if(ae2ts$magic==null)ae2ts$magic=new TimeMagicState(this);return ae2ts$magic;}
    @Inject(method="saveAdditional",at=@At("TAIL")) private void magicSave(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){ae2ts$timeMagic().write(tag,r,level!=null&&level.isClientSide);}
    @Inject(method="loadAdditional",at=@At("TAIL")) private void magicLoad(CompoundTag tag,HolderLookup.Provider r,CallbackInfo ci){ae2ts$timeMagic().read(tag,r,level!=null&&level.isClientSide);}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){var tag=super.getUpdateTag(r);ae2ts$timeMagic().write(tag,r,true);return tag;}
    @Override public void setRemoved(){ae2ts$timeMagic().destroy();super.setRemoved();}

    @org.spongepowered.asm.mixin.gen.Invoker("recalculateRecipes") public abstract void ae2ts$refresh();
    @Override public void onChunkUnloaded(){ae2ts$timeMagic().destroy();super.onChunkUnloaded();}
    @Inject(method="serverTick",at=@At("HEAD"),cancellable=true) private void before(net.minecraft.server.level.ServerLevel l,CallbackInfo ci){if(!TimeMagicNative.beforeTick(this))ci.cancel();}
    @Inject(method="serverTick",at=@At("TAIL")) private void after(net.minecraft.server.level.ServerLevel l,CallbackInfo ci){TimeMagicNative.afterTick(this);}
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="craft",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean result(net.minecraft.server.level.ServerLevel l,net.minecraft.world.entity.Entity e,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original){if(ae2ts$timeMagic().task&&e instanceof net.minecraft.world.entity.item.ItemEntity item){TimeMagicNative.capture(this,item.getItem());return true;}return original.call(l,e);}
}
