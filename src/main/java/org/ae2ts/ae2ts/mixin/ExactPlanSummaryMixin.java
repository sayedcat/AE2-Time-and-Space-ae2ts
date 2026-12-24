package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.crafting.CraftingPlanSummary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.ae2ts.ae2ts.crafting.amount.ExactPlanSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftingPlanSummary.class, remap = false)
public abstract class ExactPlanSummaryMixin implements org.ae2ts.ae2ts.crafting.amount.PlanRelationships {
    @org.spongepowered.asm.mixin.Unique private org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph ae2ts$graph=org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph.EMPTY;
    public org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph ae2ts$relationships(){return ae2ts$graph;}
    public void ae2ts$relationships(org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph graph){ae2ts$graph=graph;}
    @Inject(method="fromJob",at=@At("RETURN"))
    private static void relationships(appeng.api.networking.IGrid grid,appeng.api.networking.security.IActionSource source,
            appeng.api.networking.crafting.ICraftingPlan plan,CallbackInfoReturnable<CraftingPlanSummary> cir){
        if(!(cir.getReturnValue() instanceof ExactPlanSummary))((org.ae2ts.ae2ts.crafting.amount.PlanRelationships)cir.getReturnValue()).ae2ts$relationships(org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph.from(plan));
    }
    @Inject(method="fromJob",at=@At("HEAD"),cancellable=true)
    private static void timePlan(appeng.api.networking.IGrid grid,appeng.api.networking.security.IActionSource source,
            appeng.api.networking.crafting.ICraftingPlan plan,CallbackInfoReturnable<CraftingPlanSummary> cir) {
        if(plan instanceof org.ae2ts.ae2ts.crafting.amount.TimePlan time) {
            var summary=ExactPlanSummary.from(time.exact(),Long.toString(plan.finalOutput().amount()),
                    org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph.from(time.exact(),grid.getCraftingService()::getCraftingFor)).asTimePlan();
            cir.setReturnValue(summary);
        }
    }
    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void writeExactPlan(RegistryFriendlyByteBuf buffer, CallbackInfo ci) {
        if ((Object)this instanceof ExactPlanSummary exact) { exact.writeExact(buffer); ci.cancel(); }
        else {
            // Ordinary summaries retain AE2CT's native write/read tail and recipe payload.
            if(net.neoforged.fml.ModList.get().isLoaded("ae2ct"))return;
            var summary=(CraftingPlanSummary)(Object)this;
            buffer.writeVarLong(-2);buffer.writeVarLong(summary.getUsedBytes());buffer.writeBoolean(summary.isSimulation());
            buffer.writeVarInt(summary.getEntries().size());for(var entry:summary.getEntries())entry.write(buffer);
            var extra=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),buffer.registryAccess());
            try{ae2ts$graph.write(extra);if(extra.readableBytes()>200_000)new org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph(ae2ts$graph.cyclic(),true,java.util.List.of(),java.util.List.of()).write(buffer);else buffer.writeBytes(extra);}finally{extra.release();}
            ci.cancel();
        }
    }
    @Inject(method = "read", at = @At("HEAD"), cancellable = true)
    private static void readExactPlan(RegistryFriendlyByteBuf buffer, CallbackInfoReturnable<CraftingPlanSummary> cir) {
        int start = buffer.readerIndex();
        long marker=buffer.readVarLong();
        if (marker == ExactPlanSummary.MARKER) cir.setReturnValue(ExactPlanSummary.readExact(buffer));
        else if(marker==-2){var summary=CraftingPlanSummary.read(buffer);((org.ae2ts.ae2ts.crafting.amount.PlanRelationships)summary).ae2ts$relationships(org.ae2ts.ae2ts.crafting.amount.PlanCycleGraph.read(buffer));cir.setReturnValue(summary);}
        else buffer.readerIndex(start);
    }
}
