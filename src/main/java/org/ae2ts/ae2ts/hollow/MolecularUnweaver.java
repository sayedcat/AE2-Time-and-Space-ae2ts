package org.ae2ts.ae2ts.hollow;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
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

/** One intake per chemical bond ripper. Unpaid input and paid output always have separate, persistent owners. */
public final class MolecularUnweaver {
    public static final int COST = 256, CAPACITY = 65536;
    private final UnificationControllerEntity host;
    private final Map<ResourceLocation, ResourceLocation> choices = new HashMap<>();
    private final Set<ResourceLocation> seen = new LinkedHashSet<>();
    private final KeyCounter intake = new KeyCounter(), returns = new KeyCounter();
    private boolean transferring, missingEntropy;
    private ProcessingTask task;

    public ProcessingTask task() { return intake.isEmpty() && !returning() ? null : task; }
    private boolean held() { return task() != null && task.phase() != ProcessingTask.Phase.RUNNING; }

    public boolean controlTask(UUID id, ProcessingTask.Action action) {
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
    // Keep the fee source and the delivery destination even after the last input has been consumed.
    private record Route(Direction side, boolean assembly, boolean toPort) {
        // No socket is needed when the controller itself pays. Products still go to the output port.
        static final Route CONTROLLER = new Route(null, false, true);
        boolean viaProvider() { return side != null && !assembly; }
    }
    private record Link(Route route, IManagedGridNode node, MachineSource source, PatternProviderBlockEntity provider) {}
    private Route route;
    private long refund;
    private int nextSocket;
    private final int[] nextSlot = new int[4];
    private Item last;
    // A CPU has already planned these exact quantities. A datapack reload must not change them.
    private MolecularRecipe order;
    private Collection<?> recipeSource;

    public void refreshRecipes() {
        var current = host.getLevel().getRecipeManager().getRecipes();
        if (current != recipeSource) {
            recipeSource = current;
            host.notifyPatterns();
        }
    }

    public MolecularUnweaver(UnificationControllerEntity host) { this.host = host; }

    public boolean busy() { return transferring || !intake.isEmpty() || returning(); }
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
        return last == null ? null : BuiltInRegistries.ITEM.getKey(last);
    }

    public List<MolecularRecipe> recipes() {
        return MolecularRecipe.forItem(host.getLevel(), last);
    }

    private MolecularRecipe selected(Item item, List<MolecularRecipe> options) {
        var id = choices.get(BuiltInRegistries.ITEM.getKey(item));
        if (id == null) return options.size() == 1 ? options.getFirst() : null;
        // A removed, explicitly selected recipe must never silently fall back to a different one.
        for (var recipe : options) if (recipe.id().equals(id)) return recipe;
        return null;
    }

    public MolecularRecipe selected() {
        return last == null ? null : selected(last, recipes());
    }

    /** Include queued port items and manual filters without transferring anything or reading ME stock. */
    public Set<ResourceLocation> pathItems() {
        var result = new LinkedHashSet<ResourceLocation>();
        if (last != null) result.add(target());
        for (var side : Direction.Plane.HORIZONTAL) {
            var socket = host.socket(side);
            if (socket instanceof TimePortEntity port && port.isInput()) {
                var inventory = port.machineItems();
                for (int i = 0; i < inventory.getSlots(); i++) {
                    var stack = inventory.getStackInSlot(i);
                    if (!stack.isEmpty()) result.add(BuiltInRegistries.ITEM.getKey(stack.getItem()));
                }
            } else if (socket instanceof MEAssemblyEntity me) {
                for (int i = 0; i < MEAssemblyEntity.PAGES * MEAssemblyEntity.PAGE_SIZE; i++) {
                    var key = me.configuredItem(i);
                    if (key != null) result.add(BuiltInRegistries.ITEM.getKey(key.getItem()));
                }
            }
        }
        result.addAll(seen);
        return result;
    }

    public List<MolecularRecipe> recipes(ResourceLocation id) {
        return MolecularRecipe.forItem(host.getLevel(), BuiltInRegistries.ITEM.getOptional(id).orElse(null));
    }

    public MolecularRecipe selected(ResourceLocation id, List<MolecularRecipe> options) {
        return selected(BuiltInRegistries.ITEM.get(id), options);
    }

    public boolean locked(ResourceLocation item) {
        return order != null && Objects.equals(item, target());
    }

