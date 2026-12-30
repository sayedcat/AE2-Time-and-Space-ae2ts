package org.ae2ts.ae2ts.assembly;

import appeng.api.networking.*;
import appeng.api.util.AECableType;
import appeng.core.definitions.AEItems;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.*;
import java.util.EnumSet;

public final class SpacetimeAssemblyBlockEntity extends BlockEntity implements MenuProvider, IInWorldGridNodeHost, org.ae2ts.ae2ts.machine.TimeMachineStatus {
    public static final int INPUT_CAPACITY = org.ae2ts.ae2ts.machine.MachineTier.ASSEMBLY_SLOT_CAPACITY;
    public static final int OUTPUT_CAPACITY = INPUT_CAPACITY;
    public static final int INPUT_SLOTS=9, INVENTORY_SLOTS=14, INPUTS=9, OUTPUT=9, CARD_START=10, SLOTS=14, ENERGY_CAPACITY=100_000_000;
    // Keep the original input/output/card indices stable for existing worlds.
    public static int inputSlot(int index) { return index; }
    public static boolean isInputSlot(int slot) { return slot>=0&&slot<9; }
    public static final double TASK_ENERGY_FE = 100_000_000;
    private final IManagedGridNode node = GridHelper.createManagedNode(this, new IGridNodeListener<SpacetimeAssemblyBlockEntity>() {
        @Override public void onSaveChanges(SpacetimeAssemblyBlockEntity owner, IGridNode gridNode) { owner.setChanged(); }
    }).setInWorldNode(true).setFlags().setIdlePowerUsage(0).setExposedOnSides(EnumSet.allOf(Direction.class));
    private final org.ae2ts.ae2ts.machine.MachineEnergyBuffer energyBuffer =
            new org.ae2ts.ae2ts.machine.MachineEnergyBuffer((int) TASK_ENERGY_FE, this::setChanged);
    public org.ae2ts.ae2ts.machine.MachineEnergyBuffer energyBuffer() { return energyBuffer; }
    public void clearOutputSides(){outputMask=0;setChanged();}
    public boolean working(){return getBlockState().getValue(SpacetimeAssemblyBlock.LIT);}
    public void attachBatchCredit(ItemStack stack){batchWork.attachCredit(this,stack);}
    private final org.ae2ts.ae2ts.machine.TierLocalWork batchWork=new org.ae2ts.ae2ts.machine.TierLocalWork();
    private int progress,duration,status;
    private boolean autoOutput;
    private int outputMask;

