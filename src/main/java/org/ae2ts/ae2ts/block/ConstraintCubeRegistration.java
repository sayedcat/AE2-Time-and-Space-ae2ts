package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class ConstraintCubeRegistration {
    public static final DeferredBlock<Block> TIME = Ae2ts.BLOCKS.registerSimpleBlock("time_constraint_cube",
            properties(MapColor.SNOW));
    public static final DeferredBlock<Block> SPACE = Ae2ts.BLOCKS.registerSimpleBlock("space_constraint_cube",
            properties(MapColor.SNOW));
    public static final DeferredBlock<Block> SPACETIME = Ae2ts.BLOCKS.registerSimpleBlock("spacetime_constraint_cube",
            properties(MapColor.COLOR_BLACK));
    public static final DeferredItem<BlockItem> TIME_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(TIME);
    public static final DeferredItem<BlockItem> SPACE_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(SPACE);
    public static final DeferredItem<BlockItem> SPACETIME_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(SPACETIME);

    private static BlockBehaviour.Properties properties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3.0F, 6.0F)
                .sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static void register() {
    }

    private ConstraintCubeRegistration() {}
}
