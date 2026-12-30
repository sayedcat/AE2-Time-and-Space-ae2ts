package org.ae2ts.ae2ts.lithography;

import Item.ModItem;
import java.util.Arrays;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.*;
import org.ae2ts.ae2ts.lens.SpectrumNetwork;

public final class LithographyInputEntity extends BlockEntity {
    public static final int CELL_TICKS = 8;
    public static final int MIN_LIGHT = 10;
    private final int[] cutRows = new int[16];
    private int row, column = 15, progress, rotorStep = -1, retryTicks;
    private boolean running, hadSilicon, exporting;
    private ItemStack exportBuffer = ItemStack.EMPTY;
    private long syncTick;

    public static boolean isChipSubstratePattern(int[] rows) {
        return ChipSubstratePattern.FINISHED.matches(rows);
    }

    public static boolean accepts(ItemStack stack) {
        return silicon(stack) || stack.is(ModItem.SPIRAL_ROTOR.get());
    }

    private static boolean silicon(ItemStack stack) {
        return stack.is(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.get());
    }

    private int waferSlot() {
        for (int i = 0; i < inventory.getSlots(); i++) if (silicon(inventory.getStackInSlot(i))) return i;
        return -1;
    }

    public int rotors() {
        int total = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            var item = inventory.getStackInSlot(i);
            if (item.is(ModItem.SPIRAL_ROTOR.get())) total += item.getCount();
        }
        return total;
    }

    ItemStack removeRotors() {
        for (int i = 0; i < inventory.getSlots(); i++)
            if (inventory.getStackInSlot(i).is(ModItem.SPIRAL_ROTOR.get())) return inventory.extractItem(i, 64, false);
        return ItemStack.EMPTY;
    }

    public int rotorStep() { return rotorStep; }
    public int row() { return row; }
    public int column() { return column; }
    public int progress() { return progress; }
    public boolean running() { return running; }
    public int cutRow(int r) { return cutRows[r]; }
    public ItemStack pendingExport() { return exportBuffer; }

    private boolean blank() {
        for (int bits : cutRows) if (bits != 0) return false;
        return true;
    }

    // Never overwrite a partially etched manual design when a rotor is inserted.
    public boolean automatic() {
        return rotors() > 0 && (rotorStep >= 0 || !exportBuffer.isEmpty() || (!running && blank()));
    }

    private void resetWafer() {
        Arrays.fill(cutRows, 0);
        row = progress = 0;
        column = 15;
        rotorStep = -1;
        running = false;
    }

    public void refreshSilicon() {
        boolean present = waferSlot() >= 0;
        if (hadSilicon != present) {
            resetWafer();
            hadSilicon = present;
        }
        if (rotorStep >= 0 && rotors() == 0) running = false;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public boolean exportChip() {
        if (level == null || level.isClientSide || exporting || LithographyStructure.find(level, worldPosition) == null) return false;
        if (exportBuffer.isEmpty()) {
            int slot = waferSlot();
            if (slot < 0 || running || blank() || (rotorStep >= 0 && rotors() > 0)) return false;
            var pattern = cutRows.clone();
            boolean matches = isChipSubstratePattern(pattern);
            var chip = matches ? ModItem.CHIP_SUBSTRATE.toStack() : ModItem.ETCHED_MONOCRYSTALLINE_SILICON.toStack();
            if (!matches) net.minecraft.world.item.component.CustomData.update(
                    net.minecraft.core.component.DataComponents.CUSTOM_DATA, chip, tag -> {
                        tag.putInt("EtchSize", 16);
                        tag.putIntArray("EtchRows", pattern);
                    });
            // Commit exactly one wafer to the persistent buffer before touching adjacent inventories.
            exportBuffer = chip;
            resetWafer();
            inventory.extractItem(slot, 1, false);
        }
        exporting = true;
        try {
            for (var side : Direction.values()) {
                var target = worldPosition.relative(side);
                if (!level.hasChunkAt(target)) continue;
                var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, side.getOpposite());
                if (handler == null) continue;
                exportBuffer = ItemHandlerHelper.insertItemStacked(handler, exportBuffer, false);
                if (exportBuffer.isEmpty()) {
                    retryTicks = 0;
                    sync();
                    return true;
                }
            }
            return false;
        } finally {
            exporting = false;
        }
    }

 public boolean hasCutPower(){
  if(level==null)return false;var formed=LithographyStructure.find(level,worldPosition);if(formed==null)return false;
  for(var local:new BlockPos[]{new BlockPos(2,2,1),new BlockPos(2,3,1)}){
   var be=level.getBlockEntity(formed.at(local));
   if(org.ae2ts.ae2ts.lens.LensBeam.receiverStrength(level,formed.at(local))>=MIN_LIGHT)return true;
   if(be instanceof org.ae2ts.ae2ts.lens.LaserReceiverEntity laser&&laser.received()!=null&&laser.received().strength()>=MIN_LIGHT)return true;
   if(be instanceof org.ae2ts.ae2ts.lens.PhotosensitivePortEntity port&&port.getBlockState().getValue(org.ae2ts.ae2ts.block.PhotosensitivePortBlock.MODE)==org.ae2ts.ae2ts.block.PhotosensitivePortBlock.Mode.PHOTOSENSITIVE&&port.received()!=null&&port.received().strength()>=MIN_LIGHT)return true;
  }return false;
 }

    public boolean control(int button) {
        refreshSilicon();
        if (button < 0 || button > 5 || automatic()) return false;
        if (button == 5) return exportChip();
        if (button == 2) {
            if (running) running = false;
            else {
                if (!hadSilicon) return false;
                SpectrumNetwork.recalculate(level);
                if (!hasCutPower()) return false;
                if (column < 0) column = 15;
                running = true;
            }
        } else {
            if (button == 3 || button == 4) {
                int next = row + (button == 3 ? -1 : 1);
                if (next < 0 || next >= 16) return false;
                row = next;
            } else {
                if (!hadSilicon) return false;
                System.arraycopy(ChipSubstratePattern.rotate(cutRows, button == 0), 0, cutRows, 0, 16);
            }
            column = 15;
            progress = 0;
        }
        if (rotorStep >= 0) {
            rotorStep = -1;
            progress = 0;
        }
        sync();
        return true;
    }

    public void tickCut() {
        if (level == null || level.isClientSide || exporting) return;
        if (!exportBuffer.isEmpty() && rotors() > 0) {
            if (retryTicks > 0) retryTicks--;
            if (retryTicks == 0 && !exportChip()) retryTicks = 10;
            return;
        }
        if (!hadSilicon) return;
        boolean auto = automatic();
        if (!running && !auto) return;
        SpectrumNetwork.update(level);
        if (!hasCutPower()) {
            if (running) { running = false; sync(); }
            return;
        }
        if (auto && !running) {
            if (rotorStep < 0) {
                resetWafer();
                rotorStep = 0;
            }
            running = true;
            sync();
        }
        setChanged();
        if (++progress < (auto ? RotorProgram.CELL_TICKS : CELL_TICKS)) return;
        progress = 0;
        cutRows[row] |= 1 << column;
        if (!auto) {
            if (--column < 0) running = false;
            return;
        }
        var previous = RotorProgram.cell(rotorStep);
        if (++rotorStep == RotorProgram.size()) {
            running = false;
            rotorStep = -1;
            if (isChipSubstratePattern(cutRows) && !exportChip()) retryTicks = 10;
            return;
        }
        var next = RotorProgram.cell(rotorStep);
        RotorProgram.orient(cutRows, previous, next);
        row = next.row();
        column = next.column();
        sync();
    }

    public RotorProgram.Motion motion(float partial) {
        if (rotorStep < 0) return null;
        float ticks = progress + (running ? Math.max(0L, level.getGameTime() - syncTick) + partial : 0f);
        return RotorProgram.motion(rotorStep, ticks);
    }

    // Keep all nine original wafer positions when loading existing worlds. The extra
    // position takes rotors, and slot eight always remains available for silicon.
    private final ItemStackHandler inventory = new ItemStackHandler(10) {
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return silicon(stack) ? slot != 9 : slot != 8 && stack.is(ModItem.SPIRAL_ROTOR.get());
        }
        @Override protected void onContentsChanged(int slot) {
            refreshSilicon();
            sync();
        }
    };

    private final IItemHandler input = new IItemHandler() {
        public int getSlots() { return inventory.getSlots(); }
        public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot).copy(); }
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!inventory.isItemValid(slot, stack) || level == null || level.isClientSide || isRemoved()
                    || LithographyStructure.find(level, worldPosition) == null) return stack;
            return inventory.insertItem(slot, stack, simulate);
        }
        public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        public boolean isItemValid(int slot, ItemStack stack) { return inventory.isItemValid(slot, stack); }
    };

    public LithographyInputEntity(BlockPos pos, BlockState state) { super(LithographyRegistration.ENTITY.get(), pos, state); }
    public ItemStackHandler inventory() { return inventory; }
    public IItemHandler input() { return input; }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Input", inventory.serializeNBT(registries));
        if (!exportBuffer.isEmpty()) tag.put("ExportBuffer", exportBuffer.save(registries));
        tag.putIntArray("CutRows", cutRows.clone());
        tag.putInt("CutRow", row);
        tag.putInt("CutColumn", column);
        tag.putInt("CutProgress", progress);
        if (rotorStep >= 0) tag.putInt("RotorStep", rotorStep);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var stored = tag.getCompound("Input").copy();
        stored.putInt("Size", 10);
        inventory.deserializeNBT(registries, stored);
        exportBuffer = tag.contains("ExportBuffer") ? ItemStack.parseOptional(registries, tag.getCompound("ExportBuffer")) : ItemStack.EMPTY;
        var rows = tag.getIntArray("CutRows");
        Arrays.fill(cutRows, 0);
        for (int i = 0; i < Math.min(16, rows.length); i++) cutRows[i] = rows[i] & 65535;
        row = Math.clamp(tag.getInt("CutRow"), 0, 15);
        column = tag.contains("CutColumn") ? Math.clamp(tag.getInt("CutColumn"), -1, 15) : 15;
        rotorStep = tag.contains("RotorStep") ? tag.getInt("RotorStep") : -1;
        if (rotorStep < 0 || rotorStep >= RotorProgram.size()) rotorStep = -1;
        if (rotorStep >= 0) {
            row = RotorProgram.cell(rotorStep).row();
            column = RotorProgram.cell(rotorStep).column();
        }
        progress = Math.clamp(tag.getInt("CutProgress"), 0, (rotorStep >= 0 ? RotorProgram.CELL_TICKS : CELL_TICKS) - 1);
        running = level != null && level.isClientSide && tag.getBoolean("Animating");
        syncTick = tag.getLong("AnimationTick");
        retryTicks = 0;
        hadSilicon = waferSlot() >= 0;
        if (!hadSilicon) resetWafer();
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = saveWithoutMetadata(registries);
        if (running) {
            tag.putBoolean("Animating", true);
            tag.putLong("AnimationTick", level.getGameTime());
        }
        return tag;
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    public ItemStack displayed() {
        int slot = waferSlot();
        return slot < 0 ? ItemStack.EMPTY : inventory.getStackInSlot(slot).copyWithCount(1);
    }
}
