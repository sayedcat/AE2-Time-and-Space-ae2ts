package org.ae2ts.ae2ts.block;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.google.gson.JsonParser;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Exact block states read from the user's build; processing behavior is defined separately. */
public final class LaserProcessingCenterStructure {
    public static final int MIN_LENGTH=3,MAX_LENGTH=9;
    private static final class Blueprint {
        static final List<SchedulerCatalog.Cell> CELLS = load();
        private static List<SchedulerCatalog.Cell> load() {
            String path="/data/ae2ts/structures_design/laser_processing_center.json";
            try(var in=Objects.requireNonNull(LaserProcessingCenterStructure.class.getResourceAsStream(path),path);
                var reader=new InputStreamReader(in,StandardCharsets.UTF_8)) {
                var result=new ArrayList<SchedulerCatalog.Cell>();
                for(var raw:JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("cells")) {
                    var c=raw.getAsJsonObject();
                    var id=ResourceLocation.parse(c.get("Name").getAsString());
                    if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Unknown block: "+id);
                    var state=BuiltInRegistries.BLOCK.get(id).defaultBlockState();
                    if(c.has("Properties"))for(var p:c.getAsJsonObject("Properties").entrySet())
                        state=property(state,p.getKey(),p.getValue().getAsString());
                    result.add(new SchedulerCatalog.Cell(new BlockPos(c.get("x").getAsInt(),c.get("y").getAsInt(),c.get("z").getAsInt()),state));
                }
                if(result.size()!=108||result.stream().map(SchedulerCatalog.Cell::pos).distinct().count()!=108)
                    throw new IllegalStateException("Invalid laser processing center blueprint");
                return List.copyOf(result);
            }catch(java.io.IOException e){throw new IllegalStateException("Cannot read "+path,e);}
        }
    }
    private static <T extends Comparable<T>> BlockState property(BlockState state,String name,String value) {
        @SuppressWarnings("unchecked") var p=(Property<T>)state.getBlock().getStateDefinition().getProperty(name);
        if(p==null)throw new IllegalStateException("Unknown block property: "+name);
        return state.setValue(p,p.getValue(value).orElseThrow(()->new IllegalStateException("Invalid block property: "+name+"="+value)));
    }
    public static List<SchedulerCatalog.Cell> cells(){return Blueprint.CELLS;}
    /** Keep both saved end caps and repeat the identical processing slice between them. */
    public static List<SchedulerCatalog.Cell> cells(int length){
        if(length<MIN_LENGTH||length>MAX_LENGTH)throw new IllegalArgumentException("Length must be 3..9");
        if(length==MAX_LENGTH)return cells();
        var result=new ArrayList<SchedulerCatalog.Cell>(length*12);
        for(int x=0;x<length;x++){
            int source=x==0?0:x==length-1?8:1;
            for(var cell:cells())if(cell.pos().getX()==source)
                result.add(new SchedulerCatalog.Cell(new BlockPos(x,cell.pos().getY(),cell.pos().getZ()),cell.state()));
        }
        return List.copyOf(result);
    }
    /** Origin is the minimum corner in the saved NORTH orientation. Does not load chunks. */
    public static boolean matches(Level level,BlockPos origin,Direction facing) {
        return length(level,origin,facing)!=0;
    }
    /** Returns the matching overall length, or zero if no supported size matches. */
    public static int length(Level level,BlockPos origin,Direction facing){
        for(int length=MIN_LENGTH;length<=MAX_LENGTH;length++)if(matches(level,origin,facing,length))return length;
        return 0;
    }
    public static boolean matches(Level level,BlockPos origin,Direction facing,int length) {
        for(var cell:cells(length)) {
            var pos=origin.offset(SchedulerCatalog.orient(cell.pos(),facing));
            if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos))return false;
            var actual=level.getBlockState(pos);var expected=SchedulerCatalog.orient(cell.state(),facing);
            if(actual.getBlock() instanceof PhotosensitivePortBlock&&expected.getBlock() instanceof PhotosensitivePortBlock)
                actual=actual.setValue(PhotosensitivePortBlock.MODE,expected.getValue(PhotosensitivePortBlock.MODE));
            if(!actual.equals(expected))return false;
        }
        return true;
    }
    /** Locate a station in a formed horizontal factory, never loading chunks. */
    public static BlockPos stationOrigin(Level level,BlockPos belt){
        for(var facing:Direction.Plane.HORIZONTAL)for(int length=MIN_LENGTH;length<=MAX_LENGTH;length++)for(int x=1;x<length-1;x++){
            var origin=belt.subtract(SchedulerCatalog.orient(new BlockPos(x,1,1),facing));
            var end=origin.offset(SchedulerCatalog.orient(new BlockPos(0,1,1),facing));
            if(level.hasChunkAt(end)&&level.getBlockState(end).getBlock() instanceof PhotosensitivePortBlock&&matches(level,origin,facing,length))return origin;
        }return null;
    }
    private LaserProcessingCenterStructure(){}
}
