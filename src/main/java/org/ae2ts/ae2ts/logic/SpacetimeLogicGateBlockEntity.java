package org.ae2ts.ae2ts.logic;

import appeng.api.config.Actionable;
import appeng.api.networking.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.StorageHelper;
import appeng.api.util.AECableType;
import appeng.util.inv.AppEngInternalInventory;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.SpacetimeLogicGateRegistration;
import org.ae2ts.ae2ts.request.NetworkRequestRule;
import java.util.*;
import java.util.concurrent.Future;

public final class SpacetimeLogicGateBlockEntity extends BlockEntity implements IInWorldGridNodeHost, ICraftingRequester {
    public static final int ROWS = 32, MARKERS = ROWS * 2;
    public IManagedGridNode node = createNode();
    private CompoundTag nodeSnapshot;
    private final NetworkRequestRule[] rules = new NetworkRequestRule[ROWS];
    private final long[] amounts = new long[MARKERS];
    private final boolean[] enabled = new boolean[MARKERS];
    private final ICraftingLink[] links = new ICraftingLink[ROWS];
    @SuppressWarnings("unchecked")
    private final Future<ICraftingPlan>[] plans = (Future<ICraftingPlan>[]) new Future<?>[ROWS];
    private final IGrid[] planningGrid = new IGrid[ROWS];
    private final int[] retry = new int[ROWS];
    private final String[] status = new String[ROWS];
    private final Map<AEKey, Long> returns = new LinkedHashMap<>();
    private int clock;
    public final AppEngInternalInventory markers = new AppEngInternalInventory(null, MARKERS, 1) {
        @Override protected void onContentsChanged(int slot) { super.onContentsChanged(slot); invalidatePlan(slot / 2); setChanged(); }
    };

    public SpacetimeLogicGateBlockEntity(BlockPos pos, BlockState state) {
        super(SpacetimeLogicGateRegistration.ENTITY.get(), pos, state);
        Arrays.fill(rules, NetworkRequestRule.AT_MOST);
        Arrays.fill(enabled, true);
        Arrays.fill(status, "empty");
    }

    private IManagedGridNode createNode() {
        return GridHelper.createManagedNode(this, new IGridNodeListener<SpacetimeLogicGateBlockEntity>() {
            @Override public void onSaveChanges(SpacetimeLogicGateBlockEntity host, IGridNode n) { host.setChanged(); }
        }).setInWorldNode(true).setFlags().setIdlePowerUsage(1)
                .setExposedOnSides(EnumSet.allOf(Direction.class)).addService(ICraftingRequester.class, this);
    }

