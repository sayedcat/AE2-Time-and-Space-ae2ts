package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.compat.create.TimeCrafterHost;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock",remap=false)
public abstract class CreateTimeCrafterBlockMixin {
    @Inject(method="onRemove",at=@At("HEAD"))
    private void drops(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving,CallbackInfo ci){
        if(!state.is(next.getBlock())&&!moving&&level.getBlockEntity(pos) instanceof TimeCrafterHost host)host.ae2ts$timeCrafter().drops();
    }
}
