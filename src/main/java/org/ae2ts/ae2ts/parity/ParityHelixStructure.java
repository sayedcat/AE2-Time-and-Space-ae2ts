package org.ae2ts.ae2ts.parity;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.block.ParityLeftHelixHubRegistration;

public final class ParityHelixStructure {
    public record Cell(BlockPos offset,Block block){}
    public record Inspection(boolean formed,boolean loaded,int matched,int total,BlockPos mismatch){}
    private static List<Cell> cells;
    private static Map<Block,Integer> materials;
    public static synchronized List<Cell> cells(){
        if(cells!=null)return cells;
        try(var in=ParityHelixStructure.class.getResourceAsStream("/ae2ts/blueprints/parity_left_helix.json")){
            if(in==null)throw new IllegalStateException("Missing parity helix blueprint");
            var json=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            var palette=new ArrayList<Block>();
            for(var entry:json.getAsJsonArray("palette")){
                var id=ResourceLocation.parse(entry.getAsString());
                if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Missing parity material "+id);
                palette.add(BuiltInRegistries.BLOCK.get(id));
            }
            var result=new ArrayList<Cell>();var seen=new HashSet<BlockPos>();var counts=new LinkedHashMap<Block,Integer>();
            for(var entry:json.getAsJsonArray("runs")){
                var r=entry.getAsJsonArray();
                for(int dx=0;dx<r.get(3).getAsInt();dx++){
                    var p=new BlockPos(r.get(0).getAsInt()+dx,r.get(1).getAsInt(),r.get(2).getAsInt());
                    if(p.equals(BlockPos.ZERO)||Math.abs(p.getX())>70||Math.abs(p.getZ())>70||(p.getY() < -31||p.getY() > 29)||!seen.add(p))throw new IllegalStateException("Invalid parity cell "+p);
                    var block=palette.get(r.get(4).getAsInt());result.add(new Cell(p,block));counts.merge(block,1,Integer::sum);
                }
            }
            if(result.size()!=26524)throw new IllegalStateException("Parity blueprint count mismatch");
            cells=List.copyOf(result);materials=Collections.unmodifiableMap(counts);return cells;
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    public static Map<Block,Integer> materials(){cells();return materials;}
    public static BlockPos hubObstruction(Level level, BlockPos origin) {
        for (var pos : BlockPos.betweenClosed(origin.offset(-1,-1,-1), origin.offset(1,1,1))) {
            if (!pos.equals(origin) && !level.getBlockState(pos).isAir()) return pos.immutable();
        }
        return null;
    }
    public static boolean loaded(Level level,BlockPos origin){
        for(int x=(origin.getX()-70)>>4;x<=(origin.getX()+70)>>4;x++)for(int z=(origin.getZ()-70)>>4;z<=(origin.getZ()+70)>>4;z++)if(!level.hasChunk(x,z))return false;
        return true;
    }
    public static Inspection inspect(Level level,BlockPos origin){
        if(!loaded(level,origin))return new Inspection(false,false,0,cells().size(),null);
        int matched=0;BlockPos first=hubObstruction(level,origin);
        boolean controller=level.getBlockState(origin).is(ParityLeftHelixHubRegistration.BLOCK.get());
        for(var cell:cells()){
            var pos=origin.offset(cell.offset());
            if(!level.isOutsideBuildHeight(pos)&&level.getWorldBorder().isWithinBounds(pos)&&level.getBlockState(pos).is(cell.block()))matched++;
            else if(first==null)first=pos;
        }
        return new Inspection(controller&&first==null,true,matched,cells().size(),controller?first:origin);
    }
    private ParityHelixStructure(){}
}

