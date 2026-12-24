package org.ae2ts.ae2ts.crystal;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class LuxCrystalGrowthRegistration {
    public record Entry(DeferredBlock<AmethystClusterBlock> block, DeferredItem<BlockItem> item) {}

    public static final Entry BUD = stage("lux_crystal_bud", 5, 4, SoundType.SMALL_AMETHYST_BUD);
    public static final Entry SEEDLING = stage("sunlight_collecting_lux_crystal_seedling", 7, 3, SoundType.MEDIUM_AMETHYST_BUD);
    public static final Entry PLANT = stage("lustrous_lux_crystal_plant", 9, 2, SoundType.LARGE_AMETHYST_BUD);
    public static final Entry CLUSTER = stage("lux_crystal_cluster", 14, 1, SoundType.AMETHYST_CLUSTER);
    public static final List<Entry> ALL = List.of(BUD, SEEDLING, PLANT, CLUSTER);

    private static Entry stage(String id, int height, int inset, SoundType sound) {
        var block = Ae2ts.BLOCKS.register(id, () -> new AmethystClusterBlock(height, inset,
                BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F)
                        .noOcclusion().sound(sound).requiresCorrectToolForDrops()
                        .pushReaction(PushReaction.DESTROY)));
        return new Entry(block, Ae2ts.ITEMS.registerSimpleBlockItem(block));
    }

    public static void register() {
    }

    private LuxCrystalGrowthRegistration() {}
}
