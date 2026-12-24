package org.ae2ts.ae2ts.block;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class PolishedCrystalRegistration {
    public record Entry(DeferredBlock<? extends Block> block, DeferredItem<BlockItem> item) {}

    public static final Entry TIME_BLOCK = solid("polished_time_crystal_block", MapColor.QUARTZ, false);
    public static final Entry LUX_BLOCK = solid("polished_lux_crystal_block", MapColor.SAND, false);
    public static final Entry SPATIAL_BLOCK = solid("polished_spatial_crystal_block", MapColor.COLOR_PURPLE, false);
    public static final Entry TIME_PILLAR = solid("polished_time_crystal_pillar", MapColor.QUARTZ, true);
    public static final Entry LUX_PILLAR = solid("polished_lux_crystal_pillar", MapColor.SAND, true);
    public static final DeferredBlock<TransparentBlock> GLASS_BLOCK = Ae2ts.BLOCKS.register("shimmering_glass",
            () -> new TransparentBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE).strength(0.3F).sound(SoundType.GLASS)
                    .noOcclusion().isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).requiresCorrectToolForDrops()));
    public static final Entry GLASS = new Entry(GLASS_BLOCK, Ae2ts.ITEMS.registerSimpleBlockItem(GLASS_BLOCK));
    public static final List<Entry> ALL = List.of(TIME_BLOCK, LUX_BLOCK, SPATIAL_BLOCK, TIME_PILLAR, LUX_PILLAR, GLASS);

    private static Entry solid(String id, MapColor color, boolean pillar) {
        var block = Ae2ts.BLOCKS.register(id, () -> {
            var properties = BlockBehaviour.Properties.of().mapColor(color).strength(3.0F, 6.0F)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops();
            return pillar ? new RotatedPillarBlock(properties) : new Block(properties);
        });
        return new Entry(block, Ae2ts.ITEMS.registerSimpleBlockItem(block));
    }

    public static void register() {
    }

    private PolishedCrystalRegistration() {}
}
