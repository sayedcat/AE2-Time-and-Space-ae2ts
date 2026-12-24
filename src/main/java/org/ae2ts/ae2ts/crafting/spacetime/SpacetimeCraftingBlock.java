package org.ae2ts.ae2ts.crafting.spacetime;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.blockentity.crafting.CraftingBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;

public final class SpacetimeCraftingBlock extends AbstractCraftingUnitBlock<CraftingBlockEntity> {
    public SpacetimeCraftingBlock() {
        super(metalProps().requiresCorrectToolForDrops(), SpacetimeCraftingUnitType.INSTANCE);
    }
    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            List<Component> lines, TooltipFlag flags) {
        super.appendHoverText(stack,context,lines,flags);
        lines.add(Component.translatable("tooltip.ae2ts.spacetime_cpu_storage",Long.toString(Long.MAX_VALUE)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.ae2ts.spacetime_cpu_parallel",Integer.toString(Integer.MAX_VALUE)).withStyle(ChatFormatting.GRAY));
    }
}
