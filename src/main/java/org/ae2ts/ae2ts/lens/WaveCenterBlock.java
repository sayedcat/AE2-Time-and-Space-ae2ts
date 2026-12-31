package org.ae2ts.ae2ts.lens;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class WaveCenterBlock extends Block implements EntityBlock {
    public WaveCenterBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaveCenterEntity(pos,state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return !level.isClientSide && type==LensRegistration.WAVE_ENTITY.get()
                ? (l,p,s,be) -> SpectrumNetwork.update(l) : null;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            if (!SpatialAccess.mayEdit(server,pos) || !(level.getBlockEntity(pos) instanceof WaveCenterEntity host))
                return InteractionResult.FAIL;
            SpectrumNetwork.refresh(level);
            server.openMenu(new SimpleMenuProvider((id,inv,p) -> new WaveCenterMenu(id,host),
                    Component.translatable("gui.ae2ts.wave.title")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
