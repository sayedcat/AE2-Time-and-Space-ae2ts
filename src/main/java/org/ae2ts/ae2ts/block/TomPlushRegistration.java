package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class TomPlushRegistration {
    public static final DeferredBlock<TomPlushBlock> BLOCK=Ae2ts.BLOCKS.register("tom_plush",
            ()->new TomPlushBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .strength(.3F).sound(SoundType.WOOL).noOcclusion().noCollission()));
    public static final DeferredItem<BlockItem> ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);
    public static void register(){}
    private TomPlushRegistration(){}
}
