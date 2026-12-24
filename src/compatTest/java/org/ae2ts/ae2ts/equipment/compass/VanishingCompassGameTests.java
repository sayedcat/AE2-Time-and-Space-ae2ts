package org.ae2ts.ae2ts.equipment.compass;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.worldgen.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class VanishingCompassGameTests {
 @GameTest(template="empty",timeoutTicks=300)
 public static void nearestNaturalCoreRemovalAndPersistence(GameTestHelper h){
  var l=h.getLevel();var structure=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.parse("ae2ts:fallen_star"));
  var origin=h.absolutePos(new BlockPos(0,5,0));var c1=new ChunkPos(origin);var c2=new ChunkPos(c1.x+2,c1.z);
  var centers=new ArrayList<BlockPos>();
  for(var chunk:List.of(c1,c2)){
   var p=new BlockPos(chunk.getMiddleBlockX(),245,chunk.getMiddleBlockZ());var piece=new FallenStarPiece(l.getStructureManager(),FallenStarVariant.SMALL,p.offset(-3,-3,-4),Rotation.NONE,10);
   l.getChunk(chunk.x,chunk.z).setStartForStructure(structure,new StructureStart(structure,chunk,0,new PiecesContainer(List.of(piece))));l.setBlockAndUpdate(p,FallenStarPiece.motherRock(10));centers.add(p);
  }
  var search=new FallenStarCompassSearch(l,origin,List.of(c2,c1));search.step();search.step();
  h.assertTrue(centers.getFirst().equals(search.target()),"Nearest true structure center wins, independent of candidate order");
  l.setBlockAndUpdate(centers.getFirst(),Blocks.AIR.defaultBlockState());
  h.assertTrue(FallenStarCompassData.get(l).removed(centers.getFirst()),"Real LevelChunk removal invalidates natural core");
  var next=new FallenStarCompassSearch(l,origin,List.of(c1,c2));next.step();next.step();h.assertTrue(centers.getLast().equals(next.target()),"Removing nearest anti-entropy block selects next structure");
  var saved=FallenStarCompassData.get(l).save(new CompoundTag(),l.registryAccess());var restored=FallenStarCompassData.load(saved,l.registryAccess());h.assertTrue(restored.removed(centers.getFirst())&&!restored.removed(centers.getLast()),"Saved data reload retains removed core precisely");
  l.setBlockAndUpdate(centers.getFirst(),FallenStarPiece.motherRock(10));var rebuilt=new FallenStarCompassSearch(l,origin,List.of(c1,c2));rebuilt.step();rebuilt.step();h.assertTrue(centers.getLast().equals(rebuilt.target()),"Player replacement does not revive harvested natural structure");
  l.setBlockAndUpdate(centers.getLast(),Blocks.AIR.defaultBlockState());var empty=new FallenStarCompassSearch(l,origin,List.of(c1,c2));empty.step();empty.step();h.assertTrue(empty.target()==null,"No remaining core yields no target");h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=160)
 public static void unloadedSearchNeverGeneratesChunks(GameTestHelper h){
  var l=h.getLevel();var c=new ChunkPos(24000,-24000);var origin=new BlockPos(c.getMiddleBlockX(),250,c.getMiddleBlockZ());
  h.assertTrue(l.getChunkSource().getChunkNow(c.x,c.z)==null,"Remote fixture initially unloaded");
  int count=l.getChunkSource().getLoadedChunksCount();var search=new FallenStarCompassSearch(l,origin,List.of(c));
  h.onEachTick(()->{search.step();if(search.done()){h.assertTrue(l.getChunkSource().getChunkNow(c.x,c.z)==null,"Search never loads or generates remote candidate");h.assertTrue(l.getChunkSource().getLoadedChunksCount()<=count,"Search adds no chunk tickets");h.succeed();}});
 }
 @GameTest(template="empty",timeoutTicks=100)
 public static void diskPaletteAndPacket(GameTestHelper h){
  var p=new BlockPos(-17,245,33);var tag=new CompoundTag();var list=new ListTag();var section=new CompoundTag();section.putByte("Y",(byte)(p.getY()>>4));var states=new CompoundTag();var palette=new ListTag();var air=new CompoundTag();air.putString("Name","minecraft:air");palette.add(air);var core=new CompoundTag();core.putString("Name","ae2ts:entropy_reduced_cracked_time_crystal_mother_rock");palette.add(core);states.put("palette",palette);long[] data=new long[256];int index=((p.getY()&15)<<8)|((p.getZ()&15)<<4)|(p.getX()&15);data[index/16]=1L<<((index%16)*4);states.putLongArray("data",data);section.put("block_states",states);list.add(section);tag.put("sections",list);
  h.assertTrue(FallenStarCompassSearch.diskCore(tag,p),"Unloaded disk core reads packed palette at negative coordinates");h.assertTrue(!FallenStarCompassSearch.diskCore(tag,p.above()),"Adjacent air never counts as center core");
  core.putString("Name","ae2ts:anti_entropy_block");h.assertTrue(FallenStarCompassSearch.diskCore(tag,p),"New anti-entropy disk palette recognized");
  h.assertTrue(FallenStarCompassData.isCore(org.ae2ts.ae2ts.block.AntiEntropyBlockRegistration.BLOCK.get().defaultBlockState()),"New live core recognized");
  var key=ResourceLocation.parse("minecraft:overworld");var update=new VanishingCompassNetwork.Update(key,p);h.assertTrue(update.dimension().equals(key)&&update.target().equals(p),"Dimension-bound target payload");h.succeed();
 }
}
