package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.vector.work.WorkProgressObservers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets="net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
public abstract class WorkTimeTickerMixin {
    @WrapOperation(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/entity/BlockEntityTicker;tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void observe(BlockEntityTicker<BlockEntity> ticker,Level level,BlockPos pos,BlockState state,BlockEntity machine,Operation<Void> original) {
        if(org.ae2ts.ae2ts.vector.work.LightningWorkTicks.gridOwnsWork(machine)) {
            original.call(ticker,level,pos,state,machine);
            return;
        }
        org.ae2ts.ae2ts.crafting.PaidImmediateWork.begin(machine);
        org.ae2ts.ae2ts.dimension.CollapseRules.in(level, () -> org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(machine,
                // The native caller already validated this state. A second world lookup can
                // return void air while the client is unloading a chunk or changing worlds.
                () -> original.call(ticker,level,pos,state,machine),
                () -> {
                    if(machine.isRemoved()||level.getBlockEntity(pos)!=machine)return;
                    var currentState=level.getBlockState(pos);
                    if(machine.getType().isValid(currentState))original.call(ticker,level,pos,currentState,machine);
                }));
        org.ae2ts.ae2ts.crafting.PaidImmediateWork.end(machine);
        org.ae2ts.ae2ts.crafting.PaidImmediateWork.run(machine,()->{
            if(machine.isRemoved()||level.getBlockEntity(pos)!=machine)return;
            var current=level.getBlockState(pos);
            if(machine.getType().isValid(current))original.call(ticker,level,pos,current,machine);
        });
    }
}
