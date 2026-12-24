package org.ae2ts.ae2ts.spatial;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;

public final class SpatialCoreBlock extends Block implements EntityBlock {
    public SpatialCoreBlock(Properties properties){super(properties);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new SpatialModuleBlockEntity(pos,state);}
    @Override @SuppressWarnings("unchecked") public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return !level.isClientSide&&type==SpatialRegistration.MODULE.get()?(l,p,s,b)->SpatialModuleBlockEntity.tick(l,p,s,(SpatialModuleBlockEntity)b):null;
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity entity,net.minecraft.world.item.ItemStack stack){
        super.setPlacedBy(level,pos,state,entity,stack);
        if(entity instanceof net.minecraft.world.entity.player.Player player&&level.getBlockEntity(pos) instanceof SpatialModuleBlockEntity be)be.node.setOwningPlayer(player);
    }
}
