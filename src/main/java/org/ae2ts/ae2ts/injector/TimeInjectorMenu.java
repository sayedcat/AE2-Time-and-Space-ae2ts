package org.ae2ts.ae2ts.injector;

import appeng.core.definitions.AEItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class TimeInjectorMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = TimeInjectorBlockEntity.INVENTORY_SLOTS;
    public static final int INPUT_X = 20, INPUT_Y = 29;
    private final TimeInjectorBlockEntity machine;
    private final ItemStackHandler storage;
    private final ContainerData data;
    private boolean configuring;
    public void setConfiguring(boolean value) { configuring = value; }
    public ItemStack neighborIcon(int side) {
        if (machine == null || machine.getLevel() == null) return ItemStack.EMPTY;
        var state = machine.getLevel().getBlockState(machine.getBlockPos().relative(machine.relativeDirection(side)));
        return new ItemStack(state.getBlock().asItem());
    }
    public TimeInjectorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, inventory.player.level().getBlockEntity(buffer.readBlockPos()) instanceof TimeInjectorBlockEntity be?be:null);
    }
    public TimeInjectorMenu(int id, Inventory inventory, TimeInjectorBlockEntity machine) {
        super(TimeInjectorRegistration.MENU.get(), id);
        this.machine = machine;
        this.data = machine == null || inventory.player.level().isClientSide ? new SimpleContainerData(11) : machine.data;
        storage = machine == null ? new ItemStackHandler(MACHINE_SLOTS) : machine.inventory();
        addSlot(new SlotItemHandler(storage, 0, INPUT_X, INPUT_Y) {
            @Override public boolean isActive() { return !configuring; }
            @Override public int getMaxStackSize() { return TimeInjectorBlockEntity.INPUT_CAPACITY; }
            @Override public int getMaxStackSize(ItemStack stack) { return TimeInjectorBlockEntity.INPUT_CAPACITY; }
        });
        addSlot(new SlotItemHandler(storage, 1, 122, 38) {
            @Override public boolean isActive() { return !configuring; }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public int getMaxStackSize() { return TimeInjectorBlockEntity.OUTPUT_CAPACITY; }
            @Override public int getMaxStackSize(ItemStack stack) { return getMaxStackSize(); }
        });
        for (int card = 0; card < 4; card++) addSlot(new SlotItemHandler(storage, 2 + card, 180, 5 + card * 18) {
            @Override public boolean isActive() { return !configuring; }
            @Override public int getMaxStackSize() { return 1; }
            @Override public int getMaxStackSize(ItemStack stack) { return 1; }
        });
        for (int input = 1; input < TimeInjectorBlockEntity.INPUT_SLOTS; input++)
            addSlot(new SlotItemHandler(storage, TimeInjectorBlockEntity.inputSlot(input),
                    INPUT_X + input % 2 * 18, INPUT_Y + input / 2 * 18) {
                @Override public boolean isActive() { return !configuring; }
                @Override public int getMaxStackSize() { return TimeInjectorBlockEntity.INPUT_CAPACITY; }
                @Override public int getMaxStackSize(ItemStack stack) { return getMaxStackSize(); }
            });
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 94 + row * 18) {
                @Override public boolean isActive() { return !configuring; }
            });
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 152) {
            @Override public boolean isActive() { return !configuring; }
        });
        addDataSlots(data);
    }
    public int progress() { return data.get(0); }
    public int duration() { return data.get(1); }
    public int batchSize() { return data.get(2); }
    public int status() { return data.get(3); }
    public boolean autoOutput() { return data.get(4) != 0; }
    public int outputMask() { return data.get(5); }
    public int energyStored() { return (data.get(7) & 0xFFFF) | ((data.get(8) & 0xFFFF) << 16); }
    public int energyCapacity() { return (data.get(9) & 0xFFFF) | ((data.get(10) & 0xFFFF) << 16); }
    public int clockStage() { return data.get(6) > 0 ? 6 : duration() <= 0 ? 0 : Math.min(6, 6 * progress() / duration()); }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (machine == null || !stillValid(player)) return false;
        if (id == 0) machine.toggleAutoOutput();
        else if (!machine.autoOutput()) return false;
        else if (id >= 10 && id < 16) machine.toggleOutputSide(id - 10);
        else if (id == 16) { for (int side = 0; side < 6; side++) if ((machine.outputMask() & (1 << side)) != 0) machine.toggleOutputSide(side); }
        else return false;
        broadcastChanges();
        return true;
    }
    @Override public boolean stillValid(Player player) {
        return machine != null && !machine.isRemoved() && player.level().getBlockEntity(machine.getBlockPos()) == machine
                && player.distanceToSqr(machine.getBlockPos().getX() + 0.5, machine.getBlockPos().getY() + 0.5, machine.getBlockPos().getZ() + 0.5) <= 64;
    }
    private static boolean largeSlot(int index) { return index == 1 || TimeInjectorBlockEntity.isInputSlot(index); }
    @Override public boolean canDragTo(Slot slot) { return !largeSlot(slot.index) && super.canDragTo(slot); }
    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return !largeSlot(slot.index) && super.canTakeItemForPickAll(stack, slot); }
    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if(configuring || !stillValid(player))return;
        // Keep oversized stacks inside the machine. A player may only carry a normal stack.
        if (largeSlot(index)) {
            if (type == ClickType.QUICK_MOVE) { quickMoveStack(player, index); return; }
            if (type == ClickType.PICKUP && (button == 0 || button == 1)) {
                var carried = getCarried();
                var stored = storage.getStackInSlot(index);
                if (carried.isEmpty()) {
                    int wanted = button == 1 ? (stored.getCount() + 1) / 2 : stored.getCount();
                    setCarried(storage.extractItem(index, wanted, false));
                } else if (index == 1) {
                    if (ItemStack.isSameItemSameComponents(stored, carried)) {
                        int room = carried.getMaxStackSize() - carried.getCount();
                        var extracted = storage.extractItem(1, room, false);
                        var next = carried.copy(); next.grow(extracted.getCount()); setCarried(next);
                    }
                } else if (stored.isEmpty() || ItemStack.isSameItemSameComponents(stored, carried)) {
                    int amount = button == 1 ? 1 : carried.getCount();
                    var remainder = storage.insertItem(index, carried.copyWithCount(amount), false);
                    var next = carried.copy(); next.shrink(amount - remainder.getCount()); setCarried(next);
                } else if (stored.getCount() <= stored.getMaxStackSize() && storage.isItemValid(index, carried)) {
                    storage.setStackInSlot(index, carried.copy()); setCarried(stored.copy());
                }
                broadcastChanges();
                return;
            }
            if (type == ClickType.SWAP && (button >= 0 && button < 9 || button == 40)) {
                var hotbar = player.getInventory().getItem(button);
                var stored = storage.getStackInSlot(index);
                if (hotbar.isEmpty()) player.getInventory().setItem(button, storage.extractItem(index, stored.getMaxStackSize(), false));
                else if (index == 1) {
                    if (ItemStack.isSameItemSameComponents(hotbar, stored)) {
                        var moved = storage.extractItem(1, hotbar.getMaxStackSize() - hotbar.getCount(), false);
                        var next = hotbar.copy(); next.grow(moved.getCount()); player.getInventory().setItem(button, next);
                    }
                }
                else if (stored.isEmpty() || ItemStack.isSameItemSameComponents(hotbar, stored)) {
                    player.getInventory().setItem(button, storage.insertItem(index, hotbar.copy(), false));
                } else if (stored.getCount() <= stored.getMaxStackSize() && storage.isItemValid(index, hotbar)) {
                    storage.setStackInSlot(index, hotbar.copy()); player.getInventory().setItem(button, stored.copy());
                }
                broadcastChanges(); return;
            }
            if (type == ClickType.THROW && getCarried().isEmpty()) {
                var dropped = storage.extractItem(index, button == 0 ? 1 : storage.getStackInSlot(index).getMaxStackSize(), false);
                if (!dropped.isEmpty()) player.drop(dropped, true);
                return;
            }
            return;
        }
        super.clicked(index, button, type, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (configuring || !stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        if (largeSlot(index)) {
            var toMove = stack.copyWithCount(Math.min(stack.getCount(), stack.getMaxStackSize()));
            int before = toMove.getCount();
            if (!moveItemStackTo(toMove, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
            storage.extractItem(index, before - toMove.getCount(), false);
        } else if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        } else {
            var remainder = stack.copy();
            if (stack.is(AEItems.SPEED_CARD.asItem()) || org.ae2ts.ae2ts.upgrade.HyperspacetimeCard.card(stack)) {
                for (int target = 2; target < 6 && !remainder.isEmpty(); target++) remainder = storage.insertItem(target, remainder, false);
            } else {
                for (int pass = 0; pass < 2; pass++)
                    for (int input = 0; input < TimeInjectorBlockEntity.INPUT_SLOTS && !remainder.isEmpty(); input++) {
                        int target = TimeInjectorBlockEntity.inputSlot(input);
                        if (storage.getStackInSlot(target).isEmpty() == (pass == 1))
                            remainder = storage.insertItem(target, remainder, false);
                    }
            }
            if (remainder.getCount() == stack.getCount()) return ItemStack.EMPTY;
            slot.setByPlayer(remainder);
        }
        slot.onTake(player, stack);
        return original;
    }
}
