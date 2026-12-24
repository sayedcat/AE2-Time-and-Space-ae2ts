package org.ae2ts.ae2ts.block;
public final class SpacetimeControllerBlock extends appeng.block.networking.ControllerBlock {
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
  if(level.getBlockEntity(pos) instanceof SpacetimeControllerEntity be){if(!level.isClientSide)appeng.menu.MenuOpener.open(SpacetimeControllerRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be));return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);}return net.minecraft.world.InteractionResult.PASS;
 }
}
