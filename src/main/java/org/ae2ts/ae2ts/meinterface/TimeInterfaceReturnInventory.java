package org.ae2ts.ae2ts.meinterface;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import appeng.helpers.externalstorage.GenericStackInv;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.substance.TimeKeyType;

/** Real, persisted resource buffer. Never expose it as an extractable network storage. */
public final class TimeInterfaceReturnInventory extends GenericStackInv {
    public static final int SLOTS = 9;
    public static final long PER_TICK_LIMIT = Integer.MAX_VALUE;
    private final long resourceLimit;
    private boolean returning;
    private boolean receiving;
    private int firstSlot;

    @Override public long insert(int slot, AEKey what, long amount, Actionable mode) {
        // Passive automation still accepts at most an int per call. GenericStackInv
        // adds before clamping, so also bound the offer by the remaining room.
        long room = Math.max(0, getMaxAmount(what) - getAmount(slot));
        return super.insert(slot, what, Math.min(amount, Math.min(Integer.MAX_VALUE, room)), mode);
    }

    public TimeInterfaceReturnInventory(Runnable listener) {
        this(listener,SLOTS);
    }
    public TimeInterfaceReturnInventory(Runnable listener,int slots) {
        this(listener, slots, PER_TICK_LIMIT);
    }
    TimeInterfaceReturnInventory(TimeTechInterfaceHost host, Runnable listener) {
        this(listener, SLOTS, host.inputLimit());
    }
    private TimeInterfaceReturnInventory(Runnable listener, int slots, long resourceLimit) {
        super(appeng.api.stacks.AEKeyTypes.getAll(), listener, Mode.STORAGE, slots);
        this.resourceLimit = resourceLimit;
    }

    @Override public long getMaxAmount(AEKey key) { return getCapacity(key.getType()); }
    @Override public long getCapacity(AEKeyType type) {
        return type == TimeKeyType.INSTANCE ? PER_TICK_LIMIT : resourceLimit;
    }
    @Override public boolean isSupportedType(AEKeyType type) {
        return type == TimeKeyType.INSTANCE || super.isSupportedType(type);
    }
    @Override public void setStack(int slot, GenericStack stack) {
        // Ordinary AE storage intentionally rejects time via GenericTimeStorageMixin.
        // This dedicated return buffer owns real time and must preserve it for saves/menu sync.
        if (stack != null && stack.what() == TimeKey.INSTANCE) {
            var next = new GenericStack(stack.what(), Math.min(stack.amount(), getMaxAmount(stack.what())));
            if (!java.util.Objects.equals(stacks[slot], next)) { stacks[slot] = next; onChange(); }
        } else super.setStack(slot, stack);
    }
    @Override public boolean canInsert() { return !returning && !receiving; }
    @Override public boolean canExtract() { return false; }
    public boolean isReturning() { return returning; }
    long extractForVector(AEKey key, long amount, Actionable mode) {
        if (returning || receiving || amount <= 0) return 0;
        long taken = 0;
        beginBatch();
        try {
            for (int slot = 0; slot < size() && taken < amount; slot++) {
                var stack = getStack(slot);
                if (stack == null || !stack.what().equals(key)) continue;
                long count = Math.min(amount - taken, stack.amount());
                if (mode == Actionable.MODULATE) setStack(slot, count == stack.amount() ? null : new GenericStack(key, stack.amount() - count));
                taken += count;
            }
            return taken;
        } finally { endBatch(); }
    }
    public boolean canReceiveBatch(java.util.List<? extends AEKey> keys, long amount) {
        if (amount <= 0 || !canInsert()) return false;
        return canReceiveBatch(keys.stream().map(key -> new GenericStack(key, amount)).toList());
    }

    public boolean canReceiveBatch(java.util.List<GenericStack> products) {
        if (products.isEmpty() || !canInsert()) return false;
        var preview = new TimeInterfaceReturnInventory(() -> {}, size(), resourceLimit);
        for (int i = 0; i < size(); i++) preview.setStack(i, getStack(i));
        for (var product : products)
            if (product.amount() <= 0 || preview.receive(product.what(), product.amount(), n -> n) != product.amount()) return false;
        return true;
    }

    public long receive(AEKey key, long offered, java.util.function.LongUnaryOperator extract) {
        // Production, time collection and refunds keep their original per-slot space checks.
        return receive(key, offered, extract, Integer.MAX_VALUE);
    }

    public long receiveInput(AEKey key, long offered, java.util.function.LongUnaryOperator extract) {
        return receive(key, offered, extract, getMaxAmount(key));
    }

    private long receive(AEKey key, long offered, java.util.function.LongUnaryOperator extract, long slotLimit) {
        if (offered <= 0 || !canInsert() || !isSupportedType(key)) return 0;
        long moved = 0;
        receiving = true;
        beginBatch();
        try {
            for (int pass = 0; pass < 2 && moved < offered; pass++) {
                for (int slot = 0; slot < size() && moved < offered; slot++) {
                    var existing = getStack(slot);
                    if (pass == 0 ? existing == null || !key.equals(existing.what()) : existing != null) continue;
                    long current = existing == null ? 0 : existing.amount();
                    long request = Math.min(offered - moved, slotLimit - current);
                    if (request <= 0) continue;
                    long taken = extract.applyAsLong(request);
                    if (taken < 0 || taken > request) throw new IllegalStateException("Invalid vector source extraction amount");
                    if (taken > 0) { setStack(slot, new GenericStack(key, current + taken)); moved += taken; }
                    if (taken < request) return moved;
                }
            }
            return moved;
        } finally { receiving = false; endBatch(); }
    }

    public void returnToNetwork(MEStorage network, IActionSource source) {
        returnToNetwork(network, source, resourceLimit, PER_TICK_LIMIT);
    }

    public void returnInputToNetwork(MEStorage network, IActionSource source, long amount) {
        returnToNetwork(network, source, Math.min(amount, resourceLimit), 0);
    }

    private void returnToNetwork(MEStorage network, IActionSource source, long budget, long timeBudget) {
        if (returning || receiving || budget <= 0 || isEmpty()) return;
        returning = true;
        beginBatch();
        try {
            for (int offset = 0; offset < size() && budget > 0; offset++) {
                int slot = (firstSlot + offset) % size();
                var stack = getStack(slot);
                if (stack == null) continue;
                long offered = Math.min(stack.amount(), budget);
                boolean time = stack.what() == TimeKey.INSTANCE;
                if (time) offered = Math.min(offered, timeBudget);
                if (offered <= 0) continue;
                long accepted = network.insert(stack.what(), offered, Actionable.MODULATE, source);
                accepted = Math.max(0, Math.min(offered, accepted));
                if (accepted == 0) continue;
                setStack(slot, accepted == stack.amount() ? null
                        : new GenericStack(stack.what(), stack.amount() - accepted));
                budget -= accepted;
                if (time) timeBudget -= accepted;
            }
            firstSlot = (firstSlot + 1) % size();
        } finally {
            returning = false;
            endBatch();
        }
    }
}
