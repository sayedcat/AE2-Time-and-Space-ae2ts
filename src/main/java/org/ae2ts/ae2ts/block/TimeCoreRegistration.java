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

public final class TimeCoreRegistration {
    public record Entry(DeferredBlock<? extends Block> block, DeferredItem<BlockItem> item) {}
    public static final Entry STABILITY = core("time_stability_core");
    public static final Entry REVERSAL = core("time_reversal_core");
    public static final Entry COMPUTATION = core("time_computation_core");
    public static final Entry EULER = core("euler_supercomputing_cube");
    public static final List<Entry> ALL = List.of(STABILITY, REVERSAL, COMPUTATION, EULER);

    private static Entry core(String id) {
        var block = Ae2ts.BLOCKS.register(id, () -> new TimeRearCoreBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                .sound(SoundType.METAL).requiresCorrectToolForDrops()));
        return new Entry(block, Ae2ts.ITEMS.registerSimpleBlockItem(block));
    }

    public static void register() {
    }
    private TimeCoreRegistration() {}
}
