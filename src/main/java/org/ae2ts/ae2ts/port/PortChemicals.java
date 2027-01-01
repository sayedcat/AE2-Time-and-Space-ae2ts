package org.ae2ts.ae2ts.port;

import appeng.api.stacks.*;
import java.util.Arrays;
import mekanism.api.Action;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import static org.ae2ts.ae2ts.port.TimePortEntity.*;

/** Loaded only with Mekanism. A tank index belongs to either the fluid handler or this handler. */
public final class PortChemicals {
    private final TimePortEntity port;
    private final ChemicalStack[] stacks = new ChemicalStack[TANKS];
    private final Access incoming = new Access(true), outgoing = new Access(false);
    private int cursor;

    PortChemicals(TimePortEntity port) {
        this.port = port;
        Arrays.fill(stacks, ChemicalStack.EMPTY);
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.CHEMICAL.block(), PortRegistration.PORT.get(),
                (port, side) -> port.accepts(side) ? port.chemicals.incoming : port.chemicals.outgoing);
    }

    private static final class AppMek {
        static AEKey key(ChemicalStack stack) {
            return me.ramidzkh.mekae2.ae2.MekanismKey.of(stack.copyWithAmount(1));
        }
        static ChemicalStack stack(AEKey key, long amount) {
            return key instanceof me.ramidzkh.mekae2.ae2.MekanismKey chemical
                    ? chemical.withAmount(amount) : ChemicalStack.EMPTY;
        }
    }
    public static GenericStack generic(Object value) {
        if (!(value instanceof ChemicalStack stack) || stack.isEmpty()) return null;
        var key = PortRegistration.APP_MEK ? AppMek.key(stack) : new PortChemicalKey(stack.getChemicalHolder());
        return new GenericStack(key, stack.getAmount());
    }
    private static ChemicalStack stack(AEKey key, long amount) {
        if (PortRegistration.APP_MEK) return AppMek.stack(key, amount);
        return key instanceof PortChemicalKey k ? new ChemicalStack(k.chemical, amount) : ChemicalStack.EMPTY;
    }
    public static boolean isChemical(AEKey key) { return !stack(key, 1).isEmpty(); }
    boolean empty(int slot) { return stacks[slot].isEmpty(); }
    GenericStack content(int slot) { return generic(stacks[slot]); }

    private final class Access implements IChemicalHandler {
        private final boolean insert;
        Access(boolean insert) { this.insert = insert; }
        @Override public int getChemicalTanks() { return TANKS; }
        @Override public ChemicalStack getChemicalInTank(int i) { return stacks[i].copy(); }
        @Override public long getChemicalTankCapacity(int i) { return CAPACITY; }
        @Override public void setChemicalInTank(int i, ChemicalStack stack) {
            throw new UnsupportedOperationException("Use insertChemical or extractChemical");
        }
        @Override public boolean isValid(int i, ChemicalStack stack) {
            return insert && port.tank(i).isEmpty() && (empty(i) || ChemicalStack.isSameChemical(stacks[i], stack));
        }
        @Override public ChemicalStack insertChemical(int i, ChemicalStack offered, Action action) {
            if (offered.isEmpty() || !isValid(i, offered)) return offered;
            long current = stacks[i].getAmount();
            long moved = Math.min(CAPACITY - current, offered.getAmount());
            if (action.execute() && moved > 0) {
                stacks[i] = offered.copyWithAmount(current + moved);
                port.setChanged();
            }
            return offered.copyWithAmount(offered.getAmount() - moved);
        }
        @Override public ChemicalStack extractChemical(int i, long amount, Action action) {
            if (insert || amount <= 0 || empty(i)) return ChemicalStack.EMPTY;
            var taken = stacks[i].copyWithAmount(Math.min(amount, stacks[i].getAmount()));
            if (action.execute()) {
                stacks[i].shrink(taken.getAmount());
                port.setChanged();
            }
            return taken;
        }
    }

    long fill(AEKey key, long amount) {
        var offered = stack(key, amount);
        if (offered.isEmpty()) return 0;
        return amount - incoming.insertChemical(offered, Action.EXECUTE).getAmount();
    }
    long drain(AEKey key, long amount, boolean simulate) {
        var wanted = stack(key, amount);
        if (wanted.isEmpty()) return 0;
        return outgoing.extractChemical(wanted, simulate ? Action.SIMULATE : Action.EXECUTE).getAmount();
    }

    void move(Direction front) {
        var neighbor = Capabilities.CHEMICAL.getCapabilityIfLoaded(port.getLevel(),
                port.getBlockPos().relative(front), front.getOpposite());
        if (neighbor == null) return;
        var source = port.isInput() ? neighbor : outgoing;
        var sink = port.isInput() ? incoming : neighbor;
        int size = source.getChemicalTanks();
        for (int n = 0; n < Math.min(size, TANKS); n++) {
            if (cursor >= size) cursor = 0;
            if (transfer(source, cursor++, sink, -1, 1000)) break;
        }
    }

    private boolean transfer(IChemicalHandler from, int src, IChemicalHandler to, int dst, long max) {
        var offer = from.extractChemical(src, max, Action.SIMULATE);
        if (offer.isEmpty()) return false;
        var rest = dst < 0 ? to.insertChemical(offer, Action.SIMULATE) : to.insertChemical(dst, offer, Action.SIMULATE);
        long amount = offer.getAmount() - rest.getAmount();
        if (amount <= 0) return false;
        var taken = from.extractChemical(src, amount, Action.EXECUTE);
        if (taken.isEmpty()) return false;
        rest = dst < 0 ? to.insertChemical(taken, Action.EXECUTE) : to.insertChemical(dst, taken, Action.EXECUTE);
        if (!rest.isEmpty()) {
            if (from == outgoing) incoming.insertChemical(src, rest, Action.EXECUTE);
            else from.insertChemical(src, rest, Action.EXECUTE);
        }
        return rest.getAmount() < taken.getAmount();
    }

    static GenericStack contained(ItemStack container) {
        var handler = Capabilities.CHEMICAL.getCapability(container);
        if (handler != null) {
            for (int i = 0; i < handler.getChemicalTanks(); i++) {
                var stack = handler.getChemicalInTank(i);
                if (!stack.isEmpty()) return generic(stack);
            }
        }
        return null;
    }

    // Work on a single copy. The menu commits the replacement only on successful transfer.
    boolean interact(int slot, ItemStack container) {
        var handler = Capabilities.CHEMICAL.getCapability(container);
        if (handler == null) return false;
        if (port.isInput()) {
            boolean filled = false;
            for (int i = 0; i < handler.getChemicalTanks(); i++) {
                if (handler.getChemicalInTank(i).isEmpty()) continue;
                filled = true;
                if (transfer(handler, i, incoming, slot, CAPACITY)) return true;
            }
            if (filled) return false;
        }
        return transfer(outgoing, slot, handler, -1, CAPACITY);
    }

    void save(CompoundTag tag, HolderLookup.Provider registries) {
        for (int i = 0; i < TANKS; i++)
            if (!empty(i)) tag.put("Chemical" + i, stacks[i].save(registries));
    }
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        for (int i = 0; i < TANKS; i++) {
            stacks[i] = port.tank(i).isEmpty()
                    ? ChemicalStack.parseOptional(registries, tag.getCompound("Chemical" + i)) : ChemicalStack.EMPTY;
            if (stacks[i].getAmount() > CAPACITY) stacks[i].setAmount(CAPACITY);
        }
    }
}
