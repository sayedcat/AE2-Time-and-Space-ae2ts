package org.ae2ts.ae2ts.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration;

public final class FallenStarPiece extends TemplateStructurePiece {
    private final FallenStarVariant variant;
    private final int motherRoll;

    public FallenStarPiece(StructureTemplateManager manager, FallenStarVariant variant,
                           BlockPos origin, Rotation rotation, int motherRoll) {
        super(FallenStarWorldgen.PIECE.get(), 0, manager, variant.template(),
                variant.template().toString(), settings(rotation), origin);
        this.variant = variant;
        this.motherRoll = motherRoll;
    }

    public FallenStarPiece(StructureTemplateManager manager, CompoundTag tag) {
        super(FallenStarWorldgen.PIECE.get(), tag, manager,
                ignored -> settings(Rotation.valueOf(tag.getString("Rotation"))));
        this.variant = FallenStarVariant.valueOf(tag.getString("Variant"));
        this.motherRoll = tag.getInt("MotherRoll");
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING).setKnownShape(true);
    }

    public static BlockState motherRock(int roll) {
        if (roll < 0 || roll >= 100) throw new IllegalArgumentException("Mother rock roll must be in [0, 100)");
        return org.ae2ts.ae2ts.block.AntiEntropyBlockRegistration.BLOCK.get().defaultBlockState();
    }

    public BlockPos cavityCenter() {
        return templatePosition.offset(StructureTemplate.calculateRelativePosition(placeSettings, variant.cavityCenter()));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rotation", getRotation().name());
        tag.putString("Variant", variant.name());
        tag.putInt("MotherRoll", motherRoll);
    }

    public void placeClipped(ServerLevelAccessor level, RandomSource random, BoundingBox chunkBounds) {
        int minY = Math.max(FallenStarVariant.MINIMUM_Y,
                Math.max(level.getMinBuildHeight(), chunkBounds.minY()));
        int maxY = Math.min(level.getMaxBuildHeight() - 1, chunkBounds.maxY());
        if (maxY < minY) return;
        var clip = new BoundingBox(chunkBounds.minX(), minY, chunkBounds.minZ(),
                chunkBounds.maxX(), maxY, chunkBounds.maxZ());
        var placement = placeSettings.copy().setBoundingBox(clip);
        template.placeInWorld(level, templatePosition, templatePosition, placement, random, 2);
        var center = cavityCenter();
        if (clip.isInside(center)) level.setBlock(center, motherRock(motherRoll), 2);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox bounds, ChunkPos chunk, BlockPos pivot) {
        placeClipped(level, random, bounds);
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
                                     RandomSource random, BoundingBox bounds) {}
}
