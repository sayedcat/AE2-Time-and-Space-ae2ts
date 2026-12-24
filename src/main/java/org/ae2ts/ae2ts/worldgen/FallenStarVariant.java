package org.ae2ts.ae2ts.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelHeightAccessor;
import org.ae2ts.ae2ts.Ae2ts;

public enum FallenStarVariant {
    SMALL("small", new BlockPos(3, 3, 4), 6),
    MEDIUM("medium", new BlockPos(5, 5, 6), 11),
    LARGE("large", new BlockPos(8, 9, 10), 18);

    public static final int MINIMUM_Y = 240;
    public static final int HEAD_MAXIMUM_Y = 300;
    private final ResourceLocation template;
    private final BlockPos cavityCenter;
    private final int headMaximumY;

    FallenStarVariant(String name, BlockPos cavityCenter, int headMaximumY) {
        this.template = ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "fallen_star/" + name);
        this.cavityCenter = cavityCenter;
        this.headMaximumY = headMaximumY;
    }

    public ResourceLocation template() { return template; }
    public BlockPos cavityCenter() { return cavityCenter; }
    public int headMaximumY() { return headMaximumY; }

    public int maximumOriginY(LevelHeightAccessor level) {
        return Math.min(HEAD_MAXIMUM_Y, level.getMaxBuildHeight() - 1) - headMaximumY;
    }
}
