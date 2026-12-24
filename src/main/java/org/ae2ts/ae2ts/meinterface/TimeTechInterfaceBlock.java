package org.ae2ts.ae2ts.meinterface;

import appeng.block.misc.InterfaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class TimeTechInterfaceBlock extends InterfaceBlock {
    @Override public BlockState playerWillDestroy(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
            BlockState state, net.minecraft.world.entity.player.Player player) {
        if (!level.isClientSide() && player.isCreative()
                && level.getBlockEntity(pos) instanceof TimeTechInterfaceBlockEntity host) host.clearContent();
        return super.playerWillDestroy(level, pos, state, player);
    }
    @Override
    public java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
            net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        var drops = new java.util.ArrayList<>(super.getDrops(state, builder));
        var be = builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if (be instanceof TimeTechInterfaceBlockEntity host && host.packReturnsInItem()) {
            // addAdditionalDrops emits the single interface carrying its real buffer.
            // Applies equally to mining, explosion and AE wrench dismantling.
            drops.removeIf(stack -> stack.is(asItem()));
        } else if (be instanceof TimeTechInterfaceBlockEntity host) {
            for (var stack : drops) if (stack.is(asItem()))
                stack.applyComponents(host.exportSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM, null));
        }
        return drops;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        // InterfaceBlock has no properties constructor. Set this before state creation.
        properties.requiresCorrectToolForDrops();
        super.createBlockStateDefinition(builder);
    }
}
