package org.ae2ts.ae2ts.port;

import java.util.List;
import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.*;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.TimePortBlock;

public final class TimePortEntity extends BlockEntity {
    public static final int SLOTS = 36, TANKS = 6, CAPACITY = 2048 * FluidType.BUCKET_VOLUME;
    private final boolean input;
    private boolean automatic;
    private int itemCursor, tankCursor;
    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    final PortChemicals chemicals = PortRegistration.MEK ? new PortChemicals(this) : null;
    private final FluidTank[] tanks = new FluidTank[TANKS];
    private final Access incoming = new Access(true), outgoing = new Access(false);

    public TimePortEntity(BlockPos pos, BlockState state) {
        super(PortRegistration.PORT.get(), pos, state);
        input = state.is(Ae2ts.TIME_INPUT_PORT.get());
        for (int i = 0; i < TANKS; i++) {
            int slot = i;
            tanks[i] = new FluidTank(CAPACITY, stack -> chemicals == null || chemicals.empty(slot)) {
                @Override protected void onContentsChanged() { setChanged(); }
            };
        }
    }

    public boolean automatic() { return automatic; }
    void toggle() { automatic = !automatic; setChanged(); }
    /** The controller uses the machine side internally, independent of the external arrow face. */
    public IItemHandler machineItems() { return input ? outgoing : incoming; }
    public static boolean isTankKey(AEKey key) {
        return key instanceof AEFluidKey || PortRegistration.MEK && PortChemicals.isChemical(key);
    }
    public GenericStack content(int slot) {
        var fluid = tanks[slot].getFluid();
        if (!fluid.isEmpty()) return new GenericStack(AEFluidKey.of(fluid), fluid.getAmount());
        return chemicals == null ? null : chemicals.content(slot);
    }
    public long machineDrain(AEKey key, int amount, boolean simulate) {
        if (!input || amount <= 0) return 0;
        if (key instanceof AEItemKey item) {
            int remaining = amount;
            for (int i = 0; i < SLOTS && remaining > 0; i++)
                if (item.matches(inventory.getStackInSlot(i)))
                    remaining -= inventory.extractItem(i, remaining, simulate).getCount();
            return amount - remaining;
        }
        if (key instanceof AEFluidKey fluid) return outgoing.drain(fluid.toStack(amount),
                simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE).getAmount();
        return chemicals == null ? 0 : chemicals.drain(key, amount, simulate);
    }
    /** Upper bound for one product. Different products can compete for the same empty slots. */
    public long outputRoom(AEKey key) {
        if (input) return 0;
        long free = 0;
        if (key instanceof AEItemKey item) {
            var stack = item.toStack(item.getMaxStackSize());
            for (int i = 0; i < SLOTS; i++)
                free += stack.getCount() - inventory.insertItem(i, stack, true).getCount();
        } else if (isTankKey(key)) {
            for (int i = 0; i < TANKS; i++) {
                var stored = content(i);
                if (stored == null) free += CAPACITY;
                else if (stored.what().equals(key)) free += CAPACITY - stored.amount();
            }
        }
        return free;
    }

    public long machineFill(AEKey key, long amount) {
        return input ? 0 : fillTank(key, amount);
    }
    /** Explicit player recovery of unprocessed controller input. */
    public long restoreInput(AEKey key, long amount) {
        return input ? fillTank(key, amount) : 0;
    }
    private long fillTank(AEKey key, long amount) {
        if (amount <= 0) return 0;
        if (key instanceof AEFluidKey fluid) return incoming.fill(fluid.toStack((int)Math.min(Integer.MAX_VALUE, amount)),
                IFluidHandler.FluidAction.EXECUTE);
        return chemicals == null ? 0 : chemicals.fill(key, amount);
    }
    public boolean isInput() { return input; }
    ItemStackHandler inventory() { return inventory; }
    FluidTank tank(int i) { return tanks[i]; }

    // The back is the machine side. The arrow and lateral faces are for external pipes.
    boolean accepts(Direction side) {
        boolean back = side == getBlockState().getValue(TimePortBlock.FACING).getOpposite();
        return input != back;
    }
    private Access access(Direction side) {
        return accepts(side) ? incoming : outgoing;
    }
    public IItemHandler items(Direction side) { return access(side); }
    public IFluidHandler fluids(Direction side) { return access(side); }

