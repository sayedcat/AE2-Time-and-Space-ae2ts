package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class UnificationControllerEntity extends BlockEntity {
    private boolean formed;
    private long checked = Long.MIN_VALUE;

    public UnificationControllerEntity(BlockPos p, BlockState s) {
        super(UnificationSquareControllerRegistration.ENTITY.get(), p, s);
    }

    // A distant client may see the controller before the far side of the frame arrives.
    public static void tick(Level level, BlockPos pos, BlockState state, UnificationControllerEntity entity) {
        entity.formed();
    }

    public boolean formed() {
        if (level == null) return false;
        if (level.isClientSide) return formed;
        long now = level.getGameTime();
        if (checked == Long.MIN_VALUE || now < checked || now - checked >= 20) refreshFormed();
        return formed;
    }

    public boolean refreshFormed() {
        if (level == null) return false;
        if (level.isClientSide) return formed;
        checked = level.getGameTime();
        boolean next = UnificationStructure.matches(level, worldPosition);
        if (next != formed) {
            formed = next;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return formed;
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putBoolean("FrameComplete", formed);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        formed = tag.getBoolean("FrameComplete");
        checked = Long.MIN_VALUE;
    }
}
