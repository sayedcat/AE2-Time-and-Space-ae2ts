package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class LuxCrystalBlockRegistration {
    public static final DeferredBlock<Block> BLOCK = Ae2ts.BLOCKS.registerSimpleBlock("lux_crystal_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(3.0F, 6.0F)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);

    public static void register() {
    }

    private LuxCrystalBlockRegistration() {}
}
