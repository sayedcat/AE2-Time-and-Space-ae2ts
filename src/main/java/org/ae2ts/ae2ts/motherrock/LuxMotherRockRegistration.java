package org.ae2ts.ae2ts.motherrock;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class LuxMotherRockRegistration {
    public record Entry(DeferredBlock<Block> block, DeferredItem<BlockItem> item) {}

    public static final Entry SPARKLING = rock("sparkling_lux_mother_rock");
    public static final Entry FADED = rock("faded_lux_mother_rock");
    public static final Entry LUSTRELESS = rock("lustreless_lux_mother_rock");
    public static final Entry FULLY_DIM = rock("fully_dim_lux_mother_rock");
    public static final List<Entry> ALL = List.of(SPARKLING, FADED, LUSTRELESS, FULLY_DIM);

    private static Entry rock(String id) {
        DeferredBlock<Block> block = Ae2ts.BLOCKS.register(id, () -> new LuxMotherRockBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                .sound(SoundType.AMETHYST).requiresCorrectToolForDrops().randomTicks()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
        return new Entry(block, Ae2ts.ITEMS.registerSimpleBlockItem(block));
    }

    public static void register() {
    }

    private LuxMotherRockRegistration() {}
}