    public boolean choose(ResourceLocation item, ResourceLocation id) {
        if (transferring || item == null || id == null || locked(item) || !pathItems().contains(item)) return false;
        if (recipes(item).stream().noneMatch(r -> r.id().equals(id))) return false;
        seen.add(item);
        choices.put(item, id);
        if (item.equals(target())) missingEntropy = false;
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

    public boolean online() {
        if (!host.formed()) return host.node().isActive();
        return (busy() ? link(route) : defaultLink(false)) != null;
    }

    private Route providerRoute(PatternProviderBlockEntity provider) {
        if (provider.isRemoved() || UnificationStructure.owner(provider) != host) return null;
        for (var side : Direction.Plane.HORIZONTAL)
            if (host.provider(side) == provider) return new Route(side, false, false);
        return null;
    }

    private int room(Route source, AEItemKey key) {
        if (source == null || held() || returning() || order != null || transferring
                || !intake.isEmpty() && (!source.equals(route) || last != key.getItem())
                || intake.size() >= 64 && intake.get(key) == 0
                || MolecularRecipe.forItem(host.getLevel(), key.getItem()).isEmpty()) return 0;
        return Math.max(0, CAPACITY - (int)count());
    }

    private void deposit(Route source, AEItemKey key, long quantity) {
        if (task() == null) task = ProcessingTask.start();
        route = source;
        last = key.getItem();
        seen.add(target());
        intake.add(key, quantity);
        host.setChanged();
    }

    // Retained automation capabilities must stop working as soon as a socket or the frame changes.
    public IItemHandler inlet(PatternProviderBlockEntity provider) {
        return new IItemHandler() {
            private int accept(int slot, ItemStack stack, boolean simulate) {
                if (slot != 0 || host.getLevel() == null || host.getLevel().isClientSide) return 0;
                if (stack.isEmpty() || !host.formed() || transferring || returning() || order != null) return 0;
                Route source;
                if (provider != null) source = providerRoute(provider);
                else {
                    var current = busy() ? link(route) : defaultLink(false);
                    if (current == null || busy() && current.route.toPort && current.route.viaProvider()) return 0;
                    source = current.route;
                }
                var key = AEItemKey.of(stack);
                int accepted = Math.min(stack.getCount(), room(source, key));
                if (!simulate && accepted > 0) deposit(source, key, accepted);
                return accepted;
            }
            public int getSlots() { return 1; }
            public int getSlotLimit(int slot) { return CAPACITY; }
            public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
            public boolean isItemValid(int slot, ItemStack stack) { return accept(slot, stack, true) > 0; }
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                int n = accept(slot, stack, simulate);
                return n == 0 ? stack : stack.copyWithCount(stack.getCount() - n);
            }
            public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        };
    }

    public boolean withdraw(ServerPlayer player, ResourceLocation expected) {
        if (transferring || held() || intake.isEmpty() || !Objects.equals(expected, target())) return false;
        if (ordered() && !invalidOrder()) return false;
        var entry = intake.iterator().next();
        var key = (AEItemKey)entry.getKey();
        int n = (int)Math.min(key.getMaxStackSize(), entry.getLongValue());
        intake.remove(key, n);
        intake.removeZeros();
        if (intake.isEmpty()) order = null;
        missingEntropy = false;
        host.setChanged();
        player.getInventory().placeItemBackInInventory(key.toStack(n));
        return true;
    }

    // Only advertise processing patterns for a valid inverse recipe.
    private static boolean matches(IPatternDetails pattern, AEItemKey key, MolecularRecipe r) {
        var input = new TierRecipeCatalog.Input(List.of(key), r.required());
        return TierNetworkWork.matches(pattern, new TierRecipeCatalog.Entry(r.id(), 5, List.of(input),
                r.materials(), 1, 0, 0));
    }

    public boolean supports(IPatternDetails pattern) {
        if (!pattern.supportsPushInputsToExternalInventory() || pattern.getInputs().length != 1) return false;
        var choices = pattern.getInputs()[0].getPossibleInputs();
        if (choices.length != 1 || !(choices[0].what() instanceof AEItemKey key)) return false;
        var options = MolecularRecipe.forItem(host.getLevel(), key.getItem());
        var chosen = selected(key.getItem(), options);
        return chosen != null ? matches(pattern, key, chosen) : options.stream().anyMatch(r -> matches(pattern, key, r));
    }

