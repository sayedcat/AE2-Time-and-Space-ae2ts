package org.ae2ts.ae2ts.hollow;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import appeng.api.networking.IManagedGridNode;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.block.UnificationStructure;
import org.ae2ts.ae2ts.port.MEAssemblyEntity;
import org.ae2ts.ae2ts.port.TimePortEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import static org.ae2ts.ae2ts.hollow.MolecularResources.id;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.items.IItemHandler;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.ae2ts.ae2ts.machine.ProcessingTask;
import org.ae2ts.ae2ts.machine.TierNetworkWork;
import org.ae2ts.ae2ts.machine.TierRecipeCatalog;

/** Sparse work queue. Each active route owns its inputs, paid output and outstanding entropy refund. */
public final class MolecularUnweaver {
    public static final int COST = 256;
    // This is a bound on a single server recipe definition, not on the number of copies.
    public static final int MAX_RECIPE_INPUT = 65536;
    public static final long WORK_PARALLEL = Long.MAX_VALUE;
    public static final long CROSS_THREAD_PARALLEL = Long.MAX_VALUE;

    private final UnificationControllerEntity host;
    private final Map<ResourceLocation, ResourceLocation> choices = new HashMap<>();
    private final Set<ResourceLocation> seen = new LinkedHashSet<>();
    // Keep the fee source and the delivery destination even after the last input has been consumed.
    private record Route(Direction side, boolean assembly, boolean toPort) {
        // No socket is needed when the controller itself pays. Products still go to the output port.
        static final Route CONTROLLER = new Route(null, false, true);
        boolean viaProvider() { return side != null && !assembly; }
    }
    private record Link(Route route, IManagedGridNode node, MachineSource source, PatternProviderBlockEntity provider) {}

    // Manual feeds for the same resource must finish on their original route. CPU orders
    // on distinct providers can progress independently, even for the same resource.
    private record Slot(ResourceLocation target, Route provider) {}
    private final LinkedHashMap<Slot, Job> jobs = new LinkedHashMap<>();
    private final Job idle = new Job();
    private boolean transferring;
    private int nextSocket;
    private final int[] nextSlot = new int[4];
    private Collection<?> recipeSource;

    public void refreshRecipes() {
        var current = host.getLevel().getRecipeManager().getRecipes();
        if (current != recipeSource) {
            recipeSource = current;
            host.notifyPatterns();
        }
    }

    public MolecularUnweaver(UnificationControllerEntity host) { this.host = host; }

    public int taskCount() { return jobs.size(); }
    public boolean busy() { return transferring || !jobs.isEmpty(); }
    public boolean controllerOnline() { return idle.online(); }
    public List<Job> jobs(int offset, int limit) {
        return jobs.values().stream().skip(offset).limit(limit).toList();
    }

    public Job job(int offset) {
        if (jobs.isEmpty()) return idle;
        if (offset <= 0) return jobs.firstEntry().getValue();
        return jobs.values().stream().skip(Math.min(offset, jobs.size()-1)).findFirst().orElse(idle);
    }

    public ProcessingTask task() { return job(0).task(); }
    public long count() { return job(0).count(); }
    public boolean missingEntropy() { return job(0).missingEntropy(); }
    public boolean ordered() { return job(0).ordered(); }
    public boolean invalidOrder() { return job(0).invalidOrder(); }
    public boolean returning() { return job(0).returning(); }
    public boolean portOutput() { return job(0).portOutput(); }
    public boolean routesToPort() { return job(0).routesToPort(); }
    public KeyCounter pendingReturns() { return job(0).pendingReturns(); }
    public ResourceLocation target() { return job(0).target(); }
    public MolecularRecipe selected() { return job(0).selected(); }
    public boolean online() { return job(0).online(); }

    private Job find(UUID id) {
        if (id == null) return null;
        for (var job : jobs.values()) if (id.equals(job.task.id())) return job;
        return null;
    }

    public boolean controlTask(UUID id, ProcessingTask.Action action) {
        var job = find(id);
        return job != null && job.controlTask(id, action);
    }

    public boolean withdraw(ServerPlayer player, ResourceLocation expected) {
        return withdraw(player, expected, task() == null ? null : task().id());
    }

