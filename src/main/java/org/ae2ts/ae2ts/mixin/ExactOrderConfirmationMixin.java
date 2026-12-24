package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEKey;
import appeng.core.network.clientbound.CraftConfirmPlanPacket;
import appeng.me.helpers.PlayerSource;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftConfirmMenu.class, remap = false)
public abstract class ExactOrderConfirmationMixin implements ExactOrderConfirmation,TimePlanningMenu {
    @Shadow private appeng.api.networking.crafting.ICraftingPlan result;
    @Shadow private ICraftingCPU selectedCpu;
    @Shadow private java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan> job;
    @Unique private int ae2ts$planningState;
    @Unique private int ae2ts$sentPlanningState=-1;
    @Override public int ae2ts$planningState(){return ae2ts$planningState;}
    @Override public void ae2ts$planningState(int state){ae2ts$planningState=state;}
    @Inject(method="broadcastChanges",at=@At("HEAD"))
    private void ae2ts$syncPlanning(CallbackInfo ci) {
        var menu=(CraftConfirmMenu)(Object)this;if(menu.isClientSide())return;
        var current=ae2ts$calculation!=null?ae2ts$calculation:job;
        int state=TimePlanning.state(current);
        ae2ts$planningState=state;
        if(ae2ts$sentPlanningState!=ae2ts$planningState) {
            ae2ts$sentPlanningState=ae2ts$planningState;
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((ServerPlayer)menu.getPlayer(),
                    new OrderAmountNetwork.PlanningState(menu.containerId,ae2ts$planningState));
        }
    }
    @Unique private final java.util.Map<appeng.api.stacks.AEItemKey,ExactCount> ae2ts$branches=new java.util.LinkedHashMap<>();
    @Unique private final java.util.Map<appeng.api.stacks.AEItemKey,AEKey> ae2ts$branchOutputs=new java.util.LinkedHashMap<>();
    @Override public void ae2ts$branchCount(appeng.api.stacks.AEItemKey pattern,AEKey output,ExactCount executions){
        ae2ts$branchOutputs.put(pattern,output);ae2ts$branchCount(pattern,executions);
    }
    @Override public void ae2ts$branchCount(appeng.api.stacks.AEItemKey pattern,ExactCount executions){
        var menu=(CraftConfirmMenu)(Object)this;var current=ae2ts$exact;
        if(current==null){if(result instanceof TimePlan timed)current=timed.exact();}
        if(current==null||!TimePlanningMenu.active(menu))return;
        ae2ts$branches.put(pattern,executions);ae2ts$lastPlan=Long.MIN_VALUE;menu.setAutoStart(false);
        ae2ts$planExact(current.output(),current.amount(),current.amount().display());
    }
    @Unique private ExactCraftingPlan ae2ts$exact;
    @Override public void ae2ts$patternReplaced(net.minecraft.world.item.ItemStack before,net.minecraft.world.item.ItemStack after){
        var menu=(CraftConfirmMenu)(Object)this;
        var oldKey=appeng.api.stacks.AEItemKey.of(before);
        var selected=ae2ts$branchOutputs.remove(oldKey);
        var count=ae2ts$branches.remove(oldKey);if(count==null)return;
        var oldPattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(before,menu.getLevel());
        var replacement=appeng.api.crafting.PatternDetailsHelper.decodePattern(after,menu.getLevel());
        if(oldPattern==null||replacement==null)return;
        var output=selected!=null?selected:oldPattern.getPrimaryOutput().what();long oldUnit=0,unit=0;
        for(var out:oldPattern.getOutputs())if(out.what().equals(output))oldUnit=Math.addExact(oldUnit,out.amount());
        for(var out:replacement.getOutputs())if(out.what().equals(output))unit=Math.addExact(unit,out.amount());
        if(unit>0&&oldUnit>0){ae2ts$branches.put(replacement.getDefinition(),count.multiply(oldUnit).divideCeiling(unit));ae2ts$branchOutputs.put(replacement.getDefinition(),output);}
        // If the edited recipe no longer produces that resource, its old branch constraint expires.
    }
    @Override public ExactCraftingPlan ae2ts$currentExactPlan(){return ae2ts$exact;}
    @Unique private java.util.concurrent.Future<ExactCraftingPlan> ae2ts$calculation;
    @Unique private long ae2ts$lastPlan = Long.MIN_VALUE;
    @Unique private AEKey ae2ts$key;
    @Unique private ExactCount ae2ts$amount;
    @Unique private String ae2ts$expression;
    @Unique private boolean ae2ts$timePlanning;
    @Override public void ae2ts$planExact(AEKey key, ExactCount amount, String expression) {
        var menu = (CraftConfirmMenu)(Object)this;
        long tick = menu.getLevel().getGameTime();
        if (ae2ts$lastPlan != Long.MIN_VALUE && tick >= ae2ts$lastPlan && tick - ae2ts$lastPlan < 5) return;
        ae2ts$lastPlan = tick;
        if (ae2ts$calculation != null) ae2ts$calculation.cancel(true);
        if (job != null) { job.cancel(true); job = null; }
        // A new exact request replaces both the displayed summary and its submission plan.
        // Otherwise ECO can lock the previous result while the new summary is on screen.
        result = null;
        if (net.neoforged.fml.ModList.get().isLoaded("neoecoae")) {
            try { org.ae2ts.ae2ts.crafting.MachineReflection.call(this,"neoecoae$resetPlannerDiagnostics"); }
            catch (IllegalStateException unsupported) {
                if (!(unsupported.getCause() instanceof NoSuchMethodException)) throw unsupported;
            }
        }
        ae2ts$key = key; ae2ts$amount = amount; ae2ts$expression = expression;
        ae2ts$exact = null;
        menu.clearError();
        var host = (IActionHost)menu.getTarget();
        var node = host.getActionableNode();
        if (node == null) { menu.setValidMenu(false); return; }
        if(org.ae2ts.ae2ts.spatial.EquivalentMatter.assemblyAvailable(node.getGrid()))menu.setAutoStart(false);
        try {
            menu.setPlan(null);
            // A recursive-time array opts the order into the symbolic time planner.
            // The planner keeps quantities factored and aggregates identical recipe
            // steps, so the requested count never becomes a loop bound.
            boolean timePlanning = TimePlanning.available(node.getGrid());
            ae2ts$timePlanning=timePlanning;
            ae2ts$calculation = TimePlanning.submitExact(node.getGrid(),new PlayerSource(menu.getPlayer(),host),
                    menu.getLevel(),key,amount,timePlanning,ae2ts$branches);
        } catch (RuntimeException failed) {
            menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.plan_failed", failed.getMessage()));
            menu.setValidMenu(false);
        }
    }
    @Inject(method = "broadcastChanges", at = @At("HEAD"))
    private void receiveExactPlan(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        if (ae2ts$calculation == null || !ae2ts$calculation.isDone()) return;
        var future = ae2ts$calculation; ae2ts$calculation = null;
        if (menu.getPlayer().containerMenu != menu || !menu.isValidMenu()) return;
        try {
            ae2ts$exact = future.get();
            try { result = new TimePlan(ExactPlanBridge.toAePlan(ae2ts$exact),ae2ts$exact); }
            catch (IllegalArgumentException requiresExactLedger) { result = null; }
            var summary = ExactPlanSummary.from(ae2ts$exact,ae2ts$expression,TimePlanning.relationships(future,ae2ts$exact));
            var host=(IActionHost)menu.getTarget();var node=host.getActionableNode();
            if(node!=null&&org.ae2ts.ae2ts.spatial.EquivalentMatter.canComplete(node.getGrid(),ae2ts$exact))summary.asInstantCompletion();
            if(ae2ts$timePlanning)summary.asTimePlan();
            summary.validatePacketSize(menu.getLevel().registryAccess());
            menu.setPlan(summary);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((ServerPlayer)menu.getPlayer(),new CraftConfirmPlanPacket(summary));
        } catch (Exception failed) {
            ae2ts$exact = null;
            menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.plan_failed",
                    failed.getCause() == null ? failed.getMessage() : failed.getCause().getMessage()));
            menu.setValidMenu(false);
        }
    }
    // ECO's screen and revision stream belong to its own planner. An exact request
    // uses this menu's exact summary and submission checks, including after replanning.
    @Inject(method={"neoecoae$isEcoPlannerAvailable","neoecoae$isEcoReportReady","neoecoae$shouldShowFastPlannerReport"},
            at=@At("HEAD"),cancellable=true,require=0)
    private void ae2ts$exactPlannerOwnsScreen(CallbackInfoReturnable<Boolean> cir) {
        var menu=(CraftConfirmMenu)(Object)this;
        if (ae2ts$key != null || menu.getPlan() instanceof ExactPlanSummary || TimePlanningMenu.active(menu))
            cir.setReturnValue(false);
    }
    @Inject(method = "removed", at = @At("HEAD"))
    private void cancelExactPlan(net.minecraft.world.entity.player.Player player,CallbackInfo ci) {
        if (ae2ts$calculation != null) { ae2ts$calculation.cancel(true); ae2ts$calculation = null; }
    }
    @Inject(method = "cpuMatches", at = @At("HEAD"), cancellable = true)
    private void exactCapacity(ICraftingCPU cpu, CallbackInfoReturnable<Boolean> cir) {
        if (ae2ts$key != null) cir.setReturnValue(ae2ts$exact != null && !cpu.isBusy()
                && InfiniteOrderSupport.fits(cpu.getAvailableStorage(),ae2ts$exact.bytes()));
    }
    @Inject(method = "startJob", at = @At("HEAD"), cancellable = true)
    private void startWholeOrder(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        if (menu.isClientSide() || ae2ts$key == null) return;
        ci.cancel();
        if(((PlanningPatternMenu)menu).ae2ts$patternsDirty())return;
        menu.clearError();
        if (ae2ts$exact == null || ae2ts$exact.simulation()) return;
        var host = (IActionHost)menu.getTarget();
        var node = host.getActionableNode();
        if (node == null || !node.isActive() || menu.getPlayer().containerMenu!=menu || !menu.isValidMenu() || !menu.stillValid(menu.getPlayer())) return;
        if(menu.getPlan() instanceof ExactPlanSummary summary&&summary.instantCompletion()){
            menu.setAutoStart(false);
            if(org.ae2ts.ae2ts.spatial.EquivalentMatter.order(node.getGrid(),new PlayerSource(menu.getPlayer(),host),menu.getLevel(),ae2ts$key,ae2ts$amount))
                menu.getHost().returnToMainMenu(menu.getPlayer(),menu);
            else menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.instant_unavailable"));
            return;
        }
        var service = node.getGrid().getCraftingService();
        boolean fits = selectedCpu == null
                ? service.getCpus().stream().anyMatch(cpu -> !cpu.isBusy()
                        && InfiniteOrderSupport.fits(cpu.getAvailableStorage(),ae2ts$exact.bytes()))
                : !selectedCpu.isBusy() && InfiniteOrderSupport.fits(selectedCpu.getAvailableStorage(),ae2ts$exact.bytes());
        if (!fits) {
            menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.capacity", ae2ts$exact.bytes().display()));
            return;
        }
        try {
            appeng.api.networking.crafting.ICraftingSubmitResult submitted;
            var source=new PlayerSource(menu.getPlayer(),host);
            if(ae2ts$exact.amount().asLong().isEmpty() || ae2ts$exact.bytes().asLong().isEmpty()
                    || !ae2ts$exact.infiniteKeys().isEmpty() || !ExactPlanBridge.compatible(ae2ts$exact)) {
                var target=selectedCpu;
                if(target==null)target=service.getCpus().stream().filter(cpu -> !cpu.isBusy()
                        && InfiniteOrderSupport.fits(cpu.getAvailableStorage(),ae2ts$exact.bytes())
                        && (cpu instanceof appeng.me.cluster.implementations.CraftingCPUCluster c ? c.canBeAutoSelectedFor(source)
                            : cpu.getSelectionMode()!=appeng.api.config.CpuSelectionMode.MACHINE_ONLY))
                        .findFirst().orElse(null);
                if(target==null)return;
                submitted=ExactCpuJob.submit(target,node.getGrid(),ae2ts$exact,source);
            } else {
                var plan = ExactPlanBridge.toAePlan(ae2ts$exact);
                submitted = service.submitJob(plan, null, selectedCpu, true, source);
            }
            menu.setAutoStart(false);
            if (submitted.successful()) menu.getHost().returnToMainMenu(menu.getPlayer(),menu);
            else menu.submitError = new CraftConfirmMenu.SyncableSubmitResult(submitted);
        } catch (IllegalArgumentException unsupported) {
            menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.plan_failed", unsupported.getMessage()));
        }
    }
    @Inject(method = "goBack", at = @At("HEAD"), cancellable = true)
    private void preserveOrderOnBack(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        if (menu.isClientSide() || ae2ts$key == null) return;
        ci.cancel();
        if (menu.getPlayer() instanceof ServerPlayer player && menu.getLocator() != null) {
            CraftAmountMenu.open(player,menu.getLocator(),ae2ts$key,1);
            if (player.containerMenu instanceof CraftAmountMenu amountMenu)
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                        new OrderAmountNetwork.Restore(amountMenu.containerId,ae2ts$expression));
        }
    }
    @Inject(method = "replan", at = @At("HEAD"), cancellable = true)
    private void preserveWholeOrder(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        if (menu.isClientSide() || ae2ts$key == null) return;
        ci.cancel();
        ae2ts$planExact(ae2ts$key,ae2ts$amount,ae2ts$expression);
    }
    @Inject(method = "broadcastChanges", at = @At("TAIL"))
    private void autoStartExact(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        if (ae2ts$key != null && ae2ts$exact != null && menu.isAutoStart()) {
            menu.setAutoStart(false);
            menu.startJob();
        }
    }
}
