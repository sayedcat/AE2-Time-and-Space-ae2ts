package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class FieldFoundationRegistration {
    public static final DeferredBlock<Block> FIELD_SHELL = Ae2ts.BLOCKS.registerSimpleBlock("field_shell",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> BLACK_HOLE_NUCLEON = Ae2ts.BLOCKS.registerSimpleBlock("black_hole_nucleon",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> FIELD_SHELL_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(FIELD_SHELL);
    public static final DeferredItem<BlockItem> BLACK_HOLE_NUCLEON_ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(BLACK_HOLE_NUCLEON);

    public static void register() {
    }

    private FieldFoundationRegistration() {}
}
