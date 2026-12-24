package org.ae2ts.ae2ts.crystal;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpatialCrystalRegistration {
    public static final DeferredItem<Item> CRYSTAL = Ae2ts.ITEMS.registerSimpleItem("spatial_crystal");
    public static final DeferredBlock<Block> CRYSTAL_BLOCK = Ae2ts.BLOCKS.registerSimpleBlock(
            "spatial_crystal_block", BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> CRYSTAL_BLOCK_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(CRYSTAL_BLOCK);
    public static final DeferredItem<Item> TIME_DUST = Ae2ts.ITEMS.registerSimpleItem("time_crystal_dust");
    public static final DeferredItem<Item> LUX_DUST = Ae2ts.ITEMS.registerSimpleItem("lux_crystal_dust");
    public static final DeferredItem<Item> SPATIAL_DUST = Ae2ts.ITEMS.registerSimpleItem("spatial_crystal_dust");

    public static final DeferredBlock<Block> MOTHER_ROCK = Ae2ts.BLOCKS.register(
            "flawless_spatial_crystal_mother_rock", () -> new SpatialMotherRockBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops().randomTicks()));
    public static final DeferredItem<BlockItem> MOTHER_ROCK_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(MOTHER_ROCK);
    public static final DeferredBlock<AmethystClusterBlock> BUD = stage("spatial_crystal_bud",5,4,SoundType.SMALL_AMETHYST_BUD);
    public static final DeferredItem<BlockItem> BUD_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(BUD);
    public static final DeferredBlock<AmethystClusterBlock> SEEDLING = stage("spatial_crystal_seedling",7,3,SoundType.MEDIUM_AMETHYST_BUD);
    public static final DeferredItem<BlockItem> SEEDLING_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(SEEDLING);
    public static final DeferredBlock<AmethystClusterBlock> PLANT = stage("spatial_crystal_plant",9,2,SoundType.LARGE_AMETHYST_BUD);
    public static final DeferredItem<BlockItem> PLANT_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(PLANT);
    public static final DeferredBlock<AmethystClusterBlock> CLUSTER = Ae2ts.BLOCKS.register("spatial_crystal_cluster",
            () -> new AmethystClusterBlock(14, 1, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(1.5F).noOcclusion()
                    .sound(SoundType.AMETHYST_CLUSTER).requiresCorrectToolForDrops()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> CLUSTER_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(CLUSTER);

    public static final List<DeferredItem<? extends Item>> ALL_ITEMS = List.of(
            CRYSTAL, CRYSTAL_BLOCK_ITEM, MOTHER_ROCK_ITEM, BUD_ITEM, SEEDLING_ITEM, PLANT_ITEM, CLUSTER_ITEM, TIME_DUST, LUX_DUST, SPATIAL_DUST);

    private static DeferredBlock<AmethystClusterBlock> stage(String id,int height,int inset,SoundType sound) {
        return Ae2ts.BLOCKS.register(id,()->new AmethystClusterBlock(height,inset,
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5F).noOcclusion()
                        .sound(sound).requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));
    }

    public static void register() {
    }

    private SpatialCrystalRegistration() {}
}
