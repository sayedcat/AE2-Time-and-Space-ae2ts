package org.ae2ts.ae2ts.block;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class TimeUnitRegistration {
    public record Entry(DeferredBlock<? extends Block> block, DeferredItem<BlockItem> item) {}
    public static final Entry MEMORY = core("time_memory_unit");
    public static final Entry PARALLEL = core("time_parallel_unit");
    public static final Entry ENTROPY_REDUCTION = core("time_entropy_reduction_unit");
    public static final List<Entry> ALL = List.of(MEMORY, PARALLEL, ENTROPY_REDUCTION);

    private static Entry core(String id) {
        var block = Ae2ts.BLOCKS.registerSimpleBlock(id, BlockBehaviour.Properties.of()
                .mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                .sound(SoundType.METAL).requiresCorrectToolForDrops());
        return new Entry(block, Ae2ts.ITEMS.registerSimpleBlockItem(block));
    }

    public static void register() {
    }
    private TimeUnitRegistration() {}
}
