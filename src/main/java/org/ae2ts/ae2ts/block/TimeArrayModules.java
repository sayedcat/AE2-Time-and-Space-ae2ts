package org.ae2ts.ae2ts.block;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Stored in the controller, never in the decorative shell. */
public final class TimeArrayModules extends SimpleContainer {
    private final AccessPortBlockEntity owner;
    // A player could refill the empty entropy slot after a legacy load had shifted
    // its contents left. Keep both stacks without using a different module's slot.
    private final NonNullList<ItemStack> unplaced = NonNullList.create();
    private boolean recoveryPending;

    public TimeArrayModules(AccessPortBlockEntity owner){super(4);this.owner=owner;}

    @Override
    public ListTag createTag(HolderLookup.Provider registries) {
        // Keep the existing EmbeddedModules list, but record each nonempty stack's slot.
        var tag = ContainerHelper.saveAllItems(new CompoundTag(), getItems(), registries)
                .getList(ContainerHelper.TAG_ITEMS, Tag.TAG_COMPOUND);
        for (var stack : unplaced) tag.add(stack.save(registries));
        return tag;
    }

    public void load(ListTag tag, HolderLookup.Provider registries) {
        fromTag(tag, registries);
    }

    @Override
    public void fromTag(ListTag tag, HolderLookup.Provider registries) {
        // Restore in place without firing inventory/CPU callbacks during block entity load.
        var slots = getItems();
        slots.clear();
        unplaced.clear();
        recoveryPending = false;
        if (tag.isEmpty()) return;
        for (int i = 0; i < tag.size(); i++) {
            var entry = tag.getCompound(i);
            var stack = ItemStack.parseOptional(registries, entry);
            if (stack.isEmpty()) continue;
            int slot = entry.contains("Slot", Tag.TAG_ANY_NUMERIC) ? entry.getInt("Slot") : -1;
            if (slot >= 0 && slot < slots.size() && canPlaceItem(slot, stack) && slots.get(slot).isEmpty()) {
                slots.set(slot, stack);
            } else {
                unplaced.add(stack);
            }
        }

        // Old SimpleContainer saves omitted empty slots. Infer the socket by unit type,
        // including stacks that already shifted into another socket before the last save.
        restoreVacantSlots();
    }

    private boolean restoreVacantSlots() {
        boolean restored = false;
        for (var it = unplaced.iterator(); it.hasNext();) {
            var stack = it.next();
            for (int slot = 0; slot < getContainerSize(); slot++) {
                if (getItem(slot).isEmpty() && canPlaceItem(slot, stack)) {
                    getItems().set(slot, stack);
                    it.remove();
                    restored = true;
                    break;
                }
            }
        }
        return restored;
    }

    // Run after the menu transaction, never while it is still removing a stack.
    void recoverExtras() {
        if (!recoveryPending) return;
        if (restoreVacantSlots()) setChanged();
        recoveryPending = false;
    }

    void dropAll() {
        Containers.dropContents(owner.getLevel(), owner.getBlockPos(), this);
        Containers.dropContents(owner.getLevel(), owner.getBlockPos(), unplaced);
        clearContent();
    }

    @Override
    public void clearContent() {
        unplaced.clear();
        super.clearContent();
    }

    public static Item item(int slot){return switch(slot){
        case 0->TimeUnitRegistration.MEMORY.item().get();
        case 1->TimeUnitRegistration.PARALLEL.item().get();
        case 2->AeUnitRegistration.INSTANT_EXECUTION.item().get();
        default->TimeUnitRegistration.ENTROPY_REDUCTION.item().get();};}
    public int limit(int slot){if(slot==3)return 50;int used=0;for(int i=0;i<3;i++)if(i!=slot)used+=getItem(i).getCount();return Math.max(0,Math.min(slot==2?4:26,26-used));}
    @Override public boolean canPlaceItem(int slot,ItemStack stack){return stack.is(item(slot));}
    @Override
    public void setChanged() {
        recoveryPending = !unplaced.isEmpty();
        super.setChanged();
        owner.setChanged();
        if (owner.getLevel() != null && !owner.getLevel().isClientSide) owner.modulesChanged();
    }
}
