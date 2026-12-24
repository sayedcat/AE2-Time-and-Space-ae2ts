package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.faa.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets="com.stal111.forbidden_arcanus.common.block.HephaestusForgeBlock",remap=false)
public abstract class ForbiddenTimeForgeBlockMixin {
    @Inject(method="onRemove",at=@At("HEAD")) private void drops(BlockState state,Level l,BlockPos p,BlockState next,boolean moving,CallbackInfo ci){
        if(!TimeForgeAccess.forge(next)&&l.getBlockEntity(p) instanceof TimeForgeHost host)host.ae2ts$timeForge().drops();
    }
}
