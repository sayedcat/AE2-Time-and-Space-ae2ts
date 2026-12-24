package org.ae2ts.ae2ts.assembly;

import appeng.core.definitions.AEItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class SpacetimeAssemblyMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = SpacetimeAssemblyBlockEntity.SLOTS;
    // Same commands as the injector/engraver: 0 export, 10..15 faces, 16 clear.
    private final SpacetimeAssemblyBlockEntity machine;
    private final ContainerData data;
    private final ItemStackHandler storage;
    private boolean configuring;

    public SpacetimeAssemblyMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, inventory.player.level().getBlockEntity(buffer.readBlockPos()) instanceof SpacetimeAssemblyBlockEntity be ? be : null);
    }

    public SpacetimeAssemblyMenu(int id, Inventory inventory, SpacetimeAssemblyBlockEntity machine) {
        super(SpacetimeAssemblyRegistration.MENU.get(), id);
        this.machine = machine;
        boolean client = machine == null || inventory.player.level().isClientSide;
        data = client ? new SimpleContainerData(9) : machine.data;
        storage = client ? new ItemStackHandler(MACHINE_SLOTS) : machine.inventory();
        for (int i = 0; i < MACHINE_SLOTS; i++) {
            int index = i;
            int x = i < 9 ? 20 + i % 3 * 18 : i == 9 ? 122 : 180;
            int y = i < 9 ? 20 + i / 3 * 18 : i == 9 ? 38 : 5 + (i - 10) * 18;
            addSlot(new SlotItemHandler(storage, i, x, y) {
                @Override public boolean isActive() { return !configuring; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return index < 9 || index >= 10 && stack.is(AEItems.SPEED_CARD.asItem());
                }
                @Override public int getMaxStackSize() { return index >= 10 ? 1 : index<9?SpacetimeAssemblyBlockEntity.INPUT_CAPACITY:SpacetimeAssemblyBlockEntity.OUTPUT_CAPACITY; }
                @Override public int getMaxStackSize(ItemStack stack) { return getMaxStackSize(); }
            });
        }
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 94 + row * 18) {
                @Override public boolean isActive() { return !configuring; }
            });
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, 8 + column * 18, 152) {
                @Override public boolean isActive() { return !configuring; }
            });
        addDataSlots(data);
    }

    public void setConfiguring(boolean value) { configuring = value; }
    public int energyStored() { return (data.get(0) & 65535) | ((data.get(1) & 65535) << 16); }
    public int energyCapacity() { return (data.get(2) & 65535) | ((data.get(3) & 65535) << 16); }
    public int outputMask() { return data.get(5); }
    public boolean autoOutput() { return data.get(6) != 0; }
    public int progress() { return data.get(7); }
    public int duration() { return data.get(8); }
    public ItemStack neighborIcon(int side) {
        if (machine == null || machine.getLevel() == null || side < 0 || side >= 6) return ItemStack.EMPTY;
        var pos = machine.getBlockPos().relative(machine.relativeDirection(side));
        return machine.getLevel().hasChunkAt(pos) ? new ItemStack(machine.getLevel().getBlockState(pos).getBlock()) : ItemStack.EMPTY;
    }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (machine == null || player.level().isClientSide || !stillValid(player) || player.isSpectator() || !player.mayBuild()) return false;
        if (id == 0) machine.toggleAutoOutput();
        else if (!machine.autoOutput()) return false;
        else if (id >= 10 && id < 16) machine.toggleOutputSide(id - 10);
        else if (id == 16) machine.clearOutputSides();
        else return false;
        broadcastChanges();
        return true;
    }
    @Override public boolean stillValid(Player player) {
        return machine != null && !machine.isRemoved() && player.level().getBlockEntity(machine.getBlockPos()) == machine
                && player.distanceToSqr(machine.getBlockPos().getCenter()) <= 64;
    }
    private static boolean largeSlot(int index) { return index>=0&&index<=9; }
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
                } else if (index == 9) {
                    if (ItemStack.isSameItemSameComponents(stored, carried)) {
                        int room = carried.getMaxStackSize() - carried.getCount();
                        var extracted = storage.extractItem(9, room, false);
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
                else if (index == 9) {
                    if (ItemStack.isSameItemSameComponents(hotbar, stored)) {
                        var moved = storage.extractItem(9, hotbar.getMaxStackSize() - hotbar.getCount(), false);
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
                for (int target = 10; target < 14 && !remainder.isEmpty(); target++) remainder = storage.insertItem(target, remainder, false);
            } else {
                for (int pass = 0; pass < 2; pass++)
                    for (int input = 0; input < SpacetimeAssemblyBlockEntity.INPUTS && !remainder.isEmpty(); input++) {
                        int target = input;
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
