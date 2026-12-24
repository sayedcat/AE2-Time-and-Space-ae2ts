package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.magic.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="com.klikli_dev.occultism.common.ritual.Ritual",remap=false)
public abstract class OccultTimeResultMixin {
 @Inject(method="dropResult",at=@At("HEAD"),cancellable=true)
 private void result(net.minecraft.world.level.Level l,BlockPos p,com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity bowl,net.minecraft.world.entity.player.Player player,net.minecraft.world.item.ItemStack stack,boolean real,CallbackInfo ci){
  if(bowl instanceof TimeMagicHost h&&h.ae2ts$timeMagic().task&&real){TimeMagicNative.capture(h,stack);ci.cancel();}
 }
}
