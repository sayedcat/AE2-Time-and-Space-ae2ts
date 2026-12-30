package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.security.IActionHost;
import org.ae2ts.ae2ts.spatial.EquivalentMatter;
import appeng.api.stacks.AEKey;
import appeng.core.network.clientbound.CraftConfirmPlanPacket;
import appeng.me.helpers.PlayerSource;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.memory.MemoryOrderAssist;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftConfirmMenu.class, remap = false)
public abstract class ExactOrderConfirmationMixin implements ExactOrderConfirmation,TimePlanningMenu {
    @Shadow private ICraftingPlan result;
    @Shadow private ICraftingCPU selectedCpu;
    @Shadow private java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan> job;
    @Unique private int ae2ts$planningState;
    @Unique private int ae2ts$sentPlanningState;
    @Unique private ICraftingPlan ae2ts$spatialPreview;
    @Unique private IGrid ae2ts$spatialGrid;

    // Reuse AE's finished plan without replacing its summary, result or third-party preview revision.
    @Inject(method="broadcastChanges",at=@At(value="FIELD",
            target="Lappeng/menu/me/crafting/CraftConfirmMenu;result:Lappeng/api/networking/crafting/ICraftingPlan;",
            opcode=org.objectweb.asm.Opcodes.PUTFIELD,ordinal=0,shift=At.Shift.AFTER))
    private void ae2ts$spatialExecution(CallbackInfo ci) {
        var menu=(CraftConfirmMenu)(Object)this;
        if (result==null || result instanceof TimePlan || result.simulation() || result.patternTimes().isEmpty()
                || !result.missingItems().isEmpty() || !result.emittedItems().isEmpty()) return;
        var grid=PlanningPatterns.grid(menu);
        if (!EquivalentMatter.assemblyAvailable(grid)
                || !result.patternTimes().keySet().stream().allMatch(p->EquivalentMatter.route(grid,p)!=null)) return;
        ae2ts$spatialPreview=result;
        ae2ts$spatialGrid=grid;
        menu.setAutoStart(false);
        ae2ts$syncPlanning(ci);
    }

