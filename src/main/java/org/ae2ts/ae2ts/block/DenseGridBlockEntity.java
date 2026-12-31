package org.ae2ts.ae2ts.block;

import appeng.api.networking.*;
import appeng.api.networking.security.IActionHost;
import appeng.api.util.AECableType;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A single six-sided AE node. Formation and machine activity never change its cable connections. */
public abstract class DenseGridBlockEntity extends BlockEntity implements IInWorldGridNodeHost, IActionHost {
    private final double idlePower;
    private IManagedGridNode node;
    private CompoundTag savedNode;

    protected DenseGridBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, double idlePower) {
        super(type, pos, state);
        this.idlePower = idlePower;
        node = createNode();
    }

    private IManagedGridNode createNode() {
        return GridHelper.createManagedNode(this, new IGridNodeListener<DenseGridBlockEntity>() {
            @Override public void onSaveChanges(DenseGridBlockEntity be, IGridNode node) { be.setChanged(); }
        }).setInWorldNode(true).setFlags(GridFlags.DENSE_CAPACITY).setIdlePowerUsage(idlePower)
                .setExposedOnSides(EnumSet.allOf(Direction.class));
    }

    public final IManagedGridNode node() { return node; }
    @Override public final IGridNode getGridNode(Direction side) { return node.getNode(); }
    @Override public final IGridNode getActionableNode() { return node.getNode(); }
    @Override public final AECableType getCableConnectionType(Direction side) { return AECableType.DENSE_SMART; }

    @Override public void onLoad() {
        super.onLoad();
        if (!level.isClientSide) GridHelper.onFirstTick(this, DenseGridBlockEntity::connect);
    }

    private void connect() {
        if (isRemoved() || node.isReady() || !level.hasChunkAt(worldPosition)
                || level.getBlockEntity(worldPosition) != this) return;
        if (savedNode != null) node.loadFromNBT(savedNode);
        node.setVisualRepresentation(getBlockState().getBlock().asItem()).create(level, worldPosition);
        savedNode = null;
    }

    private void disconnect() {
        if (!node.isReady()) return;
        savedNode = new CompoundTag();
        node.saveToNBT(savedNode);
        node.destroy();
        // AE managed nodes cannot be created a second time after destruction.
        node = createNode();
    }

    @Override public void setRemoved() { disconnect(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { disconnect(); super.onChunkUnloaded(); }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (savedNode != null) tag.merge(savedNode);
        else node.saveToNBT(tag);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // Keep the existing assembly's AE tag. Older controllers have no node data.
        if (!node.isReady() && tag.get("gn") instanceof CompoundTag data) {
            savedNode = new CompoundTag();
            savedNode.put("gn", data.copy());
        }
    }
}
