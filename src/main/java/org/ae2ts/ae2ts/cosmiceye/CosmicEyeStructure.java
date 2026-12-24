package org.ae2ts.ae2ts.cosmiceye;

import java.util.*;
import com.google.gson.JsonParser;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.CosmicEyeBlock;

public final class CosmicEyeStructure {
    public record Cell(int x,int y,int depth,Block block){
        public BlockPos at(BlockPos origin){return origin.offset(x,y,depth);}
        public BlockState state(){var s=block.defaultBlockState();return s.hasProperty(CosmicEyeBlock.FACING)?s.setValue(CosmicEyeBlock.FACING,Direction.UP):s;}
        public boolean core(){return x==0&&y==0&&depth==0;}
    }
    private static List<Cell> cells;
    private static Set<BlockPos> offsets;
    public static List<Cell> cells(){
        if(cells!=null)return cells;
        var result=new ArrayList<Cell>();var positions=new HashSet<BlockPos>();
        try(var stream=CosmicEyeStructure.class.getResourceAsStream("/ae2ts/blueprints/cosmic_eye.json")){
            var json=JsonParser.parseReader(new java.io.InputStreamReader(Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(var raw:json.getAsJsonArray("blocks")){
                var a=raw.getAsJsonArray();var id=ResourceLocation.parse(a.get(3).getAsString());
                if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Unknown cosmic eye material "+id);
                var cell=new Cell(a.get(0).getAsInt()-31,a.get(1).getAsInt()-13,a.get(2).getAsInt()-31,BuiltInRegistries.BLOCK.get(id));
                if(!positions.add(new BlockPos(cell.x,cell.y,cell.depth)))throw new IllegalStateException("Duplicate cosmic eye cell");
                result.add(cell);
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        if(result.size()!=10573||result.stream().filter(Cell::core).count()!=1)throw new IllegalStateException("Invalid cosmic eye blueprint");
        offsets=Set.copyOf(positions);return cells=List.copyOf(result);
    }
    public static Map<Block,Integer> materials(){var result=new LinkedHashMap<Block,Integer>();for(var c:cells())result.merge(c.block,1,Integer::sum);return result;}
    public static boolean contains(BlockPos origin,BlockPos pos){cells();return offsets.contains(pos.subtract(origin));}
    public static boolean loaded(Level level,BlockPos origin){
        if(level.isOutsideBuildHeight(origin.below(13))||level.isOutsideBuildHeight(origin.above(33)))return false;
        for(int x=(origin.getX()-31)>>4;x<=(origin.getX()+31)>>4;x++)for(int z=(origin.getZ()-31)>>4;z<=(origin.getZ()+31)>>4;z++)
            if(level.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
    public static boolean matches(Level level,BlockPos origin){
        if(!loaded(level,origin))return false;
        for(var c:cells()){
            var state=level.getBlockState(c.at(origin));
            if(!state.is(c.block)||c.core()&&state.getValue(CosmicEyeBlock.FACING)!=Direction.UP)return false;
        }
        return true;
    }
    private CosmicEyeStructure(){}
}
