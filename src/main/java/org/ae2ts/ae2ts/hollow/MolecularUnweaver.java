package org.ae2ts.ae2ts.hollow;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.items.IItemHandler;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.ae2ts.ae2ts.machine.TierNetworkWork;
import org.ae2ts.ae2ts.machine.TierRecipeCatalog;

/** One intake per cube. Unpaid input and paid output always have separate, persistent owners. */
public final class MolecularUnweaver {
    public static final int COST = 256, CAPACITY = 65536;
    private final HollowBlockEntity host;
    private final Map<ResourceLocation, ResourceLocation> choices = new HashMap<>();
    private final KeyCounter intake = new KeyCounter(), returns = new KeyCounter();
    private boolean enabled, transferring, missingEntropy;
    private int side;
    private Item last;
    // A CPU has already planned these exact quantities. A datapack reload must not change them.
    private MolecularRecipe order;
    private Collection<?> recipeSource;

    void refreshRecipes() {
        if (!enabled) return;
        var current = host.getLevel().getRecipeManager().getRecipes();
        if (current != recipeSource) {
            recipeSource = current;
            host.notifyPatterns();
        }
    }

    MolecularUnweaver(HollowBlockEntity host) { this.host = host; }

    public boolean enabled() { return enabled; }
    public boolean busy() { return transferring || !intake.isEmpty() || !returns.isEmpty(); }
    public boolean returning() { return !returns.isEmpty(); }
    public boolean missingEntropy() { return missingEntropy; }
    public boolean ordered() { return order != null; }
    public boolean invalidOrder() { return order != null && !order.equals(selected()); }
    int side() { return busy() ? side : 0; }
    void addPending(KeyCounter result) { result.addAll(returns); }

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

    public boolean setEnabled(boolean value) {
        if (host.getLevel() == null || host.getLevel().isClientSide || host.isRemoved() || host.hasContents()) return false;
        if (enabled != value) {
            enabled = value;
            recipeSource = null;
            missingEntropy = false;
            host.invalidateCapabilities();
            host.refreshProviders();
            host.setChanged();
        }
        return true;
    }

    public boolean choose(ResourceLocation target, ResourceLocation id) {
        if (!enabled || transferring || order != null || target == null || !target.equals(target())) return false;
        if (recipes().stream().noneMatch(r -> r.id().equals(id))) return false;
        choices.put(target, id);
        missingEntropy = false;
        host.setChanged();
        host.notifyPatterns();
        return true;
    }

    private int resolveSide(int requested) {
        if (!enabled || transferring || order != null || host.isRemoved() || !host.formed()) return 0;
        int bound = side();
        if (bound != 0) return requested == 0 || requested == bound ? bound : 0;
        if (requested != 0) return host.provider(requested) == null ? 0 : requested;
        var provider = host.provider();
        return provider == null ? 0 : provider == host.provider(-1) ? -1 : 1;
    }

