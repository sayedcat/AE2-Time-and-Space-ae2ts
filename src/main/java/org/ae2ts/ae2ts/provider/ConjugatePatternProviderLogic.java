package org.ae2ts.ae2ts.provider;

import org.ae2ts.ae2ts.crafting.amount.PlannerDelivery;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.config.LockCraftingMode;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.helpers.patternprovider.PatternProviderTarget;
import appeng.me.helpers.MachineSource;
import appeng.me.storage.ExternalStorageFacade;
import appeng.parts.automation.StackWorldBehaviors;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;
import org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity;
import org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity;

/** Remote delivery and product recovery retain ownership of every buffered stack. */
public class ConjugatePatternProviderLogic extends PatternProviderLogic implements org.ae2ts.ae2ts.crafting.EulerBatchDispatch.Receiver {
    public static ConjugatePatternProviderLogic create(IManagedGridNode node,PatternProviderLogicHost host,int size){
        return net.neoforged.fml.ModList.get().isLoaded("thunderbolt")
                ?ThunderboltSupport.create(node,host,size)
                :new ConjugatePatternProviderLogic(node,host,size);
    }
    private static final class ThunderboltSupport {
        private static ConjugatePatternProviderLogic create(IManagedGridNode node,PatternProviderLogicHost host,int size){
            return new ThunderboltConjugatePatternProviderLogic(node,host,size);
        }
    }
    @Override public long capacity(IPatternDetails pattern){
        // Integrated batch dispatch feeds the structure's bounded multi-recipe queue.
        // The provider's ordinary busy flag represents an already handed-off recipe,
        // which must not block independent recipes from the same CPU order.
        if(!refreshFactoryMode()||!node.isActive()||getCraftingLockedReason()!=LockCraftingMode.NONE
                ||!super.getAvailablePatterns().contains(pattern)||pattern.getClass()!=appeng.crafting.pattern.AEProcessingPattern.class)return 0;
        if (reverse != null && (!reverse.supports(pattern) || reverse.busy())) return 0;
        long copies=Long.MAX_VALUE;
        try{
            var amounts=new KeyCounter();
            for(var input:pattern.getInputs()){
                var candidate=input.getPossibleInputs()[0];long n=Math.multiplyExact(candidate.amount(),input.getMultiplier());
                if(n<=0)return 0;amounts.set(candidate.what(),Math.addExact(amounts.get(candidate.what()),n));
            }
            long limit = reverse == null ? Long.MAX_VALUE : org.ae2ts.ae2ts.hollow.MolecularUnweaver.CAPACITY;
            for(var e:amounts)copies=Math.min(copies,limit/e.getLongValue());
            for(var output:pattern.getOutputs()){if(output.amount()<=0)return 0;copies=Math.min(copies,Long.MAX_VALUE/output.amount());}
        }catch(ArithmeticException invalid){return 0;}
        return copies;
    }
    @Override public long pushCopies(IPatternDetails pattern,KeyCounter[] template,long copies){
        if(copies<=0||template==null||template.length!=pattern.getInputs().length||copies>capacity(pattern))return copies;
        var scaled=new KeyCounter[template.length];
        List<GenericStack> outputs;
        try{
            // AEProcessingPattern has exactly one concrete key per condensed slot.
            for(int i=0;i<template.length;i++){
                if(template[i]==null||template[i].size()!=1)return copies;
                var input=pattern.getInputs()[i];
                var expected=input.getPossibleInputs()[0];
                long amount=Math.multiplyExact(expected.amount(),input.getMultiplier());
                if(amount<=0||template[i].get(expected.what())!=amount)return copies;
                scaled[i]=new KeyCounter();
                scaled[i].set(expected.what(),Math.multiplyExact(amount,copies));
            }
            outputs=pattern.getOutputs().stream().map(s->new GenericStack(s.what(),Math.multiplyExact(s.amount(),copies))).toList();
        }catch(ArithmeticException overflow){return copies;}
        var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)host.getBlockEntity();
        var nucleus=org.ae2ts.ae2ts.factory.FactoryStructure.owner(provider);
        if(nucleus!=null){
            if(!nucleus.acceptOrder(provider,pattern,scaled))return copies;
            PlannerDelivery.machine(this,nucleus,null);
        }else{
            var cube=org.ae2ts.ae2ts.hollow.HollowStructure.owner(provider);
            if(cube==null||!cube.acceptOrder(provider,pattern,scaled))return copies;
            PlannerDelivery.machine(this,cube,null);
        }
        // Native lock/third-party output trackers must see the whole accepted batch.
        IPatternDetails notification=new IPatternDetails(){
            public appeng.api.stacks.AEItemKey getDefinition(){return pattern.getDefinition();}
            public IInput[] getInputs(){return pattern.getInputs();}
            public List<GenericStack> getOutputs(){return outputs;}
        };
        access().ae2ts$onPushPatternSuccess(notification);wakeAndSave();return 0;
    }
    @Override public appeng.api.implementations.blockentities.PatternContainerGroup getTerminalGroup(){
        var be=host.getBlockEntity();
        if(be instanceof net.minecraft.world.Nameable named&&named.hasCustomName())return super.getTerminalGroup();
        if(be instanceof appeng.blockentity.crafting.PatternProviderBlockEntity provider){
            net.minecraft.world.level.block.entity.BlockEntity owner=org.ae2ts.ae2ts.factory.FactoryStructure.owner(provider);
            if(owner==null)owner=org.ae2ts.ae2ts.hollow.HollowStructure.owner(provider);
            if(owner!=null){
                var block=owner.getBlockState().getBlock();
                return new appeng.api.implementations.blockentities.PatternContainerGroup(
                        appeng.api.stacks.AEItemKey.of(block.asItem()),block.getName(),java.util.List.of());
            }
        }
        return super.getTerminalGroup();
    }
    private static final String MARKER = "Ae2tsMachineMarker";
    private static final String PENDING = "Ae2tsRemoteDeliveries";
    private static final String BRIDGE_MODE = "Ae2tsNetworkBridge";
    private static final String RECOVERED = "Ae2tsRecoveredProducts";
    private static final int RECOVERY_SCAN_INTERVAL = 20, RECOVERY_MACHINES_PER_TICK = 4;
    private static final long RECOVERY_UNITS_PER_TICK = 2048;
    private final IManagedGridNode node;
    private final PatternProviderLogicHost host;
    private final MachineSource source;
    private final AppEngInternalInventory marker;
    private final List<Delivery> pending = new ArrayList<>();
    private final Set<AEKey> productKeys = new HashSet<>();
    private final KeyCounter recovered = new KeyCounter();
    private List<IGridNode> recoveryTargets = List.of();
    private long nextRecoveryScan = Long.MIN_VALUE;
    private int nextRecoveryMachine;
    private int nextMachine;
    private boolean networkBridge;
    private boolean factoryMode;
    public boolean factoryMode() { return factoryMode; }
    private org.ae2ts.ae2ts.hollow.MolecularUnweaver reverse;

    public boolean refreshFactoryMode(){
        if(host!=null&&host.getBlockEntity().getLevel() instanceof ServerLevel server&&!server.getServer().isRunning())return false;
        int shell=0;
        org.ae2ts.ae2ts.hollow.MolecularUnweaver nextReverse = null;
        if(host!=null&&host.getBlockEntity() instanceof appeng.blockentity.crafting.PatternProviderBlockEntity provider){
            if(org.ae2ts.ae2ts.factory.FactoryStructure.owner(provider)!=null)shell=1;
            else {
                var cube = org.ae2ts.ae2ts.hollow.HollowStructure.owner(provider);
                if (cube != null) {
                    shell = 2;
                    if (cube.unweaver().enabled()) nextReverse = cube.unweaver();
                }
            }
        }
        boolean active=shell!=0;
        if(factoryMode!=active || reverse != nextReverse){
            reverse = nextReverse;
            factoryMode=active;
            if(productKeys!=null){
                productKeys.clear();for(var pattern:super.getAvailablePatterns())for(var output:pattern.getOutputs())productKeys.add(output.what());
                resetRecoveryTargets();
            }
            host.getBlockEntity().invalidateCapabilities();
            appeng.api.networking.crafting.ICraftingProvider.requestUpdate(node);
            node.ifPresent((grid,gridNode)->grid.getTickManager().alertDevice(gridNode));
        }
        if(host!=null){
            var be=host.getBlockEntity();var level=be.getLevel();var state=be.getBlockState();
            if(level!=null&&!level.isClientSide&&!be.isRemoved()&&state.hasProperty(ConjugatePatternProviderBlock.SHELL)
                    &&state.getValue(ConjugatePatternProviderBlock.SHELL)!=shell)
                level.setBlock(be.getBlockPos(),state.setValue(ConjugatePatternProviderBlock.SHELL,shell),3);
        }
        return active;
    }
    @Override public List<IPatternDetails> getAvailablePatterns(){
        refreshFactoryMode();
        var all = super.getAvailablePatterns();
        return reverse == null ? all : all.stream().filter(reverse::supports).toList();
    }

    public record RemoteTarget(BlockEntity block, Direction face) {}
    private record Delivery(ResourceKey<Level> dimension, BlockPos pos, Block type, Direction face,
            KeyCounter contents, PlannerDelivery.Pending trace) {}
    private record Planned(RemoteTarget target, KeyCounter[] inputs) {}

    public ConjugatePatternProviderLogic(IManagedGridNode node, PatternProviderLogicHost host, int size) {
        super(node, host, size);
        this.node = node;
        this.host = host;
        source = new MachineSource(node::getNode);
        marker = new AppEngInternalInventory(this, 1, 1) {
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return stack.isEmpty() || isMachineItem(stack);
            }
            @Override public void setItemDirect(int slot, ItemStack stack) {
                if (isItemValid(slot, stack)) super.setItemDirect(slot, stack.copyWithCount(stack.isEmpty() ? 0 : 1));
            }
        };
        // Replace the inherited ticker, keeping its return-inventory and lock handling intact.
        node.addService(IGridTickable.class, new IGridTickable() {
            @Override public TickingRequest getTickingRequest(IGridNode gridNode) {
                return new TickingRequest(1, 20, !hasWork());
            }
            @Override public TickRateModulation tickingRequest(IGridNode gridNode, int ticks) {
                if(refreshFactoryMode()){
                    if(node.isActive()){flushRecovered();access().ae2ts$doWork();}
                    return recovered.isEmpty()&&!access().ae2ts$hasWorkToDo()?TickRateModulation.SLEEP:TickRateModulation.URGENT;
                }
                if (!node.isActive()) return TickRateModulation.SLEEP;
                boolean worked = flushPending();
                worked |= flushRecovered();
                worked |= recoverProducts();
                worked |= flushRecovered();
                worked |= access().ae2ts$doWork();
                return hasWork() ? (worked ? TickRateModulation.URGENT : TickRateModulation.SLOWER)
                        : TickRateModulation.SLEEP;
            }
        });
    }

    public static boolean isMachineItem(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item) || !item.getBlock().defaultBlockState().hasBlockEntity()) return false;
        return item.getBlock().defaultBlockState().is(net.minecraft.tags.TagKey.create(Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("ae2ts","conjugate_work_machines")));
    }

    public InternalInventory getMachineMarker() { return marker; }
    public boolean hasMachineMarker() { return !marker.isEmpty(); }
    public boolean isNetworkBridge() { return networkBridge; }
    public void setNetworkBridge(boolean enabled) {
        if (networkBridge == enabled) return;
        networkBridge = enabled;
        nextMachine = 0;
        resetRecoveryTargets();
        wakeAndSave();
    }
    public boolean usesRemoteRoutes() { return !refreshFactoryMode()&&(networkBridge || !pending.isEmpty()); }
    private PatternProviderLogicAccessor access() { return (PatternProviderLogicAccessor) (Object) this; }
    private boolean hasWork() {
        return !pending.isEmpty() || !recovered.isEmpty() || canRecoverProducts() || access().ae2ts$hasWorkToDo();
    }
    private Block markedBlock() { return ((BlockItem) marker.getStackInSlot(0).getItem()).getBlock(); }

    @Override public void updatePatterns() {
        super.updatePatterns();
        // Also called for marker edits, so both changes wake an otherwise idle provider.
        if (productKeys != null) {
            productKeys.clear();
            for (var pattern : getAvailablePatterns()) for (var output : pattern.getOutputs())
                productKeys.add(output.what());
            resetRecoveryTargets();
            wakeAndSave();
        }
    }

    private boolean canRecoverProducts() {
        return !refreshFactoryMode()&&networkBridge && hasMachineMarker() && !productKeys.isEmpty();
    }

    private void resetRecoveryTargets() {
        recoveryTargets = List.of();
        nextRecoveryScan = Long.MIN_VALUE;
        nextRecoveryMachine = 0;
    }

    private boolean isRecoveryTarget(IGridNode candidate) {
        if (!candidate.isActive() || candidate.getGrid() != node.getGrid()
                || !(candidate.getOwner() instanceof BlockEntity be) || be == host.getBlockEntity()
                || be.isRemoved() || !(be.getLevel() instanceof ServerLevel level)
                || !level.hasChunkAt(be.getBlockPos()) || level.getBlockEntity(be.getBlockPos()) != be) return false;
        return be.getBlockState().is(markedBlock());
    }

    private boolean recoverProducts() {
        var grid = node.getGrid();
        if (!canRecoverProducts() || grid == null || !recovered.isEmpty()) return false;
        long now = host.getBlockEntity().getLevel().getGameTime();
        if (now >= nextRecoveryScan) {
            var targets = new ArrayList<IGridNode>();
            var seen = new HashSet<BlockEntity>();
            for (var candidate : grid.getNodes()) if (isRecoveryTarget(candidate)
                    && seen.add((BlockEntity) candidate.getOwner())) targets.add(candidate);
            targets.sort(Comparator.comparing((IGridNode target) -> ((BlockEntity) target.getOwner())
                    .getLevel().dimension().location().toString())
                    .thenComparingLong(target -> ((BlockEntity) target.getOwner()).getBlockPos().asLong()));
            recoveryTargets = targets;
            nextRecoveryScan = now + RECOVERY_SCAN_INTERVAL;
        }
        if (recoveryTargets.isEmpty()) return false;
        boolean worked = false;
        long budget = RECOVERY_UNITS_PER_TICK;
        int count = Math.min(RECOVERY_MACHINES_PER_TICK, recoveryTargets.size());
        for (int i = 0; i < count && budget > 0; i++) {
            nextRecoveryMachine = Math.floorMod(nextRecoveryMachine, recoveryTargets.size());
            var candidate = recoveryTargets.get(nextRecoveryMachine++);
            // Membership can change between cached scans; never touch a disconnected machine.
            if (!isRecoveryTarget(candidate)) continue;
            var be = (BlockEntity) candidate.getOwner();
            for (var storage : recoveryStorages(be)) {
                for (var stack : storage.getAvailableStacks()) {
                    var key = stack.getKey();
                    if (!productKeys.contains(key)) continue;
                    long unit = Math.max(1, key.getAmountPerUnit());
                    long requested = Math.min(stack.getLongValue(), budget * unit);
                    requested = storage.extract(key, requested, Actionable.SIMULATE, source);
                    requested = grid.getStorageService().getInventory().insert(key, requested, Actionable.SIMULATE, source);
                    if (requested <= 0) continue;
                    long extracted = storage.extract(key, requested, Actionable.MODULATE, source);
                    if (extracted <= 0) continue;
                    // Own the real extraction before attempting network insertion. This buffer
                    // survives full storage, marker/mode changes, reloads and block breaking.
                    recovered.add(key, extracted);
                    saveChanges();
                    worked = true;
                    budget -= (extracted - 1) / unit + 1;
                    if (budget <= 0) return true;
                }
            }
        }
        return worked;
    }

    private List<MEStorage> recoveryStorages(BlockEntity be) {
        // Bridge recovery is an active pull from finished-product slots, independent
        // of the machine's auto-output switch and selected physical output faces.
        // The unsided automation views still forbid extracting inputs and upgrades.
        if (be instanceof TimeInjectorBlockEntity machine)
            return List.of(ExternalStorageFacade.of(machine.automation()));
        if (be instanceof TimeEngraverBlockEntity machine)
            return List.of(ExternalStorageFacade.of(machine.automation()));
        if (be instanceof org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity machine)
            return List.of(ExternalStorageFacade.of(machine.automation(null)));
        // Crystal Science applies per-face policies to every public automation
        // capability. Its dedicated output inventory is safe for bridge extraction.
        var machineId=BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock());
        if (machineId.equals(ResourceLocation.parse("extendedae:caner"))) {
            try {
                // Container is input until the caner's own recipe marks it complete.
                if (!Boolean.TRUE.equals(be.getClass().getMethod("isDone").invoke(be))) return List.of();
                var container = be.getClass().getMethod("getContainer").invoke(be);
                var contents = be.getClass().getMethod("getGenericInv").invoke(be);
                if (container instanceof InternalInventory inventory && contents instanceof MEStorage storage)
                    return List.of(ExternalStorageFacade.of(inventory.toItemHandler()), storage);
            } catch (ReflectiveOperationException unsupportedVersion) {
                // Optional API changed: keep the ordinary capability fallback.
            }
        }
        if (machineId.getNamespace().equals("ae2lt") && Set.of("lightning_simulation_room",
                "lightning_assembly_chamber", "crystal_catalyzer").contains(machineId.getPath())) {
            try {
                var output = be.getClass().getMethod("getInventory").invoke(be);
                if (output instanceof net.neoforged.neoforge.items.IItemHandlerModifiable inventory) {
                    int slot = output.getClass().getField("SLOT_OUTPUT").getInt(null);
                    return List.of(ExternalStorageFacade.of(new net.neoforged.neoforge.items.wrapper.RangedWrapper(
                            inventory, slot, slot + 1)));
                }
            } catch (ReflectiveOperationException unsupportedVersion) {
                // Unknown inventory layout keeps the public sided capability fallback.
            }
        }
        if (machineId.getNamespace().equals("ae2cs")) {
            try {
                var output = be.getClass().getMethod("getOutputInv").invoke(be);
                if(output instanceof InternalInventory inventory)return List.of(ExternalStorageFacade.of(inventory.toItemHandler()));
                if(output instanceof MEStorage storage)return List.of(storage);
            } catch (ReflectiveOperationException | ClassCastException unsupportedVersion) {
                // Optional API changed: keep the ordinary capability fallback.
            }
        }
        var level = (ServerLevel) be.getLevel();
        var result = new ArrayList<MEStorage>();
        for (var face : Direction.values()) {
            var direct = level.getCapability(AECapabilities.ME_STORAGE, be.getBlockPos(), be.getBlockState(), be, face);
            if (direct != null) {
                result.add(direct);
                continue;
            }
            for (var strategy : StackWorldBehaviors.createExternalStorageStrategies(level, be.getBlockPos(), face).values()) {
                var storage = strategy.createWrapper(true, () -> {});
                if (storage != null) result.add(storage);
            }
        }
        return result;
    }

    private boolean flushRecovered() {
        boolean changed = false;
        for (var stack : copyCounter(recovered)) {
            long inserted = getReturnInv().insert(stack.getKey(), stack.getLongValue(), Actionable.MODULATE, source);
            if (inserted > 0) {
                recovered.remove(stack.getKey(), inserted);
                changed = true;
            }
        }
        if (changed) {
            recovered.removeZeros();
            saveChanges();
        }
        // The inherited return path also delivers intermediate products to waiting CPUs
        // and releases AE2's "lock until result" setting.
        return changed;
    }

    public List<RemoteTarget> remoteTargets() {
        return remoteTargets(true);
    }

    private List<RemoteTarget> remoteTargets(boolean includePending) {
        var grid = node.getGrid();
        if (!usesRemoteRoutes() || grid == null) return List.of();
        var result = new ArrayList<RemoteTarget>();
        var seen = new HashSet<BlockEntity>();
        for (var candidate : grid.getNodes()) {
            if (!candidate.isActive() || !(candidate.getOwner() instanceof BlockEntity be)
                    || be == host.getBlockEntity() || be.isRemoved() || be.getLevel() == null
                    || !be.getLevel().hasChunkAt(be.getBlockPos())
                    || be.getLevel().getBlockEntity(be.getBlockPos()) != be
                    || !(networkBridge && hasMachineMarker() && be.getBlockState().is(markedBlock())
                            || includePending && pending.stream().anyMatch(delivery -> delivery.dimension.equals(be.getLevel().dimension())
                                    && delivery.pos.equals(be.getBlockPos()) && be.getBlockState().is(delivery.type)))
                    || !seen.add(be)) continue;
            for (var face : Direction.values()) result.add(new RemoteTarget(be, face));
        }
        result.sort(Comparator.comparing((RemoteTarget t) -> t.block().getLevel().dimension().location().toString())
                .thenComparingLong(t -> t.block().getBlockPos().asLong()).thenComparingInt(t -> t.face().ordinal()));
        return result;
    }

    @Override public boolean pushPattern(IPatternDetails pattern, KeyCounter[] inputs) {
        if(refreshFactoryMode()){
            if(!node.isActive()||isBusy()||getCraftingLockedReason()!=LockCraftingMode.NONE)return false;
            var installed=super.getAvailablePatterns();
            if(!installed.contains(pattern)){
                var batch=org.ae2ts.ae2ts.crafting.ScaledPatternInputs.resolve(installed,pattern,inputs);
                if(batch==null||pushCopies(batch.base(),batch.unit(),batch.copies())!=0)return false;
                for(var slot:inputs)slot.clear();
                return true;
            }
            if(!pattern.supportsPushInputsToExternalInventory())return false;
            var nucleus=org.ae2ts.ae2ts.factory.FactoryStructure.owner((appeng.blockentity.crafting.PatternProviderBlockEntity)host.getBlockEntity());
            if(nucleus!=null){
                if(!nucleus.acceptOrder((appeng.blockentity.crafting.PatternProviderBlockEntity)host.getBlockEntity(),pattern,inputs))return false;
                PlannerDelivery.machine(this,nucleus,null);
                access().ae2ts$onPushPatternSuccess(pattern);wakeAndSave();return true;
            }
            var cube=org.ae2ts.ae2ts.hollow.HollowStructure.owner((appeng.blockentity.crafting.PatternProviderBlockEntity)host.getBlockEntity());
            if(cube==null||!cube.acceptOrder((appeng.blockentity.crafting.PatternProviderBlockEntity)host.getBlockEntity(),pattern,inputs))return false;
            PlannerDelivery.machine(this,cube,null);
            access().ae2ts$onPushPatternSuccess(pattern);wakeAndSave();return true;
        }
        if (!networkBridge) return pending.isEmpty() && super.pushPattern(pattern, inputs);
        if (!hasMachineMarker()) return false;
        if (isBusy() || !node.isActive() || !getAvailablePatterns().contains(pattern)
                || getCraftingLockedReason() != LockCraftingMode.NONE) return false;
        // Historical destinations are for ownership/cleanup only, never new dispatch.
        var allFaces = remoteTargets(false);
        if (allFaces.isEmpty()) return false;
        var machines = new ArrayList<BlockEntity>();
        for (var target : allFaces) if (!machines.contains(target.block())) machines.add(target.block());
        int start = Math.floorMod(nextMachine, machines.size());
        long operations = operations(pattern, inputs);
        // Dedicated crafting-machine API promises atomic acceptance of one complete pattern.
        for (int i = 0; i < machines.size(); i++) {
            var be = machines.get((start + i) % machines.size());
            for (var face : Direction.values()) {
                var machine = ICraftingMachine.of(be, face);
                if (operations <= 1 && machine != null && machine.acceptsPlans()
                        && RemoteAssemblerOutput.dispatch(() -> machine.pushPattern(pattern, copy(inputs), face))) {
                    PlannerDelivery.machine(this,be,face);
                    nextMachine = start + i + 1;
                    access().ae2ts$onPushPatternSuccess(pattern);
                    return true;
                }
            }
        }
        if (!pattern.supportsPushInputsToExternalInventory()) return false;

        // Unknown substitution ratios stay together; never split complementary recipe ingredients.
        if (operations < 1) operations = 1;
        var plan = new ArrayList<Planned>();
        long remaining = operations;
        var patternKeys = new HashSet<AEKey>();
        for (var available : getAvailablePatterns()) for (var input : available.getInputs())
            for (var possible : input.getPossibleInputs()) patternKeys.add(possible.what().dropSecondary());
        var targets = new ArrayList<RemoteTarget>();
        var capacities = new ArrayList<Long>();
        for (int i = 0; i < machines.size(); i++) {
            var be = machines.get((start + i) % machines.size());
            RemoteTarget selected = null;
            long accepted = 0;
            for (var face : Direction.values()) {
                var machine = ICraftingMachine.of(be, face);
                if (machine != null && machine.acceptsPlans()) continue;
                var adapter = adapter(new RemoteTarget(be, face));
                if (adapter == null || isBlocking() && adapter.containsPatternInput(patternKeys)) continue;
                long low = 0, high = operations;
                while (low < high) {
                    long mid = low + (high - low + 1) / 2;
                    if (accepts(adapter, flatten(pattern, portion(inputs, mid, operations)))) low = mid;
                    else high = mid - 1;
                }
                if (low > accepted) { selected = new RemoteTarget(be, face); accepted = low; }
                if (accepted == operations) break;
            }
            if (selected != null) {
                targets.add(selected);
                capacities.add(accepted);
            }
        }
        var allocation = new long[targets.size()];
        for (int i = 0; i < targets.size() && remaining > 0; i++) {
            allocation[i] = Math.min(capacities.get(i), (remaining - 1) / (targets.size() - i) + 1);
            remaining -= allocation[i];
        }
        // Redistribute shares of full machines to earlier targets with spare capacity.
        for (int i = 0; i < targets.size() && remaining > 0; i++) {
            long extra = Math.min(remaining, capacities.get(i) - allocation[i]);
            allocation[i] += extra; remaining -= extra;
        }
        // No inputs have been changed yet. Reject the whole push if it cannot be assigned safely.
        if (remaining != 0) return false;
        for (int i = 0; i < targets.size(); i++) if (allocation[i] > 0)
            plan.add(new Planned(targets.get(i), portion(inputs, allocation[i], operations)));
        for (var part : plan) {
            var be = part.target.block();
            var contents = flatten(pattern, part.inputs);
            pending.add(new Delivery(be.getLevel().dimension(), be.getBlockPos().immutable(),
                    be.getBlockState().getBlock(), part.target.face(), contents,
                    PlannerDelivery.queued(this, be, part.target.face(), contents)));
        }
        nextMachine = start + Math.max(1, plan.size());
        flushPending();
        access().ae2ts$onPushPatternSuccess(pattern);
        wakeAndSave();
        return true;
    }

    private PatternProviderTarget adapter(RemoteTarget target) {
        var be = target.block();
        return PatternProviderTarget.get(be.getLevel(), be.getBlockPos(), be, target.face(), source);
    }

    private static boolean accepts(PatternProviderTarget target, KeyCounter contents) {
        for (var entry : contents) if (target.insert(entry.getKey(), entry.getLongValue(), Actionable.SIMULATE)
                != entry.getLongValue()) return false;
        return !contents.isEmpty();
    }

    private boolean flushPending() {
        if (pending.isEmpty() || !node.isActive()) return false;
        // Include pending types after a marker change; never redirect old ingredients to another machine.
        boolean changed = false;
        for (var it = pending.iterator(); it.hasNext();) {
            var delivery = it.next();
            var be = pendingTarget(delivery);
            if (be == null) continue;
            var target = adapter(new RemoteTarget(be, delivery.face));
            if (target == null) continue;
            for (var stack : copyCounter(delivery.contents)) {
                long sent = target.insert(stack.getKey(), stack.getLongValue(), Actionable.MODULATE);
                if (delivery.trace != null) delivery.trace.sent(stack.getKey(), sent);
                if (sent > 0) { delivery.contents.remove(stack.getKey(), sent); changed = true; }
            }
            delivery.contents.removeZeros();
            if (delivery.contents.isEmpty()) it.remove();
        }
        if (changed) saveChanges();
        return changed;
    }

    private BlockEntity pendingTarget(Delivery delivery) {
        if (node.getGrid() == null) return null;
        for (var candidate : node.getGrid().getNodes()) {
            if (!candidate.isActive() || !(candidate.getOwner() instanceof BlockEntity be) || be.isRemoved()) continue;
            if (be.getLevel() != null && be.getLevel().dimension().equals(delivery.dimension)
                    && be.getBlockPos().equals(delivery.pos) && be.getBlockState().is(delivery.type)
                    && be.getLevel().hasChunkAt(delivery.pos) && be.getLevel().getBlockEntity(delivery.pos) == be) return be;
        }
        return null;
    }

    public KeyCounter pendingFor(BlockEntity target) {
        var result = new KeyCounter();
        for (var delivery : pending) if (target.getLevel().dimension().equals(delivery.dimension)
                && target.getBlockPos().equals(delivery.pos)) result.addAll(delivery.contents);
        return result;
    }
    public void clearPendingFor(BlockEntity target) {
        pending.removeIf(delivery -> target.getLevel().dimension().equals(delivery.dimension)
                && target.getBlockPos().equals(delivery.pos));
        wakeAndSave();
    }
    private void wakeAndSave() {
        saveChanges();
        node.ifPresent((grid, gridNode) -> grid.getTickManager().alertDevice(gridNode));
    }
    @Override public boolean isBusy() { refreshFactoryMode();return !recovered.isEmpty()||!pending.isEmpty() || super.isBusy(); }

    private static KeyCounter copyCounter(KeyCounter original) {
        var result = new KeyCounter(); result.addAll(original); return result;
    }
    private static KeyCounter[] copy(KeyCounter[] inputs) { return portion(inputs, 1, 1); }
    private static KeyCounter[] portion(KeyCounter[] inputs, long count, long total) {
        var result = new KeyCounter[inputs.length];
        for (int i = 0; i < inputs.length; i++) {
            result[i] = new KeyCounter();
            for (var stack : inputs[i]) result[i].add(stack.getKey(), Math.multiplyExact(stack.getLongValue() / total, count));
        }
        return result;
    }
    private static long operations(IPatternDetails pattern, KeyCounter[] inputs) {
        if (pattern.getInputs().length != inputs.length) return 0;
        long result = 0;
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i].size() != 1) return 0;
            var actual = inputs[i].getFirstEntry();
            long unit = 0;
            for (var possible : pattern.getInputs()[i].getPossibleInputs()) if (possible.what().equals(actual.getKey())) {
                unit = Math.multiplyExact(possible.amount(), pattern.getInputs()[i].getMultiplier()); break;
            }
            if (unit <= 0 || actual.getLongValue() <= 0 || actual.getLongValue() % unit != 0) return 0;
            long count = actual.getLongValue() / unit;
            if (result != 0 && count != result) return 0;
            result = count;
        }
        return result;
    }
    private static KeyCounter flatten(IPatternDetails pattern, KeyCounter[] inputs) {
        var result = new KeyCounter();
        pattern.pushInputsToExternalInventory(copy(inputs), result::add);
        return result;
    }

    @Override public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeToNBT(tag, registries);
        marker.writeToNBT(tag, MARKER, registries);
        tag.putBoolean(BRIDGE_MODE, networkBridge);
        var products = new ListTag();
        for (var stack : recovered) products.add(GenericStack.writeTag(registries,
                new GenericStack(stack.getKey(), stack.getLongValue())));
        tag.put(RECOVERED, products);
        var list = new ListTag();
        for (var delivery : pending) {
            var entry = new CompoundTag();
            entry.putString("dimension", delivery.dimension.location().toString());
            entry.putLong("pos", delivery.pos.asLong());
            entry.putString("block", BuiltInRegistries.BLOCK.getKey(delivery.type).toString());
            entry.putInt("face", delivery.face.ordinal());
            var stacks = new ListTag();
            for (var stack : delivery.contents) stacks.add(GenericStack.writeTag(registries,
                    new GenericStack(stack.getKey(), stack.getLongValue())));
            entry.put("stacks", stacks); list.add(entry);
        }
        tag.put(PENDING, list);
    }
    @Override public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.readFromNBT(tag, registries);
        marker.setItemDirect(0, ItemStack.EMPTY);
        marker.readFromNBT(tag, MARKER, registries);
        if (!marker.getStackInSlot(0).isEmpty() && !isMachineItem(marker.getStackInSlot(0))) marker.clear();
        // Old providers chose remote routing by marker presence. Keep their installed behavior on upgrade.
        networkBridge = tag.contains(BRIDGE_MODE, Tag.TAG_BYTE) ? tag.getBoolean(BRIDGE_MODE) : hasMachineMarker();
        recovered.reset();
        for (var raw : tag.getList(RECOVERED, Tag.TAG_COMPOUND)) {
            var stack = GenericStack.readTag(registries, (CompoundTag) raw);
            if (stack != null && stack.amount() > 0) recovered.add(stack.what(), stack.amount());
        }
        resetRecoveryTargets();
        pending.clear();
        for (var raw : tag.getList(PENDING, Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) raw;
            var contents = new KeyCounter();
            for (var stackTag : entry.getList("stacks", Tag.TAG_COMPOUND)) {
                var stack = GenericStack.readTag(registries, (CompoundTag) stackTag);
                if (stack != null && stack.amount() > 0) contents.add(stack.what(), stack.amount());
            }
            pending.add(new Delivery(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(entry.getString("dimension"))),
                    BlockPos.of(entry.getLong("pos")), BuiltInRegistries.BLOCK.get(ResourceLocation.parse(entry.getString("block"))),
                    Direction.from3DDataValue(entry.getInt("face")), contents, null));
        }
    }
    @Override public void addDrops(List<ItemStack> drops) {
        super.addDrops(drops);
        for (var stack : recovered) stack.getKey().addDrops(stack.getLongValue(), drops,
                host.getBlockEntity().getLevel(), host.getBlockEntity().getBlockPos());
        for (var delivery : pending) for (var stack : delivery.contents)
            stack.getKey().addDrops(stack.getLongValue(), drops, host.getBlockEntity().getLevel(), host.getBlockEntity().getBlockPos());
    }
    @Override public void clearContent() {
        super.clearContent(); marker.clear(); pending.clear(); recovered.reset(); productKeys.clear();
        networkBridge = false;
        resetRecoveryTargets();
    }
}
