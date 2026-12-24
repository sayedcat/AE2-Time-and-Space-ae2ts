package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SaplingBlock.class)
public interface CropSaplingAccess {
    @Accessor("treeGrower") TreeGrower ae2ts$treeGrower();
}
