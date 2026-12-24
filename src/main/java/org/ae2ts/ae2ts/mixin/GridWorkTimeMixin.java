package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.*;
import appeng.me.service.TickManagerService;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration;
import org.ae2ts.ae2ts.vector.work.WorkTimeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TickManagerService.class)
public abstract class GridWorkTimeMixin {
    @WrapOperation(method="unsafeTickingRequest", at=@At(value="INVOKE",
            target="Lappeng/api/networking/ticking/IGridTickable;tickingRequest(Lappeng/api/networking/IGridNode;I)Lappeng/api/networking/ticking/TickRateModulation;"))
    private TickRateModulation work(IGridTickable tickable, IGridNode node, int elapsed,
            Operation<TickRateModulation> original) {
        if (!(node.getOwner() instanceof BlockEntity machine)) return original.call(tickable,node,elapsed);
        org.ae2ts.ae2ts.crafting.PaidImmediateWork.begin(machine);
        var result = new TickRateModulation[]{TickRateModulation.SLEEP};
        if(WorkTimeCollection.watched(machine)||WorkTimeAcceleration.watchRate(machine)>1)WorkTimeAcceleration.tick(machine,
                () -> result[0]=original.call(tickable,node,elapsed),
                () -> result[0]=original.call(tickable,node,1));
        else result[0]=original.call(tickable,node,elapsed);
        org.ae2ts.ae2ts.crafting.PaidImmediateWork.end(machine);
        org.ae2ts.ae2ts.crafting.PaidImmediateWork.run(machine,()->result[0]=original.call(tickable,node,1));
        return result[0];
    }
}