    @Override public int ae2ts$planningState(){return ae2ts$planningState;}
    @Override public void ae2ts$planningState(int state){ae2ts$planningState=state;}
    @Inject(method="broadcastChanges",at=@At("HEAD"))
    private void ae2ts$syncPlanning(CallbackInfo ci) {
        var menu=(CraftConfirmMenu)(Object)this;if(menu.isClientSide())return;
        var current=ae2ts$calculation!=null?ae2ts$calculation:job;
        int state=ae2ts$spatialPreview!=null && result==ae2ts$spatialPreview
                ? TimePlanningMenu.NATIVE_INSTANT : TimePlanning.state(current);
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
        PlannerDebug.branch(menu,pattern,ae2ts$branchOutputs.get(pattern),executions);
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
    @Unique private AEKey ae2ts$nativeLargeKey;
    @Unique private IGrid ae2ts$exactGrid;

    @Unique private void ae2ts$resetExact() {
        if (ae2ts$calculation != null) ae2ts$calculation.cancel(true);
        ae2ts$calculation = null;
        ae2ts$exact = null;
        ae2ts$exactGrid = null;
        ae2ts$key = null;
        ae2ts$amount = null;
        ae2ts$expression = null;
        ae2ts$nativeLargeKey = null;
        ae2ts$branches.clear();
        ae2ts$branchOutputs.clear();
        ae2ts$lastPlan = Long.MIN_VALUE;
        ae2ts$planningState = 0;
    }

    @Inject(method="planJob",at=@At("HEAD"))
    private void ae2ts$onPlan(CallbackInfoReturnable<Boolean> ci) { ae2ts$releaseExact(); }

    @Inject(method="setJob",at=@At("HEAD"))
    private void ae2ts$onSetJob(CallbackInfo ci) { ae2ts$releaseExact(); }

    @Unique private void ae2ts$releaseExact() {
        ae2ts$spatialPreview=null;
        ae2ts$spatialGrid=null;
        if (ae2ts$key != null || ae2ts$nativeLargeKey != null) {
            ae2ts$resetExact();
            ((CraftConfirmMenu)(Object)this).setPlan(null);
        }
    }

    @Unique private void ae2ts$nativePlan(CraftConfirmMenu menu, IActionHost host, AEKey key,
                                         ExactCount amount, String expression) {
        ae2ts$resetExact();
        menu.setPlan(null);
        var value = amount.asLong();
        if (value.isEmpty()) {
            menu.setAutoStart(false);
            menu.setValidMenu(false);
            menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.requires_cpu"));
            return;
        }
        long n = value.getAsLong();
        if (n <= Integer.MAX_VALUE) {
            // Use the menu entry point so extensions retain their own preview and revision lifecycle.
            if (!menu.planJob(key, Math.toIntExact(n), CalculationStrategy.REPORT_MISSING_ITEMS))
                menu.setValidMenu(false);
            return;
        }
        // AE2's menu accepts int, but its crafting service accepts long. Never narrow the order.
        var grid = PlanningPatterns.grid(menu);
        if (grid == null) { menu.setValidMenu(false); return; }
        if (job != null) job.cancel(true);
        result = null;
        menu.clearError();
        var source = new PlayerSource(menu.getPlayer(),host);
        menu.setJob(grid.getCraftingService().beginCraftingCalculation(menu.getLevel(), () -> source, key, n,
                CalculationStrategy.REPORT_MISSING_ITEMS));
        ae2ts$nativeLargeKey = key;
        ae2ts$amount = amount;
        ae2ts$expression = expression;
    }

    @Override public void ae2ts$planExact(AEKey key, ExactCount amount, String expression) {
        var menu = (CraftConfirmMenu)(Object)this;
        if (menu.isClientSide()) return;
        var grid = PlanningPatterns.grid(menu);
        if (grid == null) { menu.setValidMenu(false); return; }
        var host = (IActionHost)menu.getTarget();
        // Decide before touching third-party diagnostics, the displayed revision, or the exact queue.
        if (!TimePlanning.available(grid)) {
            ae2ts$nativePlan(menu, host, key, amount, expression);
            return;
        }
        long tick = menu.getLevel().getGameTime();
        if (ae2ts$lastPlan != Long.MIN_VALUE && tick >= ae2ts$lastPlan && tick - ae2ts$lastPlan < 5) return;
        ae2ts$lastPlan = tick;
        if (ae2ts$calculation != null) ae2ts$calculation.cancel(true);
        if (job != null) { job.cancel(true); job = null; }
        // A new exact request replaces both the displayed summary and its submission plan.
        // Otherwise ECO can lock the previous result while the new summary is on screen.
        result = null;
        MemoryOrderAssist.discard(menu);
        if (net.neoforged.fml.ModList.get().isLoaded("neoecoae")) {
            try { org.ae2ts.ae2ts.crafting.MachineReflection.call(this,"neoecoae$resetPlannerDiagnostics"); }
            catch (IllegalStateException unsupported) {
                if (!(unsupported.getCause() instanceof NoSuchMethodException)) throw unsupported;
            }
        }
        ae2ts$key = key; ae2ts$amount = amount; ae2ts$expression = expression;
        ae2ts$exact = null;
        menu.clearError();
        ae2ts$nativeLargeKey = null;
        ae2ts$spatialPreview = null;
        ae2ts$spatialGrid = null;
        ae2ts$exactGrid = grid;
        if (EquivalentMatter.assemblyAvailable(grid)) menu.setAutoStart(false);
        try {
            menu.setPlan(null);
            ae2ts$calculation = TimePlanning.submitExact(grid, new PlayerSource(menu.getPlayer(),host),
                    menu.getLevel(), key, amount, true, ae2ts$branches);
        } catch (RuntimeException failed) {
            PlannerDebug.failed(menu,failed);
            menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.plan_failed", failed.getMessage()));
            menu.setValidMenu(false);
        }
    }
    @Inject(method = "broadcastChanges", at = @At("HEAD"))
    private void receiveExactPlan(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        if (ae2ts$calculation == null || !ae2ts$calculation.isDone()) return;
        if (menu.getPlayer().containerMenu != menu || !menu.isValidMenu()) return;
        if (PlanningPatterns.grid(menu) != ae2ts$exactGrid || !TimePlanning.available(ae2ts$exactGrid)) {
            menu.setAutoStart(false);
            ae2ts$lastPlan = Long.MIN_VALUE;
            ae2ts$planExact(ae2ts$key,ae2ts$amount,ae2ts$expression);
            return;
        }
        var future = ae2ts$calculation; ae2ts$calculation = null;
        try {
            ae2ts$exact = future.get();
            try { result = new TimePlan(ExactPlanBridge.toAePlan(ae2ts$exact),ae2ts$exact); }
            catch (IllegalArgumentException requiresExactLedger) { result = null; }
            var summary = ExactPlanSummary.from(ae2ts$exact,ae2ts$expression,TimePlanning.relationships(future,ae2ts$exact));
            var host=(IActionHost)menu.getTarget();var node=host.getActionableNode();
            if(node!=null&&org.ae2ts.ae2ts.spatial.EquivalentMatter.canComplete(node.getGrid(),ae2ts$exact))summary.asInstantCompletion();
            summary.asTimePlan();
            var confirmation=MemoryOrderAssist.summary(menu,result,summary);
            if(confirmation==summary)summary.validatePacketSize(menu.getLevel().registryAccess());
            menu.setPlan(confirmation);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((ServerPlayer)menu.getPlayer(),new CraftConfirmPlanPacket(confirmation));
        } catch (Exception failed) {
            PlannerDebug.failed(menu,failed);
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
        PlannerDebug.closed((CraftConfirmMenu)(Object)this,false);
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
        if (menu.isClientSide()) return;
        PlannerDebug.submitting(menu,selectedCpu);
        if (ae2ts$spatialPreview!=null && result==ae2ts$spatialPreview) {
            ci.cancel();
            if (menu.getPlayer().containerMenu!=menu || !menu.isValidMenu() || !menu.stillValid(menu.getPlayer())) return;
            var grid=PlanningPatterns.grid(menu);
            if (grid==ae2ts$spatialGrid && EquivalentMatter.assemblyAvailable(grid)
                    && EquivalentMatter.settle(grid,new PlayerSource(menu.getPlayer(),(IActionHost)menu.getTarget()),
                            menu.getLevel(),ExactPlanBridge.fromAePlan(result))) {
                PlannerDebug.instant(menu,true);
                result=null;
                ae2ts$spatialPreview=null;
                ae2ts$spatialGrid=null;
                menu.getHost().returnToMainMenu(menu.getPlayer(),menu);
            } else {
                PlannerDebug.instant(menu,false);
                menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.instant_unavailable"));
            }
            return;
        }
        if (ae2ts$key!=null || result instanceof TimePlan) {
            var grid=PlanningPatterns.grid(menu);
            if ((ae2ts$key!=null && grid!=ae2ts$exactGrid) || !TimePlanning.available(grid)) {
                ci.cancel();
                if(menu.getPlayer().containerMenu!=menu || !menu.isValidMenu() || !menu.stillValid(menu.getPlayer()))return;
                menu.setAutoStart(false);
                ae2ts$lastPlan=Long.MIN_VALUE;
                if(ae2ts$key!=null)ae2ts$planExact(ae2ts$key,ae2ts$amount,ae2ts$expression);
                else {
                    var plan=((TimePlan)result).exact();
                    ae2ts$planExact(plan.output(),plan.amount(),plan.amount().display());
                }
                return;
            }
        }
        // Both paths must handle assistance before rejecting the original incomplete plan.
        if (MemoryOrderAssist.begin(menu)) { ci.cancel(); return; }
        if (ae2ts$key == null) return;
        ci.cancel();
        if(((PlanningPatternMenu)menu).ae2ts$patternsDirty())return;
        menu.clearError();
        if (ae2ts$exact == null || ae2ts$exact.simulation()) return;
        var host = (IActionHost)menu.getTarget();
        var node = host.getActionableNode();
        if (node == null || !node.isActive() || menu.getPlayer().containerMenu!=menu || !menu.isValidMenu() || !menu.stillValid(menu.getPlayer())) return;
        if(menu.getPlan() instanceof ExactPlanSummary summary&&summary.instantCompletion()){
            menu.setAutoStart(false);
            boolean settled=EquivalentMatter.settle(node.getGrid(),new PlayerSource(menu.getPlayer(),host),menu.getLevel(),ae2ts$exact);
            PlannerDebug.instant(menu,settled);
            if(settled)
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
            PlannerDebug.note(menu,"没有空闲且容量足够的 CPU，所需 bytes="+ae2ts$exact.bytes().display());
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
                if(target==null){PlannerDebug.note(menu,"无符合自动选择条件的 CPU");return;}
                submitted=ExactCpuJob.submit(target,node.getGrid(),ae2ts$exact,source);
            } else {
                var plan = ExactPlanBridge.toAePlan(ae2ts$exact);
                submitted = service.submitJob(plan, null, selectedCpu, true, source);
            }
            PlannerDebug.submitted(menu,submitted);
            menu.setAutoStart(false);
            if (submitted.successful()) menu.getHost().returnToMainMenu(menu.getPlayer(),menu);
            else menu.submitError = new CraftConfirmMenu.SyncableSubmitResult(submitted);
        } catch (IllegalArgumentException unsupported) {
            PlannerDebug.note(menu,"提交失败 "+unsupported);
            menu.getPlayer().sendSystemMessage(Component.translatable("gui.ae2ts.order.plan_failed", unsupported.getMessage()));
        }
    }
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="startJob",at=@At(value="INVOKE",
            target="Lappeng/api/networking/crafting/ICraftingService;submitJob(Lappeng/api/networking/crafting/ICraftingPlan;Lappeng/api/networking/crafting/ICraftingRequester;Lappeng/api/networking/crafting/ICraftingCPU;ZLappeng/api/networking/security/IActionSource;)Lappeng/api/networking/crafting/ICraftingSubmitResult;"))
    private appeng.api.networking.crafting.ICraftingSubmitResult ae2ts$observeSubmission(
            appeng.api.networking.crafting.ICraftingSubmitResult submitted) {
        PlannerDebug.submitted((CraftConfirmMenu)(Object)this,submitted);
        return submitted;
    }
    @Inject(method = "goBack", at = @At("HEAD"), cancellable = true)
    private void preserveOrderOnBack(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        PlannerDebug.closed(menu,true);
        var target = ae2ts$key != null ? ae2ts$key : ae2ts$nativeLargeKey;
        if (menu.isClientSide() || target == null) return;
        ci.cancel();
        if (menu.getPlayer() instanceof ServerPlayer player && menu.getLocator() != null) {
            CraftAmountMenu.open(player,menu.getLocator(),target,1);
            if (player.containerMenu instanceof CraftAmountMenu amountMenu)
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                        new OrderAmountNetwork.Restore(amountMenu.containerId,ae2ts$expression));
        }
    }
    @Inject(method = "replan", at = @At("HEAD"), cancellable = true)
    private void preserveWholeOrder(CallbackInfo ci) {
        var menu = (CraftConfirmMenu)(Object)this;
        PlannerDebug.note(menu,"请求重新规划");
        var target = ae2ts$key != null ? ae2ts$key : ae2ts$nativeLargeKey;
        if (menu.isClientSide() || target == null) return;
        ci.cancel();
        ae2ts$planExact(target,ae2ts$amount,ae2ts$expression);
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
