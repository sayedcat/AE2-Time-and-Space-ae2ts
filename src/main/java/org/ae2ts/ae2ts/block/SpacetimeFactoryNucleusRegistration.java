package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpacetimeFactoryNucleusRegistration {
    public static final String ID = "spacetime_factory_nucleus";
    public static final DeferredBlock<SpacetimeFactoryNucleusBlock> BLOCK = Ae2ts.BLOCKS.register(ID,
            () -> new SpacetimeFactoryNucleusBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                    .strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);

    public static void register() {
    }

    private SpacetimeFactoryNucleusRegistration() {}
}
