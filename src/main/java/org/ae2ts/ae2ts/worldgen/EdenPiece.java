package org.ae2ts.ae2ts.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public final class EdenPiece extends StructurePiece {
 private final EdenStructure.Garden garden;
 public EdenPiece(EdenStructure.Garden g,int x,int z){super(FallenStarWorldgen.EDEN_PIECE.get(),0,new BoundingBox(x,g.y()-10,z,x+15,g.y()+149,z+15));garden=g;}
 public EdenPiece(StructurePieceSerializationContext c,CompoundTag t){super(FallenStarWorldgen.EDEN_PIECE.get(),t);garden=new EdenStructure.Garden(t.getInt("EX"),t.getInt("EY"),t.getInt("EZ"),t.getLong("ES"));}
 @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag t){t.putInt("EX",garden.x());t.putInt("EY",garden.y());t.putInt("EZ",garden.z());t.putLong("ES",garden.seed());}
 public void placeClipped(ServerLevelAccessor level,BoundingBox clip){
  if(!level.getLevel().dimension().equals(Level.OVERWORLD))return;
  int ax=Math.max(boundingBox.minX(),clip.minX()),bx=Math.min(boundingBox.maxX(),clip.maxX());
  int az=Math.max(boundingBox.minZ(),clip.minZ()),bz=Math.min(boundingBox.maxZ(),clip.maxZ());
  if(ax>bx||az>bz)return;
  var p=new BlockPos.MutableBlockPos();
  // Extend foundation down to existing solid terrain, confined to this chunk.
  for(int x=ax;x<=bx;x++)for(int z=az;z<=bz;z++){
   for(int y=garden.y()-11;y>=level.getMinBuildHeight();y--){
    p.set(x,y,z);var state=level.getBlockState(p);
    if(state.isSolid()&&state.getFluidState().isEmpty())break;
    level.setBlock(p,Blocks.STONE.defaultBlockState(),2);
   }
  }
  var existingChests=new java.util.HashSet<BlockPos>();
  for(var local:EdenBlueprint.CHESTS){var q=local.offset(garden.x(),garden.y(),garden.z());
   if(boundingBox.isInside(q)&&clip.isInside(q)&&level.getBlockEntity(q) instanceof ChestBlockEntity)existingChests.add(q);
  }
  // Carve terrain through the garden's envelope, without writing outside this piece.
  for(int x=ax;x<=bx;x++)for(int z=az;z<=bz;z++)for(int y=Math.max(garden.y(),clip.minY());y<=Math.min(garden.y()+149,clip.maxY());y++){
   p.set(x,y,z);if(!existingChests.contains(p)&&!level.getBlockState(p).isAir())level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
  }
  for(var b:EdenBlueprint.boxes(ax-garden.x(),az-garden.z())){
   int x0=Math.max(ax,garden.x()+b.x()),x1=Math.min(bx,garden.x()+b.X()-1);
   int z0=Math.max(az,garden.z()+b.z()),z1=Math.min(bz,garden.z()+b.Z()-1);
   if(x0>x1||z0>z1)continue;
   int y0=Math.max(clip.minY(),garden.y()+b.y()),y1=Math.min(clip.maxY(),garden.y()+b.Y()-1);
   for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)for(int y=y0;y<=y1;y++){p.set(x,y,z);if(!existingChests.contains(p))level.setBlock(p,b.state(),2);}
  }
  for(int i=0;i<EdenBlueprint.CHESTS.size();i++){
   var target=EdenBlueprint.CHESTS.get(i).offset(garden.x(),garden.y(),garden.z());
   // Enclosed, supported caches; no double chest merges. The root cache stays below the tree.
   for(var dir:net.minecraft.core.Direction.values()){
    var cover=target.relative(dir);
    if(clip.isInside(cover)&&boundingBox.isInside(cover))level.setBlock(cover,Blocks.DARK_OAK_LOG.defaultBlockState(),2);
   }
   if(!clip.isInside(target)||!boundingBox.isInside(target))continue;
   if(level.getBlockEntity(target) instanceof ChestBlockEntity)continue;
   level.setBlock(target,Blocks.CHEST.defaultBlockState(),2);
   if(level.getBlockEntity(target) instanceof ChestBlockEntity chest)EdenLoot.fill(chest,garden.seed()^target.asLong(),i==20);
  }
 }
 @Override public void postProcess(WorldGenLevel l,StructureManager s,ChunkGenerator g,RandomSource r,BoundingBox b,ChunkPos c,BlockPos p){placeClipped(l,b);}
}