    public boolean withdraw(ServerPlayer player, ResourceLocation expected, UUID id) {
        if (transferring) return false;
        var job = find(id);
        if (job == null) return false;
        transferring = true;
        try {
            if (!job.withdraw(player, expected)) return false;
            if (job.empty()) jobs.remove(job.slot);
            return true;
        } finally { transferring = false; }
    }

    public MolecularRecipe selected(ResourceLocation item, List<MolecularRecipe> options) {
        var id = choices.get(item);
        if (id == null) return options.size() == 1 ? options.getFirst() : null;
        // A removed, explicitly selected recipe must never silently fall back to a different one.
        for (var recipe : options) if (recipe.id().equals(id)) return recipe;
        return null;
    }

    /** Include queued port items and manual filters without transferring anything or reading ME stock. */
    public Set<ResourceLocation> pathItems() {
        var result = new LinkedHashSet<ResourceLocation>();
        if (jobs.isEmpty() && target() != null) result.add(target());
        for (var job : jobs.values()) if (job.target() != null) result.add(job.target());
        for (var side : Direction.Plane.HORIZONTAL) {
            var socket = host.socket(side);
            if (socket instanceof TimePortEntity port && port.isInput()) {
                var inventory = port.machineItems();
                for (int i = 0; i < inventory.getSlots(); i++) {
                    var stack = inventory.getStackInSlot(i);
                    if (!stack.isEmpty()) result.add(BuiltInRegistries.ITEM.getKey(stack.getItem()));
                }
                for (int i = 0; i < TimePortEntity.TANKS; i++) {
                    var stack = port.content(i);
                    if (stack != null && id(stack.what()) != null) result.add(id(stack.what()));
                }
            } else if (socket instanceof MEAssemblyEntity me) {
                for (int i = 0; i < MEAssemblyEntity.PAGES * MEAssemblyEntity.PAGE_SIZE; i++) {
                    var key = me.configuredKey(i);
                    if (key != null && id(key) != null) result.add(id(key));
                }
            }
        }
        result.addAll(seen);
        return result;
    }

    public List<MolecularRecipe> recipes(ResourceLocation id) {
        return MolecularResources.recipes(host.getLevel(), MolecularResources.key(id));
    }

    public boolean locked(ResourceLocation item) {
        for (var job : jobs.values()) if (job.order != null && Objects.equals(job.target(), item)) return true;
        return false;
    }

    public boolean choose(ResourceLocation item, ResourceLocation id) {
        if (transferring || item == null || id == null || locked(item) || !pathItems().contains(item)) return false;
        if (recipes(item).stream().noneMatch(r -> r.id().equals(id))) return false;
        seen.add(item);
        choices.put(item, id);
        for (var job : jobs.values()) if (item.equals(job.target())) job.missingEntropy = false;
        host.setChanged();
        host.notifyPatterns();
        return true;
    }

    private Link link(Route r) {
        if (r == null) return null;
        if (r.side == null)
            return host.node().isActive() ? new Link(r, host.node(), new MachineSource(host), null) : null;
        if (r.assembly) {
            if (!(host.socket(r.side) instanceof MEAssemblyEntity me) || !me.node().isActive()) return null;
            return new Link(r, me.node(), new MachineSource(me), null);
        }
        var provider = host.provider(r.side);
        if (provider == null || !provider.getMainNode().isActive()) return null;
        return new Link(r, provider.getMainNode(), new MachineSource(provider), provider);
    }

    private Link defaultLink(boolean toPort) {
        for (var side : Direction.Plane.HORIZONTAL) {
            var link = link(new Route(side, false, toPort));
            if (link != null) return link;
        }
        for (var side : Direction.Plane.HORIZONTAL) {
            var link = link(new Route(side, true, true));
            if (link != null) return link;
        }
        return link(Route.CONTROLLER);
    }

    private Route providerRoute(PatternProviderBlockEntity provider) {
        if (provider.isRemoved() || UnificationStructure.owner(provider) != host) return null;
        for (var side : Direction.Plane.HORIZONTAL)
            if (host.provider(side) == provider) return new Route(side, false, false);
        return null;
    }

