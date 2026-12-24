package org.ae2ts.ae2ts.io;

import appeng.api.orientation.IOrientationStrategy;
import appeng.api.orientation.OrientationStrategies;
import appeng.block.storage.IOPortBlock;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class SpacetimeIOPortBlock extends IOPortBlock {
    @Override public IOrientationStrategy getOrientationStrategy(){return OrientationStrategies.horizontalFacing();}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.getBlockEntity(pos) instanceof SpacetimeIOPortBlockEntity be){
            if(!level.isClientSide())MenuOpener.open(SpacetimeIOPortRegistration.MENU.get(),player,MenuLocators.forBlockEntity(be));
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useWithoutItem(state,level,pos,player,hit);
    }
}
