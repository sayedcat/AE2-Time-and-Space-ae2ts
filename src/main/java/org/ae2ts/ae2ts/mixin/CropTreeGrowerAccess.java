package org.ae2ts.ae2ts.mixin;

import java.util.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.block.grower.TreeGrower;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TreeGrower.class)
public interface CropTreeGrowerAccess {
    @Accessor("tree") Optional<ResourceKey<ConfiguredFeature<?,?>>> ae2ts$tree();
    @Accessor("secondaryTree") Optional<ResourceKey<ConfiguredFeature<?,?>>> ae2ts$secondaryTree();
    @Accessor("megaTree") Optional<ResourceKey<ConfiguredFeature<?,?>>> ae2ts$megaTree();
    @Accessor("secondaryMegaTree") Optional<ResourceKey<ConfiguredFeature<?,?>>> ae2ts$secondaryMegaTree();
    @Accessor("flowers") Optional<ResourceKey<ConfiguredFeature<?,?>>> ae2ts$flowers();
    @Accessor("secondaryFlowers") Optional<ResourceKey<ConfiguredFeature<?,?>>> ae2ts$secondaryFlowers();
}
