package org.ae2ts.ae2ts.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.mystical.TimeAltarHost;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets={"com.blakebr0.mysticalagriculture.block.InfusionAltarBlock","com.blakebr0.mysticalagriculture.block.AwakeningAltarBlock"},remap=false)
public abstract class MysticalTimeAltarBlockMixin {
    @Inject(method="onRemove",at=@At("HEAD"))
    private void drops(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving,CallbackInfo ci){
        if(!state.is(next.getBlock())&&!level.isClientSide&&level.getBlockEntity(pos) instanceof TimeAltarHost host)host.ae2ts$timeAltar().drops();
    }
}