    public boolean acceptOrder(PatternProviderBlockEntity provider, IPatternDetails pattern, KeyCounter[] inputs) {
        var source = providerRoute(provider);
        if (source == null || !provider.getMainNode().isActive()) return false;
        if (busy() || inputs.length != 1 || inputs[0].size() != 1 || !supports(pattern)) return false;
        var actual = inputs[0].iterator().next();
        if (!(actual.getKey() instanceof AEItemKey key) || actual.getLongValue() <= 0 || actual.getLongValue() > CAPACITY)
            return false;
        var declared = pattern.getInputs()[0];
        var primary = declared.getPossibleInputs()[0];
        if (!(primary.what() instanceof AEItemKey expected) || expected.getItem() != key.getItem()) return false;
        long unit;
        try { unit = Math.multiplyExact(primary.amount(), declared.getMultiplier()); }
        catch (ArithmeticException invalid) { return false; }
        if (unit <= 0 || actual.getLongValue() % unit != 0) return false;
        // A CPU retains ownership until a player settles any ambiguity.
        var options = MolecularRecipe.forItem(host.getLevel(), key.getItem());
        var chosen = selected(key.getItem(), options);
        if (chosen == null) {
            if (seen.add(BuiltInRegistries.ITEM.getKey(key.getItem()))) host.setChanged();
            if (last != key.getItem() && (last == null || recipes().isEmpty() || selected() != null)) {
                last = key.getItem();
                host.setChanged();
            }
            return false;
        }
        if (!matches(pattern, expected, chosen)) return false;
        order = chosen;
        deposit(source, key, actual.getLongValue());
        inputs[0].clear();
        return true;
    }

    // Pull only enough for one batch. An ambiguous recipe needs a single sample for the selection UI.
    private int wanted(Route source, AEItemKey key) {
        int free = room(source, key);
        if (free == 0) return 0;
        var recipe = selected(key.getItem(), MolecularRecipe.forItem(host.getLevel(), key.getItem()));
        return Math.clamp((recipe == null ? 1 : recipe.required()) - count(), 0, free);
    }

    private void collect() {
        if (order != null || !intake.isEmpty() && !route.toPort) return;
        if (!intake.isEmpty()) {
            var recipe = selected();
            if (recipe == null || count() >= recipe.required()) return;
        }
        for (int i = 0; i < 4; i++) {
            int socketIndex = nextSocket++ & 3;
            var side = Direction.from2DDataValue(socketIndex);
            var socket = host.socket(side);
            if (socket instanceof TimePortEntity port && port.isInput()) {
                var items = port.machineItems();
                Link pay = null;
                for (int scanned = 0; scanned < items.getSlots(); scanned++) {
                    int slot = Math.floorMod(nextSlot[socketIndex]++, items.getSlots());
                    var stack = items.getStackInSlot(slot);
                    if (stack.isEmpty()) continue;
                    if (pay == null) pay = intake.isEmpty() ? defaultLink(true) : link(route);
                    if (pay == null) break;
                    var key = AEItemKey.of(stack);
                    int amount = wanted(pay.route, key);
                    if (amount <= 0) continue;
                    var extracted = items.extractItem(slot, amount, false);
                    if (extracted.isEmpty()) continue;
                    deposit(pay.route, key, extracted.getCount());
                    return;
                }
            } else if (socket instanceof MEAssemblyEntity me && me.mode() == MEAssemblyEntity.Mode.MANUAL) {
                var pay = link(new Route(side, true, true));
                if (pay == null || pay.node.getGrid() == null) continue;
                var network = pay.node.getGrid().getStorageService().getInventory();
                // Bound failed network lookups on a large, empty ME grid. Resume at the next filter.
                int slots = MEAssemblyEntity.PAGES * MEAssemblyEntity.PAGE_SIZE;
                int attempts = 0;
                for (int scanned = 0; scanned < slots && attempts < 4; scanned++) {
                    var key = me.collectibleItem(Math.floorMod(nextSlot[socketIndex]++, slots));
                    if (key == null) continue;
                    int amount = wanted(pay.route, key);
                    if (amount <= 0) continue;
                    attempts++;
                    transferring = true;
                    try {
                        long got = network.extract(key, amount, Actionable.MODULATE, pay.source);
                        if (got <= 0) continue;
                        deposit(pay.route, key, got);
                        return;
                    } finally { transferring = false; }
                }
            }
        }
    }

    public void tick() {
        if (transferring || !host.formed()) return;
        if (held()) {
            if (task.refunding()) refundTask(link(route));
            return;
        }
        if (!returning()) collect();
        if (!busy()) return;
        var pay = link(route);
        transferring = true;
        try {
            if (returning()) {
                flush(pay);
                return;
            }
            if (pay == null || pay.node.getGrid() == null) return;
            var grid = pay.node.getGrid();
            var source = pay.source;
            var recipe = selected();
            if (recipe == null || count() < recipe.required() || order != null && !order.equals(recipe)) return;
            var network = grid.getStorageService().getInventory();
            // Entropy is a passive network cost. Only consume the input after full payment.
            var entropy = AEItemKey.of(ModItem.ENTROPY.get());
            missingEntropy = network.extract(entropy, COST, Actionable.SIMULATE, source) != COST;
            if (missingEntropy) return;
            long paid = network.extract(entropy, COST, Actionable.MODULATE, source);
            if (paid != COST) {
                if (paid > 0) refund = paid;
                missingEntropy = true;
            } else {
                int remaining = recipe.required();
                for (var entry : intake) {
                    long used = Math.min(remaining, entry.getLongValue());
                    entry.setValue(entry.getLongValue() - used);
                    remaining -= (int)used;
                    if (remaining == 0) break;
                }
                intake.removeZeros();
                if (intake.isEmpty()) order = null;
                for (var part : recipe.materials()) returns.add(part.what(), part.amount());
            }
            host.setChanged();
            flush(pay);
        } finally {
            transferring = false;
        }
    }

