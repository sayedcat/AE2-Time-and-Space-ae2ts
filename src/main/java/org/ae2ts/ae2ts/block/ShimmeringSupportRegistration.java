package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class ShimmeringSupportRegistration {
    public static final DeferredBlock<ShimmeringSupportBlock> BLOCK = Ae2ts.BLOCKS.register("shimmering_support",
            () -> new ShimmeringSupportBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(5.0F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);

    public static void register() {}
    private ShimmeringSupportRegistration() {}
}
