package org.ae2ts.ae2ts.mixin;

import java.util.Arrays;
import java.util.UUID;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.crafting.PaidImmediateWork;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.ae2ts.ae2ts.crafting.ImmediateOrderContext;

/** Replay the admitted active batch only. Never select another buffered order or tick research. */
@Pseudo @Mixin(targets="com.atir.molecularmanipulator.blockentity.MatterPatternBuffer",remap=false)
public abstract class PaidImmediateMatterBufferMixin {
    @ModifyExpressionValue(method="enqueue(Lappeng/api/crafting/IPatternDetails;Ljava/util/Map;J)Z",at=@At(value="INVOKE",
            target="Lcom/atir/molecularmanipulator/crafting/MatterCraftingJobContext;currentJobId()Ljava/util/UUID;"),require=0)
    private UUID owner(UUID original){return original==null?ImmediateOrderContext.owner():original;}
    @ModifyVariable(method="enqueue(Lappeng/api/crafting/IPatternDetails;Ljava/util/Map;JLjava/util/UUID;)Z",
            at=@At("HEAD"),argsOnly=true,ordinal=0,require=0)
    private UUID explicitOwner(UUID original){return original==null?ImmediateOrderContext.owner():original;}
    @Inject(method="process",at=@At("RETURN"),require=0)
    private void paid(@Coerce Object controller,CallbackInfoReturnable<Object> ci){
        var self=(Object)this;var active=OptionalWorkAdapters.field(self,"active");
        var owner=OptionalWorkAdapters.field(self,"activeCraftingId");
        if(!(owner instanceof UUID id)||!(controller instanceof BlockEntity host))return;
        PaidImmediateWork.threadStep(host,id,
                ()->MachineReflection.call(self,"process",controller),
                ()->id.equals(OptionalWorkAdapters.field(self,"activeCraftingId")),
                ()->Arrays.asList(OptionalWorkAdapters.field(active,"progress"),OptionalWorkAdapters.field(active,"crafts")));
    }
}
