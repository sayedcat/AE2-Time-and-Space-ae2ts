package org.ae2ts.ae2ts.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

public final class FallenStarWorldgen {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Ae2ts.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<FallenStarStructure>> TYPE =
            TYPES.register("fallen_star", () -> () -> FallenStarStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register("fallen_star", () -> (StructurePieceType.StructureTemplateType) FallenStarPiece::new);

    public static final DeferredHolder<StructureType<?>, StructureType<EdenStructure>> EDEN =
            TYPES.register("eden", () -> () -> EdenStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> EDEN_PIECE =
            PIECES.register("eden", () -> EdenPiece::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private FallenStarWorldgen() {}
}
