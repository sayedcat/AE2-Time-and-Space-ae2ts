package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class DomeAssemblyUnitRegistration {
    public static final String ID="dome_assembly_unit";
    public static final DeferredBlock<Block> BLOCK=Ae2ts.BLOCKS.registerSimpleBlock(ID,
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.0F,6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);
    public static void register(){}
    private DomeAssemblyUnitRegistration(){}
}
