package org.ae2ts.ae2ts;

import appeng.core.definitions.AEBlocks;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration;
import org.ae2ts.ae2ts.worldgen.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FallenStarGameTests {
    private static final ResourceLocation ID = ResourceLocation.parse("ae2ts:fallen_star");

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void templatesProbabilitiesAndHeightLimits(GameTestHelper h) {
        var level = h.getLevel();
        var materials = Set.of(AEBlocks.SKY_STONE_BLOCK.block(), AEBlocks.QUARTZ_BLOCK.block(),
                AEBlocks.FLUIX_BLOCK.block(), Blocks.AIR);
        var manager = level.getStructureManager();
        for (var variant : FallenStarVariant.values()) {
            var template = manager.get(variant.template()).orElseThrow();
            h.assertTrue(template.getSize().getX() > 30, "Approved long tail must be loaded");
            var nbt = template.save(new net.minecraft.nbt.CompoundTag());
            var palette = nbt.getList("palette", 10);
            var blocks = nbt.getList("blocks", 10);
            var air = new HashSet<BlockPos>();
            for (int i = 0; i < blocks.size(); i++) {
                var block = blocks.getCompound(i);
                var pos = block.getList("pos", 3);
                var point = new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2));
                if (palette.getCompound(block.getInt("state")).getString("Name").equals("minecraft:air")) air.add(point);
            }
            h.assertTrue(air.size() == 27, "Exactly 3x3x3 cavity in " + variant);
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                h.assertTrue(air.contains(variant.cavityCenter().offset(x,y,z)), "Cavity must be centered");
            }
            for (int i = 0; i < palette.size(); i++) {
                var name = ResourceLocation.parse(palette.getCompound(i).getString("Name"));
                h.assertTrue(materials.contains(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(name)), "Only approved materials");
            }
            h.assertTrue(variant.maximumOriginY(level) + variant.headMaximumY() == 300, "Head ceiling must be Y300");
            var lowCeiling = LevelHeightAccessor.create(0, 256);
            h.assertTrue(variant.maximumOriginY(lowCeiling) + variant.headMaximumY() == 255, "Head respects shorter dimension");
        }
        var counts = new HashMap<BlockState,Integer>();
        for (int roll = 0; roll < 100; roll++) counts.merge(FallenStarPiece.motherRock(roll), 1, Integer::sum);
        h.assertTrue(counts.size()==1&&counts.get(org.ae2ts.ae2ts.block.AntiEntropyBlockRegistration.BLOCK.get().defaultBlockState())==100,"All rolls now place anti-entropy core");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rotatedChunkPlacementClipsTailAndSurvivesReload(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getStructureManager();
        var serialization = StructurePieceSerializationContext.fromLevel(level);
        int clipped = 0;
        for (var variant : FallenStarVariant.values()) for (var rotation : Rotation.values()) {
            var base = h.absolutePos(new BlockPos(12 + variant.ordinal()*150,0,12 + rotation.ordinal()*150));
            var origin = new BlockPos(base.getX(), variant.maximumOriginY(level), base.getZ());
            var piece = new FallenStarPiece(manager, variant, origin, rotation, 50 + rotation.ordinal());
            var loaded = (FallenStarPiece) FallenStarWorldgen.PIECE.get().load(serialization, piece.createTag(serialization));
            h.assertTrue(piece.cavityCenter().equals(loaded.cavityCenter()), "Cavity position persists");
            h.assertTrue(loaded.getRotation() == rotation, "Rotation persists");
            var center = loaded.cavityCenter();
            for (int x=-1;x<=1;x++) for (int y=-1;y<=1;y++) for (int z=-1;z<=1;z++) {
                level.setBlock(center.offset(x,y,z), Blocks.STONE.defaultBlockState(), 2);
            }
            var bounds=loaded.getBoundingBox();
            var first=new ChunkPos(Math.floorDiv(bounds.minX(),16),Math.floorDiv(bounds.minZ(),16));
            var last=new ChunkPos(Math.floorDiv(bounds.maxX(),16),Math.floorDiv(bounds.maxZ(),16));
            // Deliberately place chunks in reverse order; reload occurs before any placement.
            for(int cx=last.x;cx>=first.x;cx--) for(int cz=last.z;cz>=first.z;cz--) {
                var chunk=new ChunkPos(cx,cz);
                loaded.placeClipped(level,RandomSource.create(1),new BoundingBox(chunk.getMinBlockX(),-64,
                        chunk.getMinBlockZ(),chunk.getMaxBlockX(),340,chunk.getMaxBlockZ()));
            }
            var settings=new StructurePlaceSettings().setRotation(rotation);
            var template=manager.get(variant.template()).orElseThrow();
            for(var block:template.filterBlocks(origin,settings,Blocks.AIR)) {
                h.assertTrue(block.pos().equals(center) ? level.getBlockState(block.pos()).equals(FallenStarPiece.motherRock(50+rotation.ordinal()))
                        : level.getBlockState(block.pos()).isAir(), "Center mother rock and 26 air spaces must survive chunk splits");
            }
            for(var material:Set.of(AEBlocks.SKY_STONE_BLOCK.block(),AEBlocks.QUARTZ_BLOCK.block(),AEBlocks.FLUIX_BLOCK.block())) {
                for(var block:template.filterBlocks(origin,settings,material)) {
                    if(block.pos().getY()>=level.getMaxBuildHeight()) { clipped++; continue; }
                    h.assertTrue(block.pos().getY()>=240 && level.getBlockState(block.pos()).equals(block.state()),
                            "Every in-range fragment must survive chunk placement: "+block.pos());
                }
            }
        }
        h.assertTrue(clipped>0,"High tail test must exercise real clipping at Y320");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fiftyChunkRegionsAlwaysAttemptGeneration(GameTestHelper h) {
        var level=h.getLevel();
        var sets=level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        var set=sets.getOptional(ID).orElseThrow();
        h.assertTrue(set.structures().size()==1 && set.structures().getFirst().structure().value() instanceof FallenStarStructure,
                "Structure data must register fallen star");
        var placement=(RandomSpreadStructurePlacement)set.placement();
        h.assertTrue(placement.spacing()==50 && placement.separation()==0,"Exactly one candidate per 50x50 chunk region");
        int attempts=0;
        for(int x=-20;x<20;x++) for(int z=-20;z<20;z++) {
            var candidate=placement.getPotentialStructureChunk(1234567L,x*50,z*50);
            h.assertTrue(FallenStarRegions.regionCoordinate(candidate.x)==x && FallenStarRegions.regionCoordinate(candidate.z)==z,
                    "Negative-coordinate regions must be disjoint");
            if(placement.applyAdditionalChunkRestrictions(candidate.x,candidate.z,1234567L))attempts++;
        }
        h.assertTrue(attempts==1600,"All 1600 positive and negative regions must pass frequency gate: "+attempts);
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void actualAeStartsDoNotExcludeFallenStars(GameTestHelper h) {
        var level=h.getLevel();
        var access=level.registryAccess();
        var generator=(NoiseBasedChunkGenerator)access.registryOrThrow(Registries.WORLD_PRESET)
                .getHolderOrThrow(WorldPresets.NORMAL).value().overworld().orElseThrow().generator();
        long seed=1762941L;
        var randomState=RandomState.create(generator.generatorSettings().value(),access.lookupOrThrow(Registries.NOISE),seed);
        var meteor=access.registryOrThrow(Registries.STRUCTURE).getOptional(ResourceLocation.parse("ae2:meteorite")).orElseThrow();
        var star=(FallenStarStructure)access.registryOrThrow(Registries.STRUCTURE).getOptional(ID).orElseThrow();
        var sets=access.registryOrThrow(Registries.STRUCTURE_SET);
        var state=generator.createState(sets.asLookup(),randomState,seed);
        var aePlacement=(RandomSpreadStructurePlacement)sets.getOptional(ResourceLocation.parse("ae2:meteorite")).orElseThrow().placement();
        var starPlacement=(RandomSpreadStructurePlacement)sets.getOptional(ID).orElseThrow().placement();
        int occupiedRegions=0;
        for(int region=-8;region<8;region++) {
            int minX=region*50, minZ=-50;
            boolean occupied=false;
            for(int x=Math.floorDiv(minX,aePlacement.spacing());x<=Math.floorDiv(minX+49,aePlacement.spacing());x++) {
                for(int z=Math.floorDiv(minZ,aePlacement.spacing());z<=Math.floorDiv(minZ+49,aePlacement.spacing());z++) {
                    var candidate=aePlacement.getPotentialStructureChunk(seed,x*aePlacement.spacing(),z*aePlacement.spacing());
                    if(candidate.x<minX || candidate.x>minX+49 || candidate.z<minZ || candidate.z>minZ+49)continue;
                    if(!aePlacement.isStructureChunk(state,candidate.x,candidate.z))continue;
                    var probe=new Structure.GenerationContext(access,generator,generator.getBiomeSource(),randomState,
                            level.getStructureManager(),seed,candidate,level,meteor.biomes()::contains);
                    if(meteor.findValidGenerationPoint(probe).isPresent())occupied=true;
                }
            }
            var candidate=starPlacement.getPotentialStructureChunk(seed,minX,minZ);
            h.assertTrue(starPlacement.isStructureChunk(state,candidate.x,candidate.z),"Every regional candidate passes native placement");
            var probe=new Structure.GenerationContext(access,generator,generator.getBiomeSource(),randomState,
                    level.getStructureManager(),seed,candidate,level,star.biomes()::contains);
            var stub=star.findValidGenerationPoint(probe);
            h.assertTrue(stub.isPresent(),"Fallen star must generate regardless of AE meteorites in region "+region);
            h.assertTrue(stub.orElseThrow().getPiecesBuilder().build().pieces().size()==1,"Exactly one fallen star per attempt");
            if(occupied)occupiedRegions++;
        }
        h.assertTrue(occupiedRegions>=4,"Regression must exercise several real AE-occupied regions: "+occupiedRegions);
        var lowCeiling=LevelHeightAccessor.create(0,128);
        var shortProbe=new Structure.GenerationContext(access,generator,generator.getBiomeSource(),randomState,
                level.getStructureManager(),seed,new ChunkPos(0,0),lowCeiling,star.biomes()::contains);
        h.assertTrue(star.findGenerationPoint(shortProbe).isEmpty(),"Height safety still rejects worlds without room");
        h.succeed();
    }
}