    public AEKey key(int index) {
        var stack = GenericStack.fromItemStack(markers.getStackInSlot(index));
        return stack == null ? null : stack.what();
    }
    public NetworkRequestRule rule(int row) { return rules[row]; }
    public long amount(int index) { return amounts[index]; }
    public boolean enabled(int index) { return enabled[index]; }
    public String status(int row) { return status[row]; }
    public boolean busy(int row) { return links[row] != null || plans[row] != null; }
    public long pendingReturn(AEKey key) { return returns.getOrDefault(key, 0L); }
    public void configure(int index, int comparison, long amount) {
        if (index < 0 || index >= MARKERS || comparison < 0 || comparison > 2 || amount < 0) return;
        if (index % 2 == 0) rules[index / 2] = NetworkRequestRule.at(comparison);
        amounts[index] = amount; invalidatePlan(index / 2); setChanged();
    }
    public void toggle(int index) {
        if (index < 0 || index >= MARKERS) return;
        int left = index / 2 * 2;
        boolean next = !(enabled[left] && enabled[left + 1]);
        enabled[left] = enabled[left + 1] = next;
        invalidatePlan(index / 2); setChanged();
    }
    private void invalidatePlan(int row) {
        if (plans[row] != null) plans[row].cancel(true);
        plans[row] = null; planningGrid[row] = null; retry[row] = 0;
    }
    public boolean condition(int row, KeyCounter stock) {
        AEKey input = key(row * 2);
        return input != null && rules[row].matches(Math.max(0, stock.get(input)), amounts[row * 2]);
    }
    public static void tick(Level level, BlockPos pos, BlockState state, SpacetimeLogicGateBlockEntity be) {
        if (!be.node.isReady()) { be.node.setVisualRepresentation(state.getBlock().asItem()); be.node.create(level, pos); }
        if (++be.clock % 20 == 0) be.evaluate();
    }
    private void evaluate() {
        IGrid grid = node.isActive() ? node.getGrid() : null;
        if (grid != null) {
            var iterator = returns.entrySet().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                long sent = StorageHelper.poweredInsert(grid.getEnergyService(), grid.getStorageService().getInventory(), entry.getKey(), entry.getValue(), IActionSource.ofMachine(this));
                if (sent > 0) {
                    if (sent == entry.getValue()) iterator.remove(); else entry.setValue(entry.getValue() - sent);
                    setChanged();
                }
            }
        }
        var stock = grid == null ? null : grid.getStorageService().getCachedInventory();
        int inFlight = 0;
        for (var plan : plans) if (plan != null) inFlight++;
        for (int row = 0; row < ROWS; row++) {
            if (links[row] != null && (links[row].isCanceled() || links[row].isDone())) { links[row] = null; setChanged(); }
            if (links[row] != null) { status[row] = "crafting"; continue; }
            if (grid == null || !enabled[row * 2] || !enabled[row * 2 + 1] || key(row * 2) == null || key(row * 2 + 1) == null || amounts[row * 2 + 1] == 0 || !condition(row, stock)) {
                if (plans[row] != null) { invalidatePlan(row); inFlight--; }
                status[row] = grid == null ? "offline" : !enabled[row * 2] || !enabled[row * 2 + 1] ? "paused" : key(row * 2) == null || key(row * 2 + 1) == null || amounts[row * 2 + 1] == 0 ? "empty" : "condition";
                continue;
            }
            if (plans[row] != null && planningGrid[row] != grid) { invalidatePlan(row); inFlight--; }
            if (!returns.isEmpty()) {
                if (plans[row] != null) { invalidatePlan(row); inFlight--; }
                status[row] = "returning"; continue;
            }
            if (retry[row] > 0) { retry[row]--; continue; }
            var service = grid.getCraftingService();
            var source = IActionSource.ofMachine(this);
            if (plans[row] == null) {
                if (!service.isCraftable(key(row * 2 + 1))) { status[row] = "no_pattern"; retry[row] = 4; continue; }
                if (inFlight >= 2) { status[row] = "waiting"; continue; }
                plans[row] = service.beginCraftingCalculation(level, () -> source, key(row * 2 + 1), amounts[row * 2 + 1], CalculationStrategy.REPORT_MISSING_ITEMS);
                planningGrid[row] = grid; inFlight++; status[row] = "planning";
            } else if (plans[row].isDone()) {
                try {
                    var plan = plans[row].get();
                    if (plan.simulation()) { status[row] = "missing"; }
                    else if (!plan.finalOutput().what().equals(key(row * 2 + 1)) || plan.finalOutput().amount() != amounts[row * 2 + 1]) { status[row] = "missing"; }
                    else {
                        // Previous rows may have consumed the condition resource during this evaluation.
                        var freshStock = new KeyCounter(); grid.getStorageService().getInventory().getAvailableStacks(freshStock);
                        if (!condition(row, freshStock)) status[row] = "condition";
                        else {
                            var result = service.submitJob(plan, this, null, false, source);
                            if (result.successful() && result.link() != null) { links[row] = result.link(); status[row] = "crafting"; setChanged(); }
                            else status[row] = "no_cpu";
                        }
                    }
                } catch (InterruptedException ex) { Thread.currentThread().interrupt(); status[row] = "waiting"; }
                catch (java.util.concurrent.ExecutionException | java.util.concurrent.CancellationException ex) { status[row] = "missing"; }
                plans[row] = null; planningGrid[row] = null; inFlight--; retry[row] = 4;
            }
        }
    }

    @Override public ImmutableSet<ICraftingLink> getRequestedJobs() {
        var result = ImmutableSet.<ICraftingLink>builder();
        for (var link : links) if (link != null && !link.isDone() && !link.isCanceled()) result.add(link);
        return result.build();
    }
    @Override public long insertCraftedItems(ICraftingLink link, AEKey what, long amount, Actionable mode) {
        if (!node.isActive() || !Arrays.asList(links).contains(link) || amount <= 0) return 0;
        var grid = node.getGrid();
        long sent = StorageHelper.poweredInsert(grid.getEnergyService(), grid.getStorageService().getInventory(), what, amount, IActionSource.ofMachine(this), mode);
        // AE may finish a job even when its requester cannot insert the final output.
        // Hold accepted real products until network space is available; never start more batches meanwhile.
        long old = returns.getOrDefault(what, 0L);
        long held = returns.containsKey(what) || returns.size() < 64 ? Math.min(amount - sent, Long.MAX_VALUE - old) : 0;
        if (mode == Actionable.MODULATE && held > 0) { returns.put(what, old + held); setChanged(); }
        return sent + held;
    }
    @Override public void jobStateChange(ICraftingLink link) {
        for (int row = 0; row < ROWS; row++) if (links[row] == link) { links[row] = null; retry[row] = 0; setChanged(); }
    }
    public void cancelRequests() {
        for (int row = 0; row < ROWS; row++) { invalidatePlan(row); if (links[row] != null) { links[row].cancel(); links[row] = null; } }
        setChanged();
    }
    @Override public IGridNode getGridNode(Direction side) { return node.getNode(); }
    @Override public IGridNode getActionableNode() { return node.getNode(); }
    @Override public AECableType getCableConnectionType(Direction side) { return AECableType.SMART; }
    public CompoundTag itemData() { var tag = new CompoundTag(); writeConfig(tag, level.registryAccess()); return tag; }
    private void writeConfig(CompoundTag tag, HolderLookup.Provider registries) {
        markers.writeToNBT(tag, "Markers", registries);
        for (int i = 0; i < MARKERS; i++) { tag.putLong("Amount" + i, amounts[i]); tag.putBoolean("Enabled" + i, enabled[i]); }
        for (int row = 0; row < ROWS; row++) tag.putInt("Rule" + row, rules[row].ordinal());
        var pending = new ListTag();
        for (var entry : returns.entrySet()) {
            var saved = new CompoundTag(); saved.put("Key", entry.getKey().toTagGeneric(registries)); saved.putLong("Amount", entry.getValue()); pending.add(saved);
        }
        tag.put("Returns", pending);
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries); node.saveToNBT(tag); writeConfig(tag, registries);
        for (int row = 0; row < ROWS; row++) if (links[row] != null) { var saved = new CompoundTag(); links[row].writeToNBT(saved); tag.put("Job" + row, saved); }
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries); if (!node.isReady()) node.loadFromNBT(tag);
        for (int row = 0; row < ROWS; row++) { invalidatePlan(row); links[row] = null; }
        for (int i = 0; i < MARKERS; i++) markers.setItemDirect(i, net.minecraft.world.item.ItemStack.EMPTY);
        markers.readFromNBT(tag, "Markers", registries);
        for (int i = 0; i < MARKERS; i++) { amounts[i] = Math.max(0, tag.getLong("Amount" + i)); enabled[i] = !tag.contains("Enabled" + i) || tag.getBoolean("Enabled" + i); }
        // Old saves had two switches per pair. Preserve the pair's effective enabled state.
        for (int row = 0; row < ROWS; row++) enabled[row * 2] = enabled[row * 2 + 1] = enabled[row * 2] && enabled[row * 2 + 1];
        for (int row = 0; row < ROWS; row++) {
            rules[row] = tag.contains("Rule" + row) ? NetworkRequestRule.at(tag.getInt("Rule" + row)) : NetworkRequestRule.AT_MOST;
            if (tag.contains("Job" + row, Tag.TAG_COMPOUND)) links[row] = StorageHelper.loadCraftingLink(tag.getCompound("Job" + row), this);
        }
        returns.clear();
        for (var entry : tag.getList("Returns", Tag.TAG_COMPOUND)) {
            var saved = (CompoundTag) entry; var key = AEKey.fromTagGeneric(registries, saved.getCompound("Key"));
            long amount = saved.getLong("Amount"); if (key != null && amount > 0 && returns.size() < 64) returns.put(key, amount);
        }
    }
    private void stop() {
        for (int row = 0; row < ROWS; row++) invalidatePlan(row);
        if (node.isReady()) { nodeSnapshot = new CompoundTag(); node.saveToNBT(nodeSnapshot); }
        node.destroy();
    }
    @Override public void clearRemoved() { super.clearRemoved(); if (nodeSnapshot != null) { node = createNode(); node.loadFromNBT(nodeSnapshot); nodeSnapshot = null; } }
    @Override public void setRemoved() { stop(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { stop(); super.onChunkUnloaded(); }
}
