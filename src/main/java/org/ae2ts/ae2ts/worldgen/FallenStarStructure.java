package org.ae2ts.ae2ts.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public final class FallenStarStructure extends Structure {
    public static final MapCodec<FallenStarStructure> CODEC = simpleCodec(FallenStarStructure::new);

    public FallenStarStructure(StructureSettings settings) { super(settings); }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var random = context.random();
        var variant = FallenStarVariant.values()[random.nextInt(FallenStarVariant.values().length)];
        int minimum = Math.max(FallenStarVariant.MINIMUM_Y, context.heightAccessor().getMinBuildHeight());
        int maximum = variant.maximumOriginY(context.heightAccessor());
        if (maximum < minimum) return Optional.empty();
        int y = minimum + random.nextInt(maximum - minimum + 1);
        var center = new BlockPos(context.chunkPos().getMiddleBlockX(), y, context.chunkPos().getMiddleBlockZ());
        var rotation = Rotation.getRandom(random);
        int roll = random.nextInt(100);
        var offset = variant.cavityCenter().rotate(rotation);
        var origin = center.offset(-offset.getX(), 0, -offset.getZ());
        return Optional.of(new GenerationStub(center.above(variant.cavityCenter().getY()),
                pieces -> pieces.addPiece(new FallenStarPiece(context.structureTemplateManager(),
                        variant, origin, rotation, roll))));
    }

    @Override
    public StructureType<?> type() { return FallenStarWorldgen.TYPE.get(); }
}
