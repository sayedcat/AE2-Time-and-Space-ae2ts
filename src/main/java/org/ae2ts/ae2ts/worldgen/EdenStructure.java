package org.ae2ts.ae2ts.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.*;

/** One local piece per intersecting chunk avoids vanilla's eight-chunk reference cutoff. */
public final class EdenStructure extends Structure {
 public static final MapCodec<EdenStructure> CODEC=simpleCodec(EdenStructure::new);
 public EdenStructure(StructureSettings settings){super(settings);}
 public record Garden(int x,int y,int z,long seed){}
 public static Garden garden(long seed,int chunkX,int chunkZ){
  int rx=Math.floorDiv(chunkX,100),rz=Math.floorDiv(chunkZ,100);
  var r=RandomSource.create(seed ^ (rx*341873128712L) ^ (rz*132897987541L) ^ 676721160L);
  if(r.nextBoolean())return null;
  int cx=rx*100+10+r.nextInt(80),cz=rz*100+10+r.nextInt(80);
  return new Garden(cx*16,80+r.nextInt(21),cz*16,r.nextLong());
 }
 @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c){
  var g=garden(c.seed(),c.chunkPos().x,c.chunkPos().z);
  if(g==null)return Optional.empty();
  int x=c.chunkPos().getMinBlockX(),z=c.chunkPos().getMinBlockZ();
  if(x<g.x()-160||x>=g.x()+160||z<g.z()-160||z>=g.z()+160)return Optional.empty();
  if(g.y()-10<c.heightAccessor().getMinBuildHeight()||g.y()+149>=c.heightAccessor().getMaxBuildHeight())return Optional.empty();
  return Optional.of(new GenerationStub(new BlockPos(x+8,g.y(),z+8),b->b.addPiece(new EdenPiece(g,x,z))));
 }
 @Override public StructureType<?> type(){return FallenStarWorldgen.EDEN.get();}
}
