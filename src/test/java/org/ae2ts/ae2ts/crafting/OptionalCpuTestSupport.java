package org.ae2ts.ae2ts.crafting;

import java.lang.reflect.Proxy;
import java.util.UUID;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSubmitResult;
import appeng.api.networking.security.IActionSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Reflection keeps the optional test runtime out of the mod's compile dependencies. */
public final class OptionalCpuTestSupport {
    private OptionalCpuTestSupport() {}

    public static ICraftingCPU quantum(BlockEntity anchor) {
        try {
            var clusterType = Class.forName("net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPUCluster");
            var cluster = clusterType.getConstructors()[0].newInstance(anchor.getBlockPos(), anchor.getBlockPos());
            MachineReflection.call(cluster, "addBlockEntity", anchor);
            return (ICraftingCPU) Class.forName("net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPU")
                    .getConstructor(clusterType, UUID.class, long.class).newInstance(cluster, UUID.randomUUID(), 1048576L);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    public static ICraftingCPU timeWheel(Level level, IGrid grid) {
        try {
            var hostType = Class.forName("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCpuHost");
            Object host = Proxy.newProxyInstance(hostType.getClassLoader(), new Class<?>[]{hostType}, (proxy, method, args) -> {
                return switch (method.getName()) {
                    case "isCpuActive" -> true;
                    case "getGrid" -> grid;
                    case "getLevel" -> level;
                    case "getActionSource" -> IActionSource.empty();
                    case "getDisplayName" -> Component.literal("Test time wheel");
                    case "markCpuDirty" -> null;
                    default -> java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                };
            });
            return (ICraftingCPU) Class.forName("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCPU")
                    .getConstructor(hostType, long.class, int.class, long.class, boolean.class)
                    .newInstance(host, 1048576L, 1, 2048L, false);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    public static ICraftingSubmitResult submit(ICraftingCPU cpu, IGrid grid, ICraftingPlan plan) {
        var logic = cpu.getClass().getName().contains("TimeWheel") ? MachineReflection.call(cpu, "getCraftingLogic")
                : MachineReflection.get(cpu, "craftingLogic");
        return (ICraftingSubmitResult) MachineReflection.call(logic, "trySubmitJob", grid, plan, IActionSource.empty(), null);
    }

    public static int dispatchSingle(ICraftingCPU cpu, IGrid grid, Level level) {
        var logic = cpu.getClass().getName().contains("TimeWheel") ? MachineReflection.call(cpu, "getCraftingLogic")
                : MachineReflection.get(cpu, "craftingLogic");
        return ((Number) MachineReflection.call(logic, "executeCrafting", 1,
                grid.getCraftingService(), grid.getEnergyService(), level)).intValue();
    }

    public static void select(appeng.menu.me.crafting.CraftingCPUMenu menu, ICraftingCPU cpu) {
        MachineReflection.call(menu, "setCPU", cpu);
    }

    public static void wireless(BlockEntity host, java.util.List<BlockEntity> machines) {
        MachineReflection.call(host, "setProviderMode", java.util.Arrays.stream(
                java.util.Arrays.stream(host.getClass().getMethods()).filter(m -> m.getName().equals("setProviderMode"))
                        .findFirst().orElseThrow().getParameterTypes()[0].getEnumConstants())
                .filter(e -> e.toString().equals("WIRELESS")).findFirst().orElseThrow());
        for (var machine : machines) MachineReflection.call(host, "addOrUpdateConnection",
                machine.getLevel().dimension(), machine.getBlockPos(), net.minecraft.core.Direction.UP);
    }

    public static long machineInputs(BlockEntity block) {
        return ImmediateMachine.find(block).stream().mapToLong(m -> m.inputContents().get(
                appeng.api.stacks.AEItemKey.of(appeng.core.definitions.AEItems.CALCULATION_PROCESSOR_PRINT))).sum();
    }

    public static appeng.api.stacks.KeyCounter machineContents(BlockEntity block) {
        var contents = new appeng.api.stacks.KeyCounter();
        for (var machine : ImmediateMachine.find(block)) {
            contents.addAll(machine.inputContents());
            contents.addAll(machine.outputContents());
        }
        return contents;
    }

    public static appeng.api.stacks.KeyCounter wirelessPending(BlockEntity provider, BlockEntity target) {
        return ImmediateWirelessOverflow.find(((appeng.helpers.patternprovider.PatternProviderLogicHost)provider).getLogic(),target).contents();
    }

    public static void adaptiveBatch(BlockEntity host) { MachineReflection.call(host, "setAdaptiveBatchEnabled", true); }

    public static long dispatchBatch(appeng.me.cluster.implementations.CraftingCPUCluster cpu) {
        try {
            var job = (org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)
                    ((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
            var accountingType = Class.forName("com.moakiee.thunderbolt.core.crafting.batch.DefaultBatchJobView$ContainerItemAccounting");
            var accounting = Proxy.newProxyInstance(accountingType.getClassLoader(), new Class<?>[]{accountingType},
                    (proxy, method, args) -> {
                        ((org.ae2ts.ae2ts.mixin.ElapsedTimeTrackerAccessor)args[0]).ae2ts$addMaxItems(
                                ((Number)args[1]).longValue(), (appeng.api.stacks.AEKeyType)args[2]);
                        return null;
                    });
            var view = Class.forName("com.moakiee.thunderbolt.core.crafting.batch.DefaultBatchJobView")
                    .getConstructors()[0].newInstance(cpu.getLevel(), job.ae2ts$getLink().getCraftingID(),
                            job.ae2ts$getTasks(), job.ae2ts$getWaitingFor(),
                            (java.util.function.ToLongFunction<Object>)progress ->
                                    ((org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor)progress).ae2ts$getValue(),
                            (java.util.function.ObjLongConsumer<Object>)(progress,value) ->
                                    ((org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor)progress).ae2ts$setValue(value),
                            job.ae2ts$getTimeTracker(), accounting);
            var mode = Class.forName("com.moakiee.thunderbolt.core.crafting.batch.BatchCpuAccounting$Mode").getField("LINEAR").get(null);
            var method = java.util.Arrays.stream(Class.forName("com.moakiee.thunderbolt.core.crafting.batch.BatchExecutor").getMethods())
                    .filter(m -> m.getName().equals("runBatchOnly") && m.getParameterCount()==8).findFirst().orElseThrow();
            var result = method.invoke(null,33,mode,cpu.getGrid().getCraftingService(),cpu.getGrid().getEnergyService(),
                    view,cpu.craftingLogic.getInventory(),new java.util.HashMap<>(),(Runnable)cpu::markDirty);
            return ((Number)MachineReflection.call(result,"dispatchedCopies")).longValue();
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    public static long finishCrystalRecipe(BlockEntity block) {
        var executor = MachineReflection.get(block, "exec");
        MachineReflection.call(executor, "execute", 200, false);
        MachineReflection.call(executor, "execute", 200, false);
        return ((appeng.api.inventories.InternalInventory) MachineReflection.call(block, "getOutput"))
                .getStackInSlot(0).getCount();
    }

    public static void returnMode(BlockEntity host, String mode) {
        var type = java.util.Arrays.stream(host.getClass().getMethods()).filter(m -> m.getName().equals("setReturnMode"))
                .findFirst().orElseThrow().getParameterTypes()[0];
        MachineReflection.call(host, "setReturnMode", java.util.Arrays.stream(type.getEnumConstants())
                .filter(e -> e.toString().equals(mode)).findFirst().orElseThrow());
    }

    public static void fillUnknownCalculationMaterials(BlockEntity block) {
        var inv=(appeng.api.inventories.InternalInventory)MachineReflection.call(block,"getInput");
        inv.setItemDirect(0,new net.minecraft.world.item.ItemStack(appeng.core.definitions.AEItems.CALCULATION_PROCESSOR_PRINT,4));
        inv.setItemDirect(1,new net.minecraft.world.item.ItemStack(appeng.core.definitions.AEItems.SILICON_PRINT,4));
        inv.setItemDirect(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE,4));
    }
}