    // The client predicts clicks in a separate inventory with the same limits as the server.
    static class AssemblyInventory extends ItemStackHandler {
        AssemblyInventory() { super(INVENTORY_SLOTS); }
        @Override public int getSlotLimit(int slot) { return isInputSlot(slot) ? INPUT_CAPACITY : slot == 9 ? OUTPUT_CAPACITY : 1; }
        @Override protected int getStackLimit(int slot, ItemStack stack) { return isInputSlot(slot) || slot == 9 ? getSlotLimit(slot) : super.getStackLimit(slot, stack); }
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return super.extractItem(slot,Math.min(amount,getStackInSlot(slot).getMaxStackSize()),simulate);}
    }

    private final ItemStackHandler inventory = new AssemblyInventory() {
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return isInputSlot(slot) ? !stack.isEmpty() : slot >= 10 && slot < 14 && org.ae2ts.ae2ts.upgrade.HyperspacetimeCard.localAccepts(this,slot,10,stack);
        }
        @Override protected void onContentsChanged(int slot){setChanged();}
        @Override public CompoundTag serializeNBT(HolderLookup.Provider registries) {
            // Keep inventory persistence consistent with AE2TS machines.
            var tag = new CompoundTag();
            tag.putInt("LayoutVersion", 3);
            var items = new ListTag();
            for (int slot = 0; slot < getSlots(); slot++) {
                var stack = getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    var entry = new CompoundTag();
                    entry.putInt("Slot", slot);
                    entry.putInt("StoredCount", stack.getCount());
                    entry.put("Stack", stack.copyWithCount(1).save(registries));
                    items.add(entry);
                }
            }
            tag.put("StoredItems", items);
            return tag;
        }
        @Override public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
            setSize(INVENTORY_SLOTS);
            if (tag.contains("StoredItems", Tag.TAG_LIST)) {
                var items = tag.getList("StoredItems", Tag.TAG_COMPOUND);
                for (int i = 0; i < items.size(); i++) {
                    var entry = items.getCompound(i);
                    int slot = entry.getInt("Slot");
                    if (slot >= 0 && slot < INVENTORY_SLOTS) {
                        var stack = ItemStack.parseOptional(registries, entry.getCompound("Stack"));
                        int stored=Math.max(0,entry.getInt("StoredCount"));
                        if(stored>getSlotLimit(slot))batchWork.overflow(stack.copyWithCount(stored-getSlotLimit(slot)),slot==9);
                        stack.setCount(Math.min(stored,getSlotLimit(slot)));
                        stacks.set(slot, stack);
                    }
                }
            } else {
                // Preserve original 14-slot standard saves, including upgrades.
                var items = tag.getList("Items", Tag.TAG_COMPOUND);
                for (int i = 0; i < items.size(); i++) {
                    var entry = items.getCompound(i);
                    int slot = entry.getInt("Slot");
                    if (slot >= 0 && slot < INVENTORY_SLOTS) stacks.set(slot, ItemStack.parseOptional(registries, entry));
                }
            }
        }
    };
    public final ContainerData data=new ContainerData(){
        public int get(int i){return switch(i){case 0->energyBuffer.getEnergyStored()&65535;case 1->energyBuffer.getEnergyStored()>>>16;
            case 2->energyBuffer.getMaxEnergyStored()&65535;case 3->energyBuffer.getMaxEnergyStored()>>>16;
            case 4->63;case 5->outputMask;case 6->autoOutput?1:0;case 7->progress;case 8->duration;default->0;};}
        public void set(int i,int v){}public int getCount(){return 9;}
    };
    public SpacetimeAssemblyBlockEntity(BlockPos pos, BlockState state) {
        super(SpacetimeAssemblyRegistration.ENTITY.get(), pos, state);
        updateConnectionSides(state);
    }
    private void updateConnectionSides(BlockState state) {
        var sides = EnumSet.allOf(Direction.class);
        node.setExposedOnSides(sides);
    }
    @Override public void setBlockState(BlockState state) {
        var previous = getBlockState();
        super.setBlockState(state);
        if (node != null && previous.getValue(SpacetimeAssemblyBlock.FACING) != state.getValue(SpacetimeAssemblyBlock.FACING))
            updateConnectionSides(state);
    }
    public ItemStackHandler inventory() { return inventory; }
    public IItemHandler automation() { return automation(null); }
    public IItemHandler automation(Direction side){return new IItemHandler(){
        private void check(int i){if(i<0||i>9)throw new IndexOutOfBoundsException(i);}
        public int getSlots(){return 10;}
        public ItemStack getStackInSlot(int i){check(i);return inventory.getStackInSlot(i);}
        public ItemStack insertItem(int i,ItemStack stack,boolean simulate){check(i);return i<9?inventory.insertItem(i,stack,simulate):stack;}
        public ItemStack extractItem(int i,int n,boolean simulate){check(i);return i==9&&(side==null?outputMask!=0:allowsOutput(side))?inventory.extractItem(i,n,simulate):ItemStack.EMPTY;}
        public int getSlotLimit(int i){check(i);return inventory.getSlotLimit(i);}
        public boolean isItemValid(int i,ItemStack stack){check(i);return i<9&&inventory.isItemValid(i,stack);}
    };}
    public IManagedGridNode mainNode() { return node; }
    public int speedMultiplier() {
        if(org.ae2ts.ae2ts.upgrade.HyperspacetimeCard.localInstalled(inventory,10))return Integer.MAX_VALUE;
        int cards = 0;
        for (int slot = 10; slot < 14; slot++) if (inventory.getStackInSlot(slot).is(AEItems.SPEED_CARD.asItem())) cards++;
        return 1 << cards;
    }
    public boolean autoOutput() { return autoOutput; }
    public int outputMask() { return outputMask; }
    public void toggleAutoOutput() { autoOutput = !autoOutput; setChanged(); }
    public void toggleOutputSide(int side) { if (side >= 0 && side < 6) { outputMask ^= 1 << side; setChanged(); } }
    public Direction relativeDirection(int side) {
        var front = getBlockState().getValue(SpacetimeAssemblyBlock.FACING);
        return switch (side) { case 0 -> front; case 1 -> front.getOpposite(); case 2 -> front.getCounterClockWise();
            case 3 -> front.getClockWise(); case 4 -> Direction.UP; default -> Direction.DOWN; };
    }
    private boolean allowsOutput(Direction direction) {
        for (int side = 0; side < 6; side++) if (relativeDirection(side) == direction) return (outputMask & (1 << side)) != 0;
        return false;
    }
    private void pushOutput() {
        if (!autoOutput || inventory.getStackInSlot(9).isEmpty()) return;
        for (int side = 0; side < 6; side++) {
            if ((outputMask & (1 << side)) == 0) continue;
            var direction = relativeDirection(side);
            var target = worldPosition.relative(direction);
            if (!level.hasChunkAt(target)) continue;
            var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, direction.getOpposite());
            if (handler == null) continue;
            var output = inventory.getStackInSlot(9);
            int offered = Math.min(output.getCount(), output.getMaxStackSize());
            var remainder = ItemHandlerHelper.insertItemStacked(handler, output.copyWithCount(offered), false);
            int moved = offered - remainder.getCount();
            if (moved > 0) inventory.setStackInSlot(9, output.copyWithCount(output.getCount() - moved));
            if (inventory.getStackInSlot(9).isEmpty()) break;
        }
    }
    @Override public IGridNode getGridNode(Direction side){return node.getNode();}
    @Override public AECableType getCableConnectionType(Direction side){return AECableType.COVERED;}
    public void resetImmediateProcessing() { }
    public static void tick(Level level,BlockPos pos,BlockState state,SpacetimeAssemblyBlockEntity machine){machine.work();}
    private void work(){
        if(level==null||level.isClientSide)return;
        if(!node.isReady()){node.setVisualRepresentation(SpacetimeAssemblyRegistration.ITEM.get());node.create(level,worldPosition);}
        energyBuffer.charge(node);pushOutput();
        batchWork.tick(this,"assembly",inventory,java.util.stream.IntStream.range(0,9).toArray(),9,OUTPUT_CAPACITY,energyBuffer,node,speedMultiplier());
        progress=batchWork.progress();duration=batchWork.duration();status=batchWork.status();
        updateLit();
    }
    private void updateLit() {
        if (getBlockState().getValue(SpacetimeAssemblyBlock.LIT) != (status == 1))
            level.setBlock(worldPosition, getBlockState().setValue(SpacetimeAssemblyBlock.LIT, status == 1), 3);
    }
    @Override public void setRemoved() { node.destroy(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { node.destroy(); super.onChunkUnloaded(); }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putBoolean("autoOutput",autoOutput);tag.putInt("outputMask",outputMask);
        batchWork.save(tag,registries);
        energyBuffer.save(tag);
        node.saveToNBT(tag);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        batchWork.load(tag,registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        autoOutput=tag.getBoolean("autoOutput");outputMask=tag.getInt("outputMask")&63;
        progress=batchWork.progress();duration=batchWork.duration();
        energyBuffer.load(tag);
        if (!node.isReady()) node.loadFromNBT(tag);
    }
    @Override public Component getDisplayName() { return Component.translatable("block.ae2ts.spacetime_assembly_unit"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) { return new SpacetimeAssemblyMenu(id, playerInventory, this); }
}
