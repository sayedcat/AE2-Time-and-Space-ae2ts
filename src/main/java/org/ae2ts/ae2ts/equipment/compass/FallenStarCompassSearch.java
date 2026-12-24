package org.ae2ts.ae2ts.equipment.compass;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.nbt.visitors.CollectToTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.ae2ts.ae2ts.worldgen.*;

/** Bounded, incremental seed probes and asynchronous region reads. Never loads or generates remote chunks. */
public final class FallenStarCompassSearch {
    private static long revision;
    public static void invalidate(){revision++;}
    private final ServerLevel level;
    private final BlockPos origin;
    private final List<ChunkPos> candidates=new ArrayList<>();
    private int cursor;
    private BlockPos target;
    private double distance=Double.MAX_VALUE;
    private CompletableFuture<CompoundTag> reading;
    private ChunkPos readingChunk;
    private BlockPos checking;
    private long seenRevision=revision;
    private long started;
    public FallenStarCompassSearch(ServerLevel level,BlockPos origin){
        this.level=level;this.origin=origin.immutable();this.started=level.getGameTime();
        var sets=level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        var set=sets.getOptional(ResourceLocation.parse("ae2ts:fallen_star"));
        if(set.isEmpty()||!(set.get().placement() instanceof RandomSpreadStructurePlacement spread))return;
        int spacing=spread.spacing(),rx=Math.floorDiv(origin.getX()>>4,spacing),rz=Math.floorDiv(origin.getZ()>>4,spacing);
        for(int x=-32;x<=32;x++)for(int z=-32;z<=32;z++)candidates.add(spread.getPotentialStructureChunk(level.getSeed(),(rx+x)*spacing,(rz+z)*spacing));
        candidates.sort(Comparator.comparingDouble(this::distance));
    }
    FallenStarCompassSearch(ServerLevel level,BlockPos origin,List<ChunkPos> candidates){this.level=level;this.origin=origin.immutable();this.started=level.getGameTime();this.candidates.addAll(candidates);this.candidates.sort(Comparator.comparingDouble(this::distance));}
    private double distance(ChunkPos c){double x=c.getMiddleBlockX()-origin.getX(),z=c.getMiddleBlockZ()-origin.getZ();return x*x+z*z;}
    private static CompletableFuture<CompoundTag> read(ServerLevel l,ChunkPos c){var collector=new CollectToTag();return l.getChunkSource().chunkScanner().scanChunk(c,collector).thenApply(v->collector.getResult() instanceof CompoundTag t?t:null);}
    public boolean stale(BlockPos position){return (done()&&level.getGameTime()-started>200)||seenRevision!=revision||Math.abs(position.getX()-origin.getX())>8||Math.abs(position.getZ()-origin.getZ())>8;}
    public ServerLevel level(){return level;}
    public BlockPos target(){return target;}
    public boolean done(){return reading==null&&cursor>=candidates.size();}
    public void step(){
        if(reading!=null){if(!reading.isDone())return;CompoundTag tag;try{tag=reading.join();}catch(RuntimeException failed){reading=null;checking=null;return;}reading=null;
            if(checking!=null){var p=checking;checking=null;if(tag==null||!tag.getString("Status").equals("minecraft:full")||diskCore(tag,p))accept(p);else if(tag!=null)FallenStarCompassData.get(level).remove(p);}
            else inspect(readingChunk,tag);
            return;
        }
        if(cursor>=candidates.size())return;
        var chunk=candidates.get(cursor++);
        if(distance(chunk)>distance){cursor=candidates.size();return;}
        var loaded=level.getChunkSource().getChunkNow(chunk.x,chunk.z);
        if(loaded!=null){var structure=structure();var start=loaded.getStartForStructure(structure);if(start!=null&&start.isValid())for(var p:start.getPieces())if(p instanceof FallenStarPiece star)check(star.cavityCenter());return;}
        readingChunk=chunk;reading=read(level,chunk);
    }
    private FallenStarStructure structure(){return (FallenStarStructure)level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.parse("ae2ts:fallen_star"));}
    private void inspect(ChunkPos chunk,CompoundTag tag){
        if(tag!=null){var start=tag.getCompound("structures").getCompound("starts").getCompound("ae2ts:fallen_star");
            if(start.getString("id").equals("INVALID"))return;
            if(!start.isEmpty()){
                var context=net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level);
                var list=start.getList("Children",Tag.TAG_COMPOUND);
                for(int i=0;i<list.size();i++){var piece=list.getCompound(i);if(piece.getString("id").equals("ae2ts:fallen_star")){var p=new FallenStarPiece(context.structureTemplateManager(),piece);check(p.cavityCenter());return;}}
            }
            // A fully generated chunk without this start cannot contain a new natural star.
            if(tag.getString("Status").equals("minecraft:full"))return;
        }
        var star=structure();if(star==null)return;var generator=level.getChunkSource().getGenerator();
        var context=new Structure.GenerationContext(level.registryAccess(),generator,generator.getBiomeSource(),level.getChunkSource().randomState(),level.getStructureManager(),level.getSeed(),chunk,level,star.biomes()::contains);
        var stub=star.findValidGenerationPoint(context);if(stub.isEmpty())return;
        for(var p:stub.get().getPiecesBuilder().build().pieces())if(p instanceof FallenStarPiece piece){check(piece.cavityCenter());return;}
    }
    private void check(BlockPos p){
        var data=FallenStarCompassData.get(level);if(data.removed(p))return;data.remember(p);
        var loaded=level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
        if(loaded!=null){if(FallenStarCompassData.isCore(loaded.getBlockState(p)))accept(p);else data.remove(p);return;}
        checking=p;reading=read(level,new ChunkPos(p));
    }
    private void accept(BlockPos p){if(FallenStarCompassData.get(level).removed(p))return;double x=p.getX()-origin.getX(),z=p.getZ()-origin.getZ(),d=x*x+z*z;if(d<distance){distance=d;target=p.immutable();}}
    static boolean diskCore(CompoundTag tag,BlockPos p){
        var sections=tag.getList("sections",Tag.TAG_COMPOUND);
        for(int i=0;i<sections.size();i++){var s=sections.getCompound(i);if(s.getByte("Y")!=p.getY()>>4)continue;var states=s.getCompound("block_states");var palette=states.getList("palette",Tag.TAG_COMPOUND);if(palette.isEmpty())return false;
            int n=0;if(palette.size()>1){int bits=Math.max(4,32-Integer.numberOfLeadingZeros(palette.size()-1));var values=states.getLongArray("data");int index=((p.getY()&15)<<8)|((p.getZ()&15)<<4)|(p.getX()&15);int per=64/bits;if(index/per>=values.length)return false;n=(int)(values[index/per]>>>((index%per)*bits)&((1L<<bits)-1));}
            if(n>=palette.size())return false;String name=palette.getCompound(n).getString("Name");return name.equals("ae2ts:anti_entropy_block")||name.equals("ae2ts:entropy_reduced_damaged_time_crystal_mother_rock")||name.equals("ae2ts:entropy_reduced_cracked_time_crystal_mother_rock")||name.equals("ae2ts:entropy_reduced_flawed_time_crystal_mother_rock");
        }return false;
    }
}