    private void refundTask(Link pay) {
        if (pay == null || pay.node.getGrid() == null) return;
        transferring = true;
        try {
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
        } finally {
            transferring = false;
        }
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
                var key = (AEItemKey)e.getKey();
                int offered = (int)Math.min(e.getLongValue(), key.getMaxStackSize());
                if (offered == 0) continue;
                int moved = offered - ItemHandlerHelper.insertItemStacked(port.machineItems(), key.toStack(offered), false).getCount();
                if (moved > 0) { e.setValue(e.getLongValue() - moved); host.setChanged(); }
            }
            returns.removeZeros();
            if (returns.isEmpty()) break;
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

    public void drop() {
        if (refund > 0) returns.add(AEItemKey.of(ModItem.ENTROPY.get()), refund);
        dropStock(host, intake);
        dropStock(host, returns);
        order = null;
        missingEntropy = false;
        route = null;
        refund = 0;
    }

    static void dropStock(BlockEntity host, KeyCounter stock) {
        var level = host.getLevel();
        if (level == null || level.isClientSide) return;
        var pos = host.getBlockPos().getCenter();
        for (var e : stock) {
            var key = (AEItemKey)e.getKey();
            long left = e.getLongValue();
            while (left > 0) {
                long n = left > LargeDrop.VANILLA_LIMIT ? left : Math.min(left, key.getMaxStackSize());
                var drop = new ItemEntity(level, pos.x, pos.y, pos.z, key.toStack((int)Math.min(n, key.getMaxStackSize())));
                if (n > LargeDrop.VANILLA_LIMIT) ((LargeDrop)drop).ae2ts$count(n);
                drop.setDefaultPickUpDelay();
                level.addFreshEntity(drop);
                left -= n;
            }
        }
        stock.clear();
    }

    static ListTag write(KeyCounter stock, HolderLookup.Provider registries) {
        var list = new ListTag();
        for (var e : stock) list.add(GenericStack.writeTag(registries, new GenericStack(e.getKey(), e.getLongValue())));
        return list;
    }

    static void read(KeyCounter stock, ListTag list, HolderLookup.Provider registries) {
        stock.clear();
        for (var raw : list) {
            var entry = GenericStack.readTag(registries, (CompoundTag)raw);
            if (entry != null && entry.amount() > 0 && entry.what() instanceof AEItemKey)
                stock.add(entry.what(), entry.amount());
        }
    }

    public void save(CompoundTag root, HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        if (route != null && busy()) {
            if (route.side == null) tag.putBoolean("Controller", true);
            else tag.putInt("Side", route.side.get3DDataValue());
            tag.putBoolean("Assembly", route.assembly);
            tag.putBoolean("ToPort", route.toPort);
        }
        if (task() != null) task.save(tag);
        tag.putLong("Refund", refund);
        tag.put("Input", write(intake, registries));
        tag.put("Returns", write(returns, registries));
        if (order != null) {
            tag.putString("Order", order.id().toString());
            tag.putInt("OrderSize", order.required());
            var outputs = new ListTag();
            for (var part : order.materials()) outputs.add(GenericStack.writeTag(registries, part));
            tag.put("OrderOutputs", outputs);
        }
        if (last != null) tag.putString("Last", target().toString());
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
        var side = Direction.from3DDataValue(tag.getInt("Side"));
        route = tag.getBoolean("Controller") ? Route.CONTROLLER
                : side.getAxis().isHorizontal() ? new Route(side, tag.getBoolean("Assembly"), tag.getBoolean("ToPort")) : null;
        refund = Math.max(0, tag.getLong("Refund"));
        read(intake, tag.getList("Input", Tag.TAG_COMPOUND), registries);
        read(returns, tag.getList("Returns", Tag.TAG_COMPOUND), registries);
        task = !intake.isEmpty() || returning() ? ProcessingTask.load(tag) : null;
        recipeSource = null;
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
        last = intake.isEmpty() ? id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null)
                : ((AEItemKey)intake.iterator().next().getKey()).getItem();
        seen.clear();
        for (var raw : tag.getList("PathItems", Tag.TAG_STRING)) {
            var item = ResourceLocation.tryParse(raw.getAsString());
            if (item != null) seen.add(item);
        }
        if (last != null) seen.add(target());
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
