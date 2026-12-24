package org.ae2ts.ae2ts.block;
import java.util.*;
import com.google.gson.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
public final class UnificationStructure {
 public record Cell(BlockPos pos,Block block,boolean core){}
 public static List<Cell> cells(){return Data.CELLS;}
 public static int controllerHeight(){return 11;}
 public static Map<Block,Integer> materials(){var result=new LinkedHashMap<Block,Integer>();for(var c:cells())result.merge(c.block(),1,Integer::sum);return result;}
 private static final class Data {
  static final List<Cell> CELLS=load();
  static List<Cell> load(){
   try(var stream=UnificationStructure.class.getResourceAsStream("/data/ae2ts/structure_design/spacetime_altar.json")){
    var root=JsonParser.parseReader(new java.io.InputStreamReader(Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
    var out=new ArrayList<Cell>();read(root.getAsJsonArray("base"),false,out);read(root.getAsJsonObject("core").getAsJsonArray("cells"),true,out);return List.copyOf(out);
   }catch(java.io.IOException e){throw new IllegalStateException(e);}
  }
  static void read(JsonArray rows,boolean core,List<Cell> out){for(var row:rows){var c=row.getAsJsonObject();var id=ResourceLocation.parse(c.get("block").getAsString());if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Unknown structure block "+id);out.add(new Cell(new BlockPos(c.get("x").getAsInt(),c.get("y").getAsInt(),c.get("z").getAsInt()),BuiltInRegistries.BLOCK.get(id),core));}}
 }
 private UnificationStructure(){}
}
