package org.ae2ts.ae2ts.block;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class AeUnitRegistration {
    public record Entry(DeferredBlock<AeUnitBlock> block, DeferredItem<BlockItem> item) {}

    public static final Entry SPACETIME_PATTERN = unit("spacetime_pattern_unit");
    public static final Entry ZHONGTIAN_ASSEMBLY = unit("zhongtian_assembly_unit");
    public static final Entry INSTANT_EXECUTION = unit("instant_execution_unit");
    public static final List<Entry> ALL = List.of(
            SPACETIME_PATTERN, ZHONGTIAN_ASSEMBLY, INSTANT_EXECUTION);

    private static Entry unit(String id) {
        var block = Ae2ts.BLOCKS.register(id, () -> {
            var properties=BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.5F,8.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops();
            return id.equals("spacetime_pattern_unit")?new org.ae2ts.ae2ts.spatial.SpatialPatternBlock(properties):new AeUnitBlock(properties);
        });
        return new Entry(block, Ae2ts.ITEMS.registerSimpleBlockItem(block));
    }

    public static void register() {
    }

    private AeUnitRegistration() {}
}
