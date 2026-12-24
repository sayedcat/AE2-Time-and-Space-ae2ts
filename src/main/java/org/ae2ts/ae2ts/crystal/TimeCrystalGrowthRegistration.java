package org.ae2ts.ae2ts.crystal;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class TimeCrystalGrowthRegistration {
    public static final DeferredBlock<AmethystClusterBlock> SPORE =
            stage("time_crystal_spore", 5, 4, SoundType.SMALL_AMETHYST_BUD);
    public static final DeferredItem<BlockItem> SPORE_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(SPORE);
    public static final DeferredBlock<AmethystClusterBlock> SPROUT =
            stage("time_crystal_sprout", 7, 3, SoundType.MEDIUM_AMETHYST_BUD);
    public static final DeferredItem<BlockItem> SPROUT_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(SPROUT);
    public static final DeferredBlock<AmethystClusterBlock> PLANT =
            stage("time_crystal_plant", 9, 2, SoundType.LARGE_AMETHYST_BUD);
    public static final DeferredItem<BlockItem> PLANT_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(PLANT);
    public static final DeferredBlock<AmethystClusterBlock> CLUSTER =
            stage("time_crystal_cluster", 14, 1, SoundType.AMETHYST_CLUSTER);
    public static final DeferredItem<BlockItem> CLUSTER_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(CLUSTER);

    private static DeferredBlock<AmethystClusterBlock> stage(String id, int height, int inset, SoundType sound) {
        return Ae2ts.BLOCKS.register(id, () -> new AmethystClusterBlock(height, inset,
                BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F)
                        .noOcclusion().sound(sound).requiresCorrectToolForDrops()
                        .pushReaction(PushReaction.DESTROY)));
    }

    public static void register() {
    }

    private TimeCrystalGrowthRegistration() {}
}
