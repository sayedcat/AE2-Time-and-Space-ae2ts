package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.api.networking.crafting.ICraftingProvider;
import org.ae2ts.ae2ts.hollow.MolecularUnweaver;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic;
import org.ae2ts.ae2ts.provider.StructureProviders;
import org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class UnificationControllerEntity extends DenseGridBlockEntity {
    private final MolecularUnweaver unweaver = new MolecularUnweaver(this);
    private boolean formed, refreshSockets = true;
    public MolecularUnweaver unweaver() { return unweaver; }
    public BlockEntity socket(Direction side) {
        if (side == null || !side.getAxis().isHorizontal() || level == null) return null;
        var be = StructureProviders.loadedEntity(level, worldPosition.relative(side));
        return be == null || be.isRemoved() ? null : be;
    }
    public PatternProviderBlockEntity provider(Direction side) {
        return socket(side) instanceof PatternProviderBlockEntity be && StructureProviders.isProvider(be.getBlockState())
                ? be : null;
    }
    public void notifyPatterns() {
        for (var side : Direction.Plane.HORIZONTAL) {
            var provider = provider(side);
            if (provider != null) ICraftingProvider.requestUpdate(provider.getMainNode());
        }
    }
    private void refreshProviders() {
        refreshSockets = false;
        for (var side : Direction.Plane.HORIZONTAL) {
            var provider = provider(side);
            if (provider != null) ((ConjugatePatternProviderLogic)provider.getLogic()).refreshFactoryMode();
        }
    }

    @Override public void onLoad() {
        super.onLoad();
        if (!level.isClientSide) {
            UnificationStructure.track(this);
            invalidateFrame();
        }
    }
    @Override public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            UnificationStructure.forget(this);
            refreshProviders();
        }
    }
    @Override public void onChunkUnloaded() {
        UnificationStructure.forget(this);
        super.onChunkUnloaded();
    }
    void invalidateFrame() {
        checked = Long.MIN_VALUE;
        refreshSockets = true;
    }

    private long checked = Long.MIN_VALUE;

    public UnificationControllerEntity(BlockPos p, BlockState s) {
        super(UnificationSquareControllerRegistration.ENTITY.get(), p, s, 0);
    }

    // A distant client may see the controller before the far side of the frame arrives.
    public static void tick(Level level, BlockPos pos, BlockState state, UnificationControllerEntity entity) {
        entity.tick();
    }

    public void tick() {
        boolean complete = formed();
        if (refreshSockets) refreshProviders();
        if (!complete) return;
        unweaver.refreshRecipes();
        WorkTimeAcceleration.tick(this, unweaver::tick);
    }

    public boolean formed() {
        if (level == null || isRemoved()) return false;
        if (level.isClientSide) return formed;
        long now = level.getGameTime();
        if (checked == Long.MIN_VALUE || now < checked || now - checked >= 20) refreshFormed();
        return formed;
    }

    public boolean refreshFormed() {
        if (level == null || isRemoved()) return false;
        if (level.isClientSide) return formed;
        UnificationStructure.track(this);
        checked = level.getGameTime();
        refreshSockets = true;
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

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        unweaver.save(tag, registries);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        formed = tag.getBoolean("FrameComplete");
        if (tag.contains("MolecularUnweaving")) unweaver.load(tag, registries);
        invalidateFrame();
    }
}
