package org.ae2ts.ae2ts.lithography;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class LithographyInputBlock extends Block implements EntityBlock {
 public LithographyInputBlock(Properties p){super(p);}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new LithographyInputEntity(p,s);}
 @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level l,BlockState s,net.minecraft.world.level.block.entity.BlockEntityType<T> type){return !l.isClientSide&&type==LithographyRegistration.ENTITY.get()?(level,p,state,be)->((LithographyInputEntity)be).tickCut():null;}
 @Override protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
  if(!s.is(next.getBlock())&&l.getBlockEntity(p) instanceof LithographyInputEntity be){
   if(!be.pendingExport().isEmpty())Block.popResource(l,p,be.pendingExport().copy());
   for(int i=0;i<be.inventory().getSlots();i++){var stack=be.inventory().getStackInSlot(i);if(!stack.isEmpty())Block.popResource(l,p,stack.copy());}
   l.invalidateCapabilities(p);
  }
  super.onRemove(s,l,p,next,moving);
 }
}
