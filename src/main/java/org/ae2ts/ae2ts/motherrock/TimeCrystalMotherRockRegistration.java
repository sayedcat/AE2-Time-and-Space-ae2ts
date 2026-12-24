package org.ae2ts.ae2ts.motherrock;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class TimeCrystalMotherRockRegistration {
    public static final DeferredBlock<Block> ENTROPY_REDUCED_DAMAGED = block("entropy_reduced_damaged_time_crystal_mother_rock");
    public static final DeferredItem<BlockItem> ENTROPY_REDUCED_DAMAGED_ITEM =
            Ae2ts.ITEMS.registerSimpleBlockItem(ENTROPY_REDUCED_DAMAGED);
    public static final DeferredBlock<Block> ENTROPY_REDUCED_CRACKED = block("entropy_reduced_cracked_time_crystal_mother_rock");
    public static final DeferredItem<BlockItem> ENTROPY_REDUCED_CRACKED_ITEM =
            Ae2ts.ITEMS.registerSimpleBlockItem(ENTROPY_REDUCED_CRACKED);
    public static final DeferredBlock<Block> ENTROPY_REDUCED_FLAWED = block("entropy_reduced_flawed_time_crystal_mother_rock");
    public static final DeferredItem<BlockItem> ENTROPY_REDUCED_FLAWED_ITEM =
            Ae2ts.ITEMS.registerSimpleBlockItem(ENTROPY_REDUCED_FLAWED);
    public static final DeferredBlock<Block> ENTROPY_INCREASED_FLAWLESS = block("entropy_increased_flawless_time_crystal_mother_rock");
    public static final DeferredItem<BlockItem> ENTROPY_INCREASED_FLAWLESS_ITEM =
            Ae2ts.ITEMS.registerSimpleBlockItem(ENTROPY_INCREASED_FLAWLESS);

    private static DeferredBlock<Block> block(String id) {
        return Ae2ts.BLOCKS.register(id, () -> new TimeCrystalMotherRockBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                .sound(SoundType.AMETHYST).requiresCorrectToolForDrops()
                .randomTicks().pushReaction(PushReaction.DESTROY)));
    }

    public static void register() {
    }

    private TimeCrystalMotherRockRegistration() {}
}