    private int offer(int requested, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || (!intake.isEmpty() && !stack.is(last)) || returning()) return 0;
        int inlet = resolveSide(requested);
        if (inlet == 0 || MolecularRecipe.forItem(host.getLevel(), stack.getItem()).isEmpty()) return 0;
        var key = AEItemKey.of(stack);
        if (intake.size() >= 64 && intake.get(key) == 0) return 0;
        int accepted = (int)Math.min(stack.getCount(), CAPACITY - count());
        if (!simulate && accepted > 0) {
            last = stack.getItem();
            side = inlet;
            intake.add(key, accepted);
            host.setChanged();
        }
        return Math.max(0, accepted);
    }

    // Revalidate even retained capabilities after a mode switch, provider replacement or broken shell.
    public IItemHandler inlet(PatternProviderBlockEntity provider) {
        return new IItemHandler() {
            private int accept(int slot, ItemStack stack, boolean simulate) {
                if (slot != 0 || host.getLevel() == null || host.getLevel().isClientSide) return 0;
                int requested = 0;
                if (provider != null) {
                    if (provider.isRemoved()) return 0;
                    if (host.provider(-1) == provider) requested = -1;
                    else if (host.provider(1) == provider) requested = 1;
                    else return 0;
                }
                return offer(requested, stack, simulate);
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
        if (!enabled || transferring || intake.isEmpty() || !Objects.equals(expected, target())) return false;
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

    // Ordinary processing patterns stay installed but are not advertised in this mode.
    private static boolean matches(IPatternDetails pattern, AEItemKey key, MolecularRecipe r) {
        var input = new TierRecipeCatalog.Input(List.of(key), r.required());
        return TierNetworkWork.matches(pattern, new TierRecipeCatalog.Entry(r.id(), 5, List.of(input),
                r.materials(), 1, 0, 0));
    }

    public boolean supports(IPatternDetails pattern) {
        if (!enabled || !pattern.supportsPushInputsToExternalInventory() || pattern.getInputs().length != 1) return false;
        var choices = pattern.getInputs()[0].getPossibleInputs();
        if (choices.length != 1 || !(choices[0].what() instanceof AEItemKey key)) return false;
        var options = MolecularRecipe.forItem(host.getLevel(), key.getItem());
        var chosen = selected(key.getItem(), options);
        return chosen != null ? matches(pattern, key, chosen) : options.stream().anyMatch(r -> matches(pattern, key, r));
    }

    boolean acceptOrder(int inlet, IPatternDetails pattern, KeyCounter[] inputs) {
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
            if (last != key.getItem() && (last == null || recipes().isEmpty() || selected() != null)) {
                last = key.getItem();
                host.setChanged();
            }
            return false;
        }
        if (!matches(pattern, expected, chosen)) return false;
        last = key.getItem();
        order = chosen;
        side = inlet;
        intake.add(key, actual.getLongValue());
        inputs[0].clear();
        host.setChanged();
        return true;
    }

    void tick(PatternProviderBlockEntity provider) {
        if (!enabled || !busy() || transferring || provider != host.provider(side) || !provider.getMainNode().isActive()) return;
        var grid = provider.getMainNode().getGrid();
        if (grid == null) return;
        var source = new MachineSource(provider);
        transferring = true;
        try {
            if (returning()) {
                flush(provider, source);
                return;
            }
            var recipe = selected();
            if (recipe == null || count() < recipe.required() || order != null && !order.equals(recipe)) return;
            var network = grid.getStorageService().getInventory();
            // Entropy is a passive network cost. Only consume the input after full payment.
            var entropy = AEItemKey.of(ModItem.ENTROPY.get());
            missingEntropy = network.extract(entropy, COST, Actionable.SIMULATE, source) != COST;
            if (missingEntropy) return;
            long paid = network.extract(entropy, COST, Actionable.MODULATE, source);
            if (paid != COST) {
                if (paid > 0) returns.add(entropy, paid);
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
            flush(provider, source);
        } finally {
            transferring = false;
        }
    }

    private void flush(PatternProviderBlockEntity provider, MachineSource source) {
        var inv = provider.getLogic().getReturnInv();
        for (var e : returns) {
            long moved = inv.insert(e.getKey(), e.getLongValue(), Actionable.MODULATE, source);
            if (moved > 0) {
                e.setValue(e.getLongValue() - moved);
                host.setChanged();
            }
        }
        returns.removeZeros();
    }

    void drop() {
        var level = host.getLevel();
        if (level == null || level.isClientSide) return;
        var pos = host.getBlockPos().getCenter();
        for (var stock : List.of(intake, returns)) {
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
        order = null;
        missingEntropy = false;
        side = 0;
    }

    private static ListTag write(KeyCounter stock, HolderLookup.Provider registries) {
        var list = new ListTag();
        for (var e : stock) list.add(GenericStack.writeTag(registries, new GenericStack(e.getKey(), e.getLongValue())));
        return list;
    }

    private static void read(KeyCounter stock, ListTag list, HolderLookup.Provider registries) {
        stock.clear();
        for (var raw : list) {
            var entry = GenericStack.readTag(registries, (CompoundTag)raw);
            if (entry != null && entry.amount() > 0 && entry.what() instanceof AEItemKey)
                stock.add(entry.what(), entry.amount());
        }
    }

    void save(CompoundTag root, HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putBoolean("Enabled", enabled);
        tag.putInt("Side", side);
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
        root.put("MolecularUnweaving", tag);
    }

    void load(CompoundTag root, HolderLookup.Provider registries) {
        var tag = root.getCompound("MolecularUnweaving");
        side = tag.getInt("Side");
        read(intake, tag.getList("Input", Tag.TAG_COMPOUND), registries);
        read(returns, tag.getList("Returns", Tag.TAG_COMPOUND), registries);
        enabled = tag.getBoolean("Enabled") || busy();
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
        choices.clear();
        var memory = tag.getCompound("Choices");
        for (var key : memory.getAllKeys()) {
            var item = ResourceLocation.tryParse(key);
            var recipe = ResourceLocation.tryParse(memory.getString(key));
            if (item != null && recipe != null) choices.put(item, recipe);
        }
    }
}
