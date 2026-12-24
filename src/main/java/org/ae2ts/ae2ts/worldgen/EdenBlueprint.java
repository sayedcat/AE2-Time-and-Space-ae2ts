package org.ae2ts.ae2ts.worldgen;

import com.google.gson.*;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class EdenBlueprint {
 public record Box(int x,int y,int z,int X,int Y,int Z,BlockState state){}
 private static final class Holder {static final List<Box> BOXES=load();static final Map<Long,List<Box>> CHUNKS=index();}
 public static List<Box> boxes(){return Holder.BOXES;}
 public static List<Box> boxes(int x,int z){return Holder.CHUNKS.getOrDefault(key(Math.floorDiv(x,16),Math.floorDiv(z,16)),List.of());}
 private static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
 private static Map<Long,List<Box>> index(){
  var map=new HashMap<Long,List<Box>>();
  for(var b:Holder.BOXES)for(int x=Math.floorDiv(b.x(),16);x<=Math.floorDiv(b.X()-1,16);x++)for(int z=Math.floorDiv(b.z(),16);z<=Math.floorDiv(b.Z()-1,16);z++)map.computeIfAbsent(key(x,z),k->new ArrayList<>()).add(b);
  map.replaceAll((k,v)->List.copyOf(v));return Map.copyOf(map);
 }
 private static List<Box> load(){
  try(var in=new GZIPInputStream(Objects.requireNonNull(EdenBlueprint.class.getResourceAsStream("/ae2ts/blueprints/eden.json.gz")));var reader=new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)){
   var result=new ArrayList<Box>();
   for(var e:JsonParser.parseReader(reader).getAsJsonArray()){
    var a=e.getAsJsonArray();var id=ResourceLocation.parse(a.get(6).getAsString());
    if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Missing Eden material "+id);
    var state=BuiltInRegistries.BLOCK.get(id).defaultBlockState();
    if(state.hasProperty(LeavesBlock.PERSISTENT))state=state.setValue(LeavesBlock.PERSISTENT,true);
    result.add(new Box(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt(),a.get(3).getAsInt(),a.get(4).getAsInt(),a.get(5).getAsInt(),state));
   }return List.copyOf(result);
  }catch(IOException e){throw new IllegalStateException("Eden blueprint",e);}
 }
 // Twenty deliberately hidden locations: canopy, branch hollows, roots, bridge and pergola.
 public static final List<BlockPos> CHESTS=List.of(
  new BlockPos(-8,115,-80),new BlockPos(10,130,-85),new BlockPos(-29,101,-63),new BlockPos(35,100,-80),
  new BlockPos(-40,90,-96),new BlockPos(31,112,-110),new BlockPos(-12,141,-84),new BlockPos(5,72,-74),
  new BlockPos(-118,32,-80),new BlockPos(-80,39,-87),new BlockPos(107,34,-80),new BlockPos(121,38,-28),
  new BlockPos(-111,30,101),new BlockPos(96,35,97),new BlockPos(128,38,66),new BlockPos(-121,28,35),
  new BlockPos(-96,30,12),new BlockPos(-59,30,12),new BlockPos(48,8,7),new BlockPos(73,8,7),
  new BlockPos(0,-4,-73));
 private EdenBlueprint(){}
}
