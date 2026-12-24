package org.ae2ts.ae2ts.spatial;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.block.*;

public final class SpatialStructure {
    public static final int SIZE=95, MIN_OFFSET=-47, MAX_OFFSET=47, MIN_Z=-34, MAX_Z=34;
    public static List<BlockPos> frame(int radius){
        var result=new ArrayList<BlockPos>();
        for(int x=-radius;x<=radius;x++)for(int y=-radius;y<=radius;y++)for(int z=-radius;z<=radius;z++)
            if((Math.abs(x)==radius?1:0)+(Math.abs(y)==radius?1:0)+(Math.abs(z)==radius?1:0)>=2)result.add(new BlockPos(x,y,z));
        return List.copyOf(result);
    }
    private static final List<BlockPos> PATTERNS=frame(3), ASSEMBLY=frame(2);
    public static List<BlockPos> patternOffsets(){return PATTERNS;}
    private static List<Cell> optional;
    public static synchronized List<Cell> optionalCells(){
        if(optional==null)optional=ASSEMBLY.stream().map(p->new Cell(p,Math.abs(p.getX())==2&&Math.abs(p.getY())==2&&Math.abs(p.getZ())==2
                ?AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get():ConstraintCubeRegistration.TIME.get())).toList();
        return optional;
    }
    public static List<Cell> constructionCells(){
        var result=new ArrayList<>(cells());for(var p:PATTERNS)result.add(new Cell(p,AeUnitRegistration.SPACETIME_PATTERN.block().get()));return result;
    }
    public static final float EFFECT_SCALE=SIZE/100f;
    public record Cell(BlockPos offset, Block block) {}
    private static List<Cell> cells;
    private static Set<Long> offsets;
    private static Map<Block,Integer> materials;
    public static synchronized Map<Block,Integer> materials(){
        if(materials==null){var counts=new LinkedHashMap<Block,Integer>();for(var cell:cells())counts.merge(cell.block(),1,Integer::sum);materials=Collections.unmodifiableMap(counts);}
        return materials;
    }
    public static int referenceGroundHeight(){return -cells().stream().mapToInt(c->c.offset().getY()).min().orElse(0);}
    public static synchronized List<Cell> cells() {
        if(cells!=null)return cells;
        try(var stream=SpatialStructure.class.getResourceAsStream("/ae2ts/blueprints/progressive_spatial_entropy.json")) {
            if(stream==null)throw new IllegalStateException("Missing spatial blueprint");
            var json=JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
            if(json.get("size").getAsInt()!=SIZE||json.get("minOffset").getAsInt()!=MIN_OFFSET||json.get("maxOffset").getAsInt()!=MAX_OFFSET)
                throw new IllegalStateException("Spatial blueprint size differs from formation rules");
            var palette=new ArrayList<Block>();
            for(var e:json.getAsJsonArray("palette")) {
                var id=ResourceLocation.parse(e.getAsString());
                if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Missing spatial material: "+id);
                palette.add(BuiltInRegistries.BLOCK.get(id));
            }
            var result=new ArrayList<Cell>();offsets=new HashSet<>();
            for(var e:json.getAsJsonArray("runs")) {
                var r=e.getAsJsonArray();
                for(int dx=0;dx<r.get(3).getAsInt();dx++) {
                    var pos=new BlockPos(r.get(0).getAsInt()+dx,r.get(1).getAsInt(),r.get(2).getAsInt());
                    if(!withinBounds(pos)||PATTERNS.contains(pos)||ASSEMBLY.contains(pos)||pos.equals(BlockPos.ZERO))
                        throw new IllegalStateException("Spatial shell cell outside shell bounds");
                    if(!offsets.add(pos.asLong()))throw new IllegalStateException("Duplicate spatial cell");
                    result.add(new Cell(pos,palette.get(r.get(4).getAsInt())));
                }
            }
            cells=List.copyOf(result);return cells;
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    public static boolean relevant(BlockPos offset) {
        if(PATTERNS.contains(offset)||ASSEMBLY.contains(offset)||offset.equals(BlockPos.ZERO))return true;
        cells();return offsets.contains(offset.asLong());
    }
    public static boolean withinBounds(BlockPos offset){
        return offset.getX()>=MIN_OFFSET&&offset.getX()<=MAX_OFFSET&&offset.getY()>=MIN_OFFSET&&offset.getY()<=MAX_OFFSET&&offset.getZ()>=MIN_Z&&offset.getZ()<=MAX_Z;
    }
    public static boolean loaded(Level level,BlockPos origin) {
        for(int x=(origin.getX()+MIN_OFFSET)>>4;x<=(origin.getX()+MAX_OFFSET)>>4;x++)
            for(int z=(origin.getZ()+MIN_Z)>>4;z<=(origin.getZ()+MAX_Z)>>4;z++)
                if(!level.hasChunk(x,z))return false;
        return true;
    }
    public static boolean shell(Level level,BlockPos origin) {
        if(!loaded(level,origin))return false;
        for(var cell:cells()) {
            var pos=origin.offset(cell.offset());
            if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.getBlockState(pos).is(cell.block()))return false;
        }
        return true;
    }
    public static SpatialCapacity inspect(Level level,BlockPos origin) {
        for(var offset:PATTERNS) {
            var pos=origin.offset(offset);
            if(!level.hasChunkAt(pos))return SpatialCapacity.EMPTY;
            if(!level.getBlockState(pos).is(AeUnitRegistration.SPACETIME_PATTERN.block().get()))return SpatialCapacity.EMPTY;
        }
        int assemblers=0;boolean assembly=true;
        for(var cell:optionalCells()){
            var pos=origin.offset(cell.offset());
            if(!level.hasChunkAt(pos)){assembly=false;break;}
            var state=level.getBlockState(pos);
            if(!optionalMatches(cell,state.getBlock())){assembly=false;break;}
            if(corner(cell.offset())&&state.is(AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get()))assemblers++;
        }
        return new SpatialCapacity(true,PATTERNS.size(),assembly?assemblers:0,0);
    }
    public static boolean corner(BlockPos offset){return Math.abs(offset.getX())==2&&Math.abs(offset.getY())==2&&Math.abs(offset.getZ())==2;}
    public static boolean optionalMatches(Cell cell,Block block){
        return block==cell.block()||corner(cell.offset())&&block==ConstraintCubeRegistration.TIME.get();
    }

    public static boolean allowed(Block block,boolean face){return block==AeUnitRegistration.SPACETIME_PATTERN.block().get();}
    private SpatialStructure(){}
}