    private final class Access implements IItemHandler, IFluidHandler {
        private final boolean insert;
        Access(boolean insert) { this.insert = insert; }
        @Override public int getSlots() { return SLOTS; }
        @Override public int getSlotLimit(int i) { return inventory.getSlotLimit(i); }
        @Override public ItemStack getStackInSlot(int i) { return inventory.getStackInSlot(i); }
        @Override public boolean isItemValid(int i, ItemStack stack) { return insert && inventory.isItemValid(i, stack); }
        @Override public ItemStack insertItem(int i, ItemStack stack, boolean simulate) {
            return insert ? inventory.insertItem(i, stack, simulate) : stack;
        }
        @Override public ItemStack extractItem(int i, int amount, boolean simulate) {
            return insert ? ItemStack.EMPTY : inventory.extractItem(i, amount, simulate);
        }
        @Override public int getTanks() { return TANKS; }
        @Override public int getTankCapacity(int i) { return CAPACITY; }
        @Override public FluidStack getFluidInTank(int i) { return tanks[i].getFluid(); }
        @Override public boolean isFluidValid(int i, FluidStack stack) { return insert && tanks[i].isFluidValid(stack); }
        @Override public int fill(FluidStack stack, FluidAction action) {
            if (!insert || stack.isEmpty()) return 0;
            int remaining = stack.getAmount();
            // Fill compatible tanks first, even if a lower numbered tank is empty.
            for (int pass = 0; pass < 2; pass++) {
                for (var tank : tanks) {
                    if (tank.isEmpty() != (pass == 1)) continue;
                    remaining -= tank.fill(stack.copyWithAmount(remaining), action);
                    if (remaining == 0) return stack.getAmount();
                }
            }
            return stack.getAmount() - remaining;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            if (insert || stack.isEmpty()) return FluidStack.EMPTY;
            int remaining = stack.getAmount();
            for (var tank : tanks) {
                if (!FluidStack.isSameFluidSameComponents(tank.getFluid(), stack)) continue;
                remaining -= tank.drain(remaining, action).getAmount();
                if (remaining == 0) break;
            }
            return stack.copyWithAmount(stack.getAmount() - remaining);
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            if (!insert && amount > 0) {
                for (var tank : tanks) if (!tank.isEmpty()) return drain(tank.getFluid().copyWithAmount(amount), action);
            }
            return FluidStack.EMPTY;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TimePortEntity be) {
        if (!be.automatic || Math.floorMod(level.getGameTime() + pos.asLong(), 5) != 0) return;
        Direction front = state.getValue(TimePortBlock.FACING);
        var target = pos.relative(front);
        if (!level.hasChunkAt(target)) return;
        var items = level.getCapability(Capabilities.ItemHandler.BLOCK, target, front.getOpposite());
        if (items != null) be.moveItems(items);
        var fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, target, front.getOpposite());
        if (fluids != null) be.moveFluid(fluids);
        if (be.chemicals != null) be.chemicals.move(front);
    }

    private void moveItems(IItemHandler neighbor) {
        var source = input ? neighbor : inventory;
        var destination = input ? inventory : neighbor;
        int size = source.getSlots();
        for (int n = 0; n < Math.min(size, SLOTS); n++) {
            itemCursor = itemCursor >= size ? 0 : itemCursor;
            int slot = itemCursor++;
            var offer = source.extractItem(slot, 64, true);
            if (offer.isEmpty()) continue;
            int amount = offer.getCount() - ItemHandlerHelper.insertItemStacked(destination, offer, true).getCount();
            if (amount <= 0) continue;
            var extracted = source.extractItem(slot, amount, false);
            if (extracted.isEmpty()) continue;
            var rest = ItemHandlerHelper.insertItemStacked(destination, extracted, false);
            if (!rest.isEmpty()) {
                // A neighbor may change between simulation and execution.
                rest = source.insertItem(slot, rest, false);
                if (!rest.isEmpty()) Containers.dropItemStack(level, worldPosition.getX()+.5,
                        worldPosition.getY()+.5, worldPosition.getZ()+.5, rest);
            }
            break;
        }
    }

    private void moveFluid(IFluidHandler neighbor) {
        IFluidHandler source = input ? neighbor : outgoing;
        IFluidHandler destination = input ? incoming : neighbor;
        int size = source.getTanks();
        for (int n = 0; n < Math.min(size, TANKS); n++) {
            tankCursor = tankCursor >= size ? 0 : tankCursor;
            var fluid = source.getFluidInTank(tankCursor++);
            if (fluid.isEmpty()) continue;
            var offer = fluid.copyWithAmount(Math.min(fluid.getAmount(), FluidType.BUCKET_VOLUME));
            if (input) {
                if (!FluidUtil.tryFluidTransfer(destination, source, offer, true).isEmpty()) break;
            } else {
                int accepted = destination.fill(offer, IFluidHandler.FluidAction.SIMULATE);
                if (accepted <= 0) continue;
                var drained = outgoing.drain(offer.copyWithAmount(accepted), IFluidHandler.FluidAction.EXECUTE);
                int moved = destination.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                if (moved < drained.getAmount()) incoming.fill(drained.copyWithAmount(drained.getAmount() - moved),
                        IFluidHandler.FluidAction.EXECUTE);
                break;
            }
        }
    }

    public void dropContents() {
        for (int i = 0; i < SLOTS; i++) {
            var stack = inventory.extractItem(i, Integer.MAX_VALUE, false);
            if (!stack.isEmpty()) Containers.dropItemStack(level, worldPosition.getX()+.5,
                    worldPosition.getY()+.5, worldPosition.getZ()+.5, stack);
        }
    }
    // Keep fluids on the dropped block. Physical item stacks are dropped separately, exactly once.
    public void preserveFluids(List<ItemStack> drops) {
        var data = new CompoundTag();
        writeTanks(data, level.registryAccess());
        if (data.isEmpty()) return;
        data.putString("id", PortRegistration.PORT.getId().toString());
        for (var stack : drops) if (stack.is(getBlockState().getBlock().asItem())) {
            stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(data));
            break;
        }
    }
    private void writeTanks(CompoundTag tag, HolderLookup.Provider registries) {
        if (chemicals != null) chemicals.save(tag, registries);
        for (int i = 0; i < TANKS; i++) if (!tanks[i].isEmpty())
            tag.put("Tank" + i, tanks[i].writeToNBT(registries, new CompoundTag()));
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putBoolean("Automatic", automatic);
        writeTanks(tag, registries);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var contents = tag.getCompound("Inventory");
        contents.putInt("Size", SLOTS);
        inventory.deserializeNBT(registries, contents);
        automatic = tag.getBoolean("Automatic");
        for (int i = 0; i < TANKS; i++) {
            tanks[i].readFromNBT(registries, tag.getCompound("Tank" + i));
            if (tanks[i].getFluidAmount() > CAPACITY) tanks[i].getFluid().setAmount(CAPACITY);
        }
        if (chemicals != null) chemicals.load(tag, registries);
    }
}
