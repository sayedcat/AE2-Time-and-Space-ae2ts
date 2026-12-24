package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class GeometricDeconstructionCubeRegistration {
    public static final String ID = "geometric_deconstruction_dimension_cube";
    public static final DeferredBlock<org.ae2ts.ae2ts.hollow.HollowBlock> BLOCK = Ae2ts.BLOCKS.register(ID,()->new org.ae2ts.ae2ts.hollow.HollowBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.0F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);

    public static void register() {
    }

    private GeometricDeconstructionCubeRegistration() {}
}
