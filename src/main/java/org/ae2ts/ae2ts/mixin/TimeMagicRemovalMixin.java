package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.world.level.block.state.BlockBehaviour.class)
public abstract class TimeMagicRemovalMixin {
 @Inject(method="onRemove",at=@At("HEAD"))
 private void remove(BlockState old,net.minecraft.world.level.Level l,BlockPos p,BlockState next,boolean moving,CallbackInfo ci){
  if(!l.isClientSide&&!old.is(next.getBlock())&&l.getBlockEntity(p) instanceof TimeMagicHost h)h.ae2ts$timeMagic().drops();
 }
}