    private long room(Route source, AEKey key, boolean cpu) {
        var target = id(key);
        if (source == null || target == null) return 0;
        var job = jobs.get(new Slot(target, cpu ? source : null));
        if (job == null) return jobs.size() < CROSS_THREAD_PARALLEL ? Long.MAX_VALUE : 0;
        if (!source.equals(job.route) || job.held() || job.returning()
                || job.intake.size() >= 64 && job.intake.get(key) == 0) return 0;
        return Long.MAX_VALUE - job.count();
    }

    private void deposit(Route source, AEKey key, long quantity, MolecularRecipe order) {
        var slot = new Slot(id(key), order == null ? null : source);
        var job = jobs.computeIfAbsent(slot, k -> {
            var created = new Job();
            created.task = ProcessingTask.start();
            created.slot = k;
            created.route = source;
            created.order = order;
            return created;
        });
        job.last = idle.last = key;
        seen.add(slot.target);
        job.intake.add(key, quantity);
        host.setChanged();
    }

    // Retained automation capabilities must stop working as soon as a socket or the frame changes.
    public IItemHandler inlet(PatternProviderBlockEntity provider) {
        return new IItemHandler() {
            private int accept(int slot, ItemStack stack, boolean simulate) {
                if (slot != 0 || host.getLevel() == null || host.getLevel().isClientSide) return 0;
                if (stack.isEmpty() || !host.formed() || transferring) return 0;
                var key = AEItemKey.of(stack);
                if (MolecularResources.recipes(host.getLevel(), key).isEmpty()) return 0;
                Route source;
                if (provider != null) source = providerRoute(provider);
                else {
                    var existing = jobs.get(new Slot(id(key), null));
                    var current = existing != null ? link(existing.route) : defaultLink(false);
                    if (current == null || existing != null && current.route.toPort && current.route.viaProvider()) return 0;
                    source = current.route;
                }
                int accepted = (int)Math.min(stack.getCount(), room(source, key, false));
                if (!simulate && accepted > 0) deposit(source, key, accepted, null);
                return accepted;
            }
            public int getSlots() { return 1; }
            public int getSlotLimit(int slot) { return Integer.MAX_VALUE; }
            public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
            public boolean isItemValid(int slot, ItemStack stack) { return accept(slot, stack, true) > 0; }
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                int n = accept(slot, stack, simulate);
                return n == 0 ? stack : stack.copyWithCount(stack.getCount() - n);
            }
            public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        };
    }

    // Only advertise processing patterns for a valid inverse recipe.
    private static boolean matches(IPatternDetails pattern, AEKey key, MolecularRecipe r) {
        var input = new TierRecipeCatalog.Input(List.of(key), r.required());
        return TierNetworkWork.matches(pattern, new TierRecipeCatalog.Entry(r.id(), 5, List.of(input),
                r.materials(), 1, 0, 0));
    }

    public boolean supports(IPatternDetails pattern) {
        if (!pattern.supportsPushInputsToExternalInventory() || pattern.getInputs().length != 1) return false;
        var choices = pattern.getInputs()[0].getPossibleInputs();
        if (choices.length != 1) return false;
        var key = choices[0].what();
        var options = MolecularResources.recipes(host.getLevel(), key);
        var chosen = selected(id(key), options);
        return chosen != null ? matches(pattern, key, chosen) : options.stream().anyMatch(r -> matches(pattern, key, r));
    }

    public long orderRoom(PatternProviderBlockEntity provider, IPatternDetails pattern) {
        if (transferring || !supports(pattern)) return 0;
        var key = pattern.getInputs()[0].getPossibleInputs()[0].what();
        return room(providerRoute(provider), key, true);
    }

    public boolean acceptOrder(PatternProviderBlockEntity provider, IPatternDetails pattern, KeyCounter[] inputs) {
        var source = providerRoute(provider);
        if (source == null || !provider.getMainNode().isActive()) return false;
        if (transferring || inputs.length != 1 || inputs[0].size() != 1 || !supports(pattern)) return false;
        var actual = inputs[0].iterator().next();
        var key = actual.getKey();
        if (actual.getLongValue() <= 0 || actual.getLongValue() > room(source, key, true))
            return false;
        var declared = pattern.getInputs()[0];
        var primary = declared.getPossibleInputs()[0];
        var expected = primary.what();
        if (id(key) == null || !id(key).equals(id(expected))) return false;
        long unit;
        try { unit = Math.multiplyExact(primary.amount(), declared.getMultiplier()); }
        catch (ArithmeticException invalid) { return false; }
        if (unit <= 0 || actual.getLongValue() % unit != 0) return false;
        // A CPU retains ownership until a player settles any ambiguity.
        var options = MolecularResources.recipes(host.getLevel(), key);
        var chosen = selected(id(key), options);
        if (chosen == null) {
            if (seen.add(id(key))) host.setChanged();
            if (jobs.isEmpty() && !Objects.equals(target(), id(key)) && (idle.last == null || idle.recipes().isEmpty() || selected() != null)) {
                idle.last = key;
                host.setChanged();
            }
            return false;
        }
        if (!matches(pattern, expected, chosen)) return false;
        var existing = jobs.get(new Slot(id(key), source));
        if (existing != null && !chosen.equals(existing.order)) return false;
        deposit(source, key, actual.getLongValue(), chosen);
        inputs[0].clear();
        return true;
    }

    // Limit the aggregate debit and each distinct result before multiplying. Any
    // remaining input stays in the job for the next payment, never rounded away.
    private static long payable(Link pay, MolecularRecipe recipe, long batches) {
        batches = Math.min(batches, Math.min(WORK_PARALLEL, Long.MAX_VALUE / COST));
        for (var part : recipe.materials()) batches = Math.min(batches, Long.MAX_VALUE / part.amount());
        if (batches <= 0 || pay == null || pay.node.getGrid() == null) return 0;
        var network = pay.node.getGrid().getStorageService().getInventory();
        long available = network.extract(AEItemKey.of(ModItem.ENTROPY.get()), batches * COST,
                Actionable.SIMULATE, pay.source);
        return Math.min(available / COST, batches);
    }

    // Do not drain a whole ME inventory into a full port. Keep at most one
    // outstanding batch when the output or the entropy supply is blocked.
    private long wanted(Link pay, AEKey key, long available, MEStorage source) {
        long free = room(pay.route, key, false);
        if (free <= 0 || available <= 0) return 0;
        var options = MolecularResources.recipes(host.getLevel(), key);
        if (options.isEmpty()) return 0;
        var job = jobs.get(new Slot(id(key), null));
        long staged = job == null ? 0 : job.count();
        var recipe = selected(id(key), options);
        if (recipe == null) return staged == 0 && key instanceof AEItemKey ? 1 : 0;
        int unit = recipe.required();
        if (staged >= unit) return 0;
        long stock = Math.min(available, free);
        if (source != null) stock = source.extract(key, stock, Actionable.SIMULATE, pay.source);
        if (stock <= 0) return 0;
        long batches = (staged + stock) / unit;
        if (batches > 1) {
            batches = payable(pay, recipe, batches);
            for (var part : recipe.materials()) {
                if (batches <= 1) break;
                long space = 0;
                for (var side : Direction.Plane.HORIZONTAL)
                    if (host.socket(side) instanceof TimePortEntity port && !port.isInput())
                        space += port.outputRoom(part.what());
                batches = Math.min(batches, space / part.amount());
            }
        }
        long take = Math.max(1, batches) * unit - staged;
        if (take > stock && !(key instanceof AEItemKey)) return 0;
        return Math.min(take, stock);
    }

    private void collect() {
        int start = nextSocket++ & 3;
        for (int i = 0; i < 4; i++) {
            int socketIndex = (start + i) & 3;
            var side = Direction.from2DDataValue(socketIndex);
            var socket = host.socket(side);
            if (socket instanceof TimePortEntity port && port.isInput()) {
                // Treat matching stacks and tanks as one offer, checking payment and output space once per key.
                var offers = new LinkedHashMap<AEKey, Integer>();
                var items = port.machineItems();
                for (int slot = 0; slot < items.getSlots(); slot++) {
                    var stack = items.getStackInSlot(slot);
                    if (!stack.isEmpty()) offers.merge(AEItemKey.of(stack), stack.getCount(), Integer::sum);
                }
                for (int slot = 0; slot < TimePortEntity.TANKS; slot++) {
                    var stack = port.content(slot);
                    if (stack != null) offers.merge(stack.what(), (int)stack.amount(), Integer::sum);
                }
                if (offers.isEmpty()) continue;
                var pay = defaultLink(true);
                if (pay == null) continue;
                for (var offer : offers.entrySet()) {
                    var key = offer.getKey();
                    int amount = (int)wanted(pay, key, offer.getValue(), null);
                    if (amount <= 0 || port.machineDrain(key, amount, true) != amount) continue;
                    long extracted = port.machineDrain(key, amount, false);
                    if (extracted > 0) deposit(pay.route, key, extracted, null);
                }
            } else if (socket instanceof MEAssemblyEntity me && me.mode() == MEAssemblyEntity.Mode.MANUAL) {
                var pay = link(new Route(side, true, true));
                if (pay == null || pay.node.getGrid() == null) continue;
                var network = pay.node.getGrid().getStorageService().getInventory();
                // Resume at the next filter after four ME lookups.
                int slots = MEAssemblyEntity.PAGES * MEAssemblyEntity.PAGE_SIZE;
                int attempts = 0;
                for (int scanned = 0; scanned < slots && attempts < 4; scanned++) {
                    var key = me.collectibleKey(Math.floorMod(nextSlot[socketIndex]++, slots));
                    if (key == null || room(pay.route, key, false) == 0) continue;
                    attempts++;
                    long amount = wanted(pay, key, Long.MAX_VALUE, network);
                    if (amount <= 0) continue;
                    long got = network.extract(key, amount, Actionable.MODULATE, pay.source);
                    if (got > 0) deposit(pay.route, key, got, null);
                }
            }
        }
    }

    public void tick() {
        if (transferring || !host.formed()) return;
        transferring = true;
        try {
            collect();
            for (var it = jobs.values().iterator(); it.hasNext();) {
                var job = it.next();
                job.process();
                if (job.empty()) it.remove();
            }
        } finally { transferring = false; }
    }

    public final class Job {
        private Slot slot;
        private Route route;
        private AEKey last;
        private final KeyCounter intake = new KeyCounter(), returns = new KeyCounter();
        private long refund;
        private boolean missingEntropy;
        private ProcessingTask task;
        // The CPU planned this exact recipe. Never substitute a new equation after reload.
        private MolecularRecipe order;

        private boolean empty() { return intake.isEmpty() && !returning(); }
        public boolean online() {
            if (!host.formed()) return host.node().isActive();
            return (route == null ? defaultLink(false) : link(route)) != null;
        }

        public ProcessingTask task() { return intake.isEmpty() && !returning() ? null : task; }
        private boolean held() { return task() != null && task.phase() != ProcessingTask.Phase.RUNNING; }

        private boolean controlTask(UUID id, ProcessingTask.Action action) {
            if (transferring || task() == null || !task.id().equals(id)) return false;
            var next = task.change(action);
            if (next == task) return false;
            task = next;
            if (task.refunding()) {
                order = null;
                missingEntropy = false;
            }
            host.setChanged();
            return true;
        }
        public boolean returning() { return refund > 0 || !returns.isEmpty(); }
        public boolean portOutput() { return route != null && route.toPort && !returns.isEmpty(); }
        public boolean routesToPort() { return route != null && route.toPort; }
        public List<GenericStack> bufferedProducts() {
            var products = new ArrayList<GenericStack>();
            for (var e : returns) products.add(new GenericStack(e.getKey(), e.getLongValue()));
            return List.copyOf(products);
        }
        public boolean missingEntropy() { return missingEntropy; }
        public boolean ordered() { return order != null; }
        public boolean invalidOrder() { return order != null && !order.equals(selected()); }
        public KeyCounter pendingReturns() {
            var result = new KeyCounter();
            result.addAll(returns);
            if (task() != null && task.refunding()) result.addAll(intake);
            if (refund > 0) result.add(AEItemKey.of(ModItem.ENTROPY.get()), refund);
            return result;
        }

        public long count() {
            long count = 0;
            for (var e : intake) count += e.getLongValue();
            return count;
        }

        public ResourceLocation target() {
            return last == null ? null : id(last);
        }

        public List<MolecularRecipe> recipes() {
            return MolecularResources.recipes(host.getLevel(), last);
        }

        public MolecularRecipe selected() {
            return last == null ? null : MolecularUnweaver.this.selected(target(), recipes());
        }

        private boolean withdraw(ServerPlayer player, ResourceLocation expected) {
            if (held() || intake.isEmpty() || !Objects.equals(expected, target())) return false;
            if (ordered() && !invalidOrder()) return false;
            var entry = intake.iterator().next();
            var key = entry.getKey();
            long n = 0;
            if (key instanceof AEItemKey item) {
                n = Math.min(item.getMaxStackSize(), entry.getLongValue());
            } else {
                for (var side : Direction.Plane.HORIZONTAL) {
                    if (host.socket(side) instanceof TimePortEntity port && port.isInput()) {
                        n += port.restoreInput(key, entry.getLongValue() - n);
                        if (n == entry.getLongValue()) break;
                    }
                }
                if (n <= 0) return false;
            }
            intake.remove(key, n);
            intake.removeZeros();
            if (intake.isEmpty()) order = null;
            missingEntropy = false;
            host.setChanged();
            if (key instanceof AEItemKey item) player.getInventory().placeItemBackInInventory(item.toStack((int)n));
            return true;
        }

        private void process() {
            if (held()) {
                if (task.refunding()) refundTask(link(route));
                return;
            }
            var pay = link(route);
            if (returning()) {
                flush(pay);
                return;
            }
            if (pay == null || pay.node.getGrid() == null) return;
            var recipe = selected();
            long total = count();
            if (recipe == null || total < recipe.required() || order != null && !order.equals(recipe)) return;
            long batches = payable(pay, recipe, total / recipe.required());
            missingEntropy = batches == 0;
            if (missingEntropy) return;

            long fee = batches * COST;
            var network = pay.node.getGrid().getStorageService().getInventory();
            long paid = network.extract(AEItemKey.of(ModItem.ENTROPY.get()), fee, Actionable.MODULATE, pay.source);
            if (paid != fee) {
                if (paid > 0) refund = paid;
                missingEntropy = true;
            } else {
                long remaining = batches * recipe.required();
                for (var entry : intake) {
                    long used = Math.min(remaining, entry.getLongValue());
                    entry.setValue(entry.getLongValue() - used);
                    remaining -= used;
                    if (remaining == 0) break;
                }
                intake.removeZeros();
                if (intake.isEmpty()) order = null;
                for (var part : recipe.materials()) returns.add(part.what(), part.amount() * batches);
            }
            host.setChanged();
            flush(pay);
        }

        private void refundTask(Link pay) {
            if (pay == null || pay.node.getGrid() == null) return;
            var storage = pay.node.getGrid().getStorageService().getInventory();
            // Prevent the same manual filter from pulling the refund straight back out.
            if (route.assembly && host.socket(route.side) instanceof MEAssemblyEntity assembly) {
                for (var entry : intake) assembly.holdFilter(entry.getKey());
            }
            // Unconsumed inputs, short fee debits and already-made products are disjoint.
            for (var stock : List.of(intake, returns)) {
                for (var entry : stock) {
                    long moved = storage.insert(entry.getKey(), entry.getLongValue(), Actionable.MODULATE, pay.source);
                    if (moved > 0) {
                        entry.setValue(entry.getLongValue() - moved);
                        host.setChanged();
                    }
                }
                stock.removeZeros();
            }
            refundEntropy(pay);
        }

        private void refundEntropy(Link pay) {
            // A short entropy debit is always returned to the paying network, never to a product port.
            if (refund > 0 && pay != null && pay.node.getGrid() != null) {
                long moved = pay.node.getGrid().getStorageService().getInventory().insert(
                        AEItemKey.of(ModItem.ENTROPY.get()), refund, Actionable.MODULATE, pay.source);
                if (moved > 0) { refund -= moved; host.setChanged(); }
            }
        }

        private void flush(Link pay) {
            refundEntropy(pay);
            if (returns.isEmpty() || route == null) return;
            if (!route.toPort) {
                if (pay != null && pay.provider != null) flushProvider(host, returns, pay.provider);
                return;
            }
            // Paid port products need no network. Retain every unaccepted unit until a port can take it.
            for (var side : Direction.Plane.HORIZONTAL) {
                if (!(host.socket(side) instanceof TimePortEntity port) || port.isInput()) continue;
                for (var e : returns) {
                    long moved;
                    if (e.getKey() instanceof AEItemKey key) {
                        int offered = (int)Math.min(e.getLongValue(), port.outputRoom(key));
                        if (offered == 0) continue;
                        moved = offered - ItemHandlerHelper.insertItemStacked(port.machineItems(), key.toStack(offered), false).getCount();
                    } else {
                        moved = port.machineFill(e.getKey(), e.getLongValue());
                    }
                    if (moved > 0) { e.setValue(e.getLongValue() - moved); host.setChanged(); }
                }
                returns.removeZeros();
                if (returns.isEmpty()) break;
            }
        }

        private CompoundTag save(HolderLookup.Provider registries, boolean tanksOnly) {
            var tag = new CompoundTag();
            if (route != null && !empty()) {
                if (route.side == null) tag.putBoolean("Controller", true);
                else tag.putInt("Side", route.side.get3DDataValue());
                tag.putBoolean("Assembly", route.assembly);
                tag.putBoolean("ToPort", route.toPort);
            }
            if (task() != null) task.save(tag);
            if (slot != null && slot.provider != null) tag.putBoolean("ProviderOrder", true);
            if (!tanksOnly) tag.putLong("Refund", refund);
            tag.put("Input", write(intake, registries, tanksOnly));
            tag.put("Returns", write(returns, registries, tanksOnly));
            if (order != null) {
                tag.putString("Order", order.id().toString());
                tag.putInt("OrderSize", order.required());
                var outputs = new ListTag();
                for (var part : order.materials()) outputs.add(GenericStack.writeTag(registries, part));
                tag.put("OrderOutputs", outputs);
            }
            if (last != null) tag.putString("Last", target().toString());
            return tag;
        }

        private void load(CompoundTag tag, HolderLookup.Provider registries) {
            var side = Direction.from3DDataValue(tag.getInt("Side"));
            route = tag.getBoolean("Controller") ? Route.CONTROLLER
                    : side.getAxis().isHorizontal() ? new Route(side, tag.getBoolean("Assembly"), tag.getBoolean("ToPort")) : null;
            refund = Math.max(0, tag.getLong("Refund"));
            read(intake, tag.getList("Input", Tag.TAG_COMPOUND), registries);
            read(returns, tag.getList("Returns", Tag.TAG_COMPOUND), registries);
            task = !intake.isEmpty() || returning() ? ProcessingTask.load(tag) : null;
            missingEntropy = false;
            order = null;
            if (!intake.isEmpty() && tag.contains("Order", Tag.TAG_STRING)) {
                var outputs = new ArrayList<GenericStack>();
                for (var raw : tag.getList("OrderOutputs", Tag.TAG_COMPOUND)) {
                    var part = GenericStack.readTag(registries, (CompoundTag)raw);
                    if (part == null) {
                        outputs.clear();
                        break;
                    }
                    outputs.add(part);
                }
                order = new MolecularRecipe(ResourceLocation.parse(tag.getString("Order")),
                        tag.getInt("OrderSize"), List.copyOf(outputs));
            }
            var id = tag.contains("Last", Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString("Last")) : null;
            last = intake.isEmpty() ? MolecularResources.key(id) : intake.iterator().next().getKey();
            slot = new Slot(target(), tag.getBoolean("ProviderOrder") || order != null ? route : null);
        }
    }

    static void flushProvider(BlockEntity host, KeyCounter stock, PatternProviderBlockEntity provider) {
        var inv = provider.getLogic().getReturnInv();
        var source = new MachineSource(provider);
        for (var e : stock) {
            long moved = inv.insert(e.getKey(), e.getLongValue(), Actionable.MODULATE, source);
            if (moved > 0) {
                e.setValue(e.getLongValue() - moved);
                host.setChanged();
            }
        }
        stock.removeZeros();
    }

    public void preserveTanks(List<ItemStack> drops) {
        var root = new CompoundTag();
        save(root, host.getLevel().registryAccess(), true);
        if (!root.contains("MolecularUnweaving")) return;
        root.putString("id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(host.getType()).toString());
        for (var drop : drops) if (drop.is(host.getBlockState().getBlock().asItem())) {
            drop.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,
                    net.minecraft.world.item.component.CustomData.of(root));
            break;
        }
    }

    public void drop() {
        for (var it = jobs.values().iterator(); it.hasNext();) {
            var job = it.next();
            dropStock(host, job.intake);
            dropStock(host, job.returns);
            if (job.refund > 0) {
                var fee = new KeyCounter();
                fee.add(AEItemKey.of(ModItem.ENTROPY.get()), job.refund);
                dropStock(host, fee);
                job.refund = 0;
            }
            if (job.intake.isEmpty()) job.order = null;
            if (job.empty()) it.remove();
        }
    }

    static void dropStock(BlockEntity host, KeyCounter stock) {
        var level = host.getLevel();
        if (level == null || level.isClientSide) return;
        var pos = host.getBlockPos().getCenter();
        for (var e : stock) {
            if (!(e.getKey() instanceof AEItemKey key)) continue;
            long left = e.getLongValue();
            e.setValue(0);
            while (left > 0) {
                long n = left > LargeDrop.VANILLA_LIMIT ? left : Math.min(left, key.getMaxStackSize());
                var drop = new ItemEntity(level, pos.x, pos.y, pos.z, key.toStack((int)Math.min(n, key.getMaxStackSize())));
                if (n > LargeDrop.VANILLA_LIMIT) ((LargeDrop)drop).ae2ts$count(n);
                drop.setDefaultPickUpDelay();
                level.addFreshEntity(drop);
                left -= n;
            }
        }
        stock.removeZeros();
    }

    static ListTag write(KeyCounter stock, HolderLookup.Provider registries) {
        return write(stock, registries, false);
    }

    private static ListTag write(KeyCounter stock, HolderLookup.Provider registries, boolean tanksOnly) {
        var list = new ListTag();
        for (var e : stock) {
            if (tanksOnly && e.getKey() instanceof AEItemKey) continue;
            list.add(GenericStack.writeTag(registries, new GenericStack(e.getKey(), e.getLongValue())));
        }
        return list;
    }

    static void read(KeyCounter stock, ListTag list, HolderLookup.Provider registries) {
        stock.clear();
        for (var raw : list) {
            var entry = GenericStack.readTag(registries, (CompoundTag)raw);
            if (entry != null && entry.amount() > 0 && id(entry.what()) != null)
                stock.add(entry.what(), entry.amount());
        }
    }

    public void save(CompoundTag root, HolderLookup.Provider registries) {
        save(root, registries, false);
    }

    private void save(CompoundTag root, HolderLookup.Provider registries, boolean tanksOnly) {
        // The first task keeps the original save format, including its task UUID.
        CompoundTag tag = null;
        var more = new ListTag();
        for (var job : jobs.values()) {
            var entry = job.save(registries, tanksOnly);
            if (tanksOnly && entry.getList("Input", Tag.TAG_COMPOUND).isEmpty()
                    && entry.getList("Returns", Tag.TAG_COMPOUND).isEmpty()) continue;
            if (tag == null) tag = entry;
            else more.add(entry);
        }
        if (tag == null) {
            if (tanksOnly) return;
            tag = idle.save(registries, false);
        }
        if (!more.isEmpty()) tag.put("OtherJobs", more);
        var memory = new CompoundTag();
        choices.forEach((item, recipe) -> memory.putString(item.toString(), recipe.toString()));
        tag.put("Choices", memory);
        var history = new ListTag();
        for (var item : seen) history.add(StringTag.valueOf(item.toString()));
        tag.put("PathItems", history);
        root.put("MolecularUnweaving", tag);
    }

    public void load(CompoundTag root, HolderLookup.Provider registries) {
        var tag = root.getCompound("MolecularUnweaving");
        recipeSource = null;
        jobs.clear();
        var first = new Job();
        first.load(tag, registries);
        idle.last = first.last;
        if (!first.empty()) jobs.put(first.slot, first);
        for (var raw : tag.getList("OtherJobs", Tag.TAG_COMPOUND)) {
            var job = new Job();
            job.load((CompoundTag)raw, registries);
            if (!job.empty()) jobs.put(job.slot, job);
        }
        seen.clear();
        for (var raw : tag.getList("PathItems", Tag.TAG_STRING)) {
            var item = ResourceLocation.tryParse(raw.getAsString());
            if (item != null) seen.add(item);
        }
        if (target() != null) seen.add(target());
        choices.clear();
        var memory = tag.getCompound("Choices");
        for (var key : memory.getAllKeys()) {
            var item = ResourceLocation.tryParse(key);
            var recipe = ResourceLocation.tryParse(memory.getString(key));
            if (item != null && recipe != null) {
                choices.put(item, recipe);
                seen.add(item);
            }
        }
    }
}
