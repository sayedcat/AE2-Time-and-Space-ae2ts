package org.ae2ts.ae2ts.hollow;

import java.util.*;
import com.google.gson.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.LevelChunk;
import appeng.blockentity.crafting.PatternProviderBlockEntity;

public final class HollowStructure {
    public record Cell(int x,int y,int depth,Block block){
        public BlockPos at(BlockPos origin,Direction facing){return origin.relative(facing.getCounterClockWise(),x).relative(facing.getOpposite(),depth).above(y);}
    }
    private static List<Cell> cells;
    private static Map<BlockPos,Block> byOffset;
    private static List<Cell> additions;
    public record Link(org.joml.Vector3f start,org.joml.Vector3f end,List<Cell> cells){}
    private static List<Link> links;
    public static List<Cell> additions(){
        if(additions!=null)return additions;
        var linkList=new ArrayList<Link>();
        try(var stream=HollowStructure.class.getResourceAsStream("/ae2ts/blueprints/hollow_dimension.json")){
            var json=JsonParser.parseReader(new java.io.InputStreamReader(Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var map=new HashMap<BlockPos,Block>();
            // The last 882 original cells are the moving cage and links, now required
            // by the same blueprint as the frame, floor and inner ring.
            var result=cells().subList(3198,4080);
            for(var c:result)map.put(new BlockPos(c.x,c.y,c.depth),c.block);
            for(var raw:json.getAsJsonArray("links")){
                var o=raw.getAsJsonObject();var a=o.getAsJsonArray("start");var b=o.getAsJsonArray("end");var group=new ArrayList<Cell>();
                for(var item:o.getAsJsonArray("cells")){var p=item.getAsJsonArray();int x=p.get(0).getAsInt(),y=p.get(1).getAsInt(),d=p.get(2).getAsInt();group.add(new Cell(x,y,d,map.get(new BlockPos(x,y,d))));}
                linkList.add(new Link(new org.joml.Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()),new org.joml.Vector3f(b.get(0).getAsFloat(),b.get(1).getAsFloat(),b.get(2).getAsFloat()),List.copyOf(group)));
            }
            if(result.size()!=882||linkList.size()!=24)throw new IllegalStateException("Invalid moving geometry");
            links=List.copyOf(linkList);additions=List.copyOf(result);
            return additions;
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    public static List<Cell> allCells(){return cells();}
    public static List<Link> links(){additions();return links;}
    public static List<Cell> cage(){return additions().stream().filter(c->c.block==org.ae2ts.ae2ts.block.DomeAssemblyUnitRegistration.BLOCK.get()).toList();}
    public static List<Cell> cells(){
        if(cells!=null)return cells;
        var result=new ArrayList<Cell>();
        try(var stream=HollowStructure.class.getResourceAsStream("/ae2ts/blueprints/hollow_dimension.json")){
            var json=JsonParser.parseReader(new java.io.InputStreamReader(Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(var raw:json.getAsJsonArray("blocks")){
                var a=raw.getAsJsonArray();var id=ResourceLocation.parse(a.get(3).getAsString());
                if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Unknown hollow block "+id);
                result.add(new Cell(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt(),BuiltInRegistries.BLOCK.get(id)));
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        var map=new HashMap<BlockPos,Block>();for(var c:result)if(map.put(new BlockPos(c.x,c.y,c.depth),c.block)!=null)throw new IllegalStateException("Duplicate hollow cell");
        if(result.size()!=4080)throw new IllegalStateException("Wrong hollow blueprint size");
        byOffset=Map.copyOf(map);return cells=List.copyOf(result);
    }
    public static Block expected(int x,int y,int depth){cells();return byOffset.getOrDefault(new BlockPos(x,y,depth),Blocks.AIR);}
    public static boolean inlet(Cell c){return Math.abs(c.x)==1&&c.y==0&&c.depth==0;}
    public static List<Cell> buildCells(Level level,BlockPos origin,Direction facing){
        boolean left=provider(level,origin,facing,-1)!=null,right=provider(level,origin,facing,1)!=null;
        var result=new ArrayList<Cell>();
        for(var c:cells()){
            if(!inlet(c)){result.add(c);continue;}
            boolean use=c.x<0?left:right||!left;
            if(provider(level,origin,facing,c.x)!=null){result.add(new Cell(c.x,c.y,c.depth,level.getBlockState(c.at(origin,facing)).getBlock()));continue;}
            result.add(new Cell(c.x,c.y,c.depth,use?org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.BLOCK.get():org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACE.get()));
        }
        return result;
    }
    public static List<Cell> ring(){return cells().stream().filter(c->c.y==24&&Math.max(Math.abs(c.x),Math.abs(c.depth-24))>2&&Math.max(Math.abs(c.x),Math.abs(c.depth-24))<21).toList();}
    public static Map<Block,Integer> materials(){var map=new LinkedHashMap<Block,Integer>();for(var c:cells())map.merge(c.block,1,Integer::sum);return Map.copyOf(map);}
    public static boolean loaded(Level level,BlockPos origin,Direction facing){
        if(level.isOutsideBuildHeight(origin)||level.isOutsideBuildHeight(origin.above(48)))return false;
        var a=new Cell(-24,0,0,Blocks.AIR).at(origin,facing);var b=new Cell(24,48,48,Blocks.AIR).at(origin,facing);
        for(int x=Math.min(a.getX(),b.getX())>>4;x<=(Math.max(a.getX(),b.getX())>>4);x++)
            for(int z=Math.min(a.getZ(),b.getZ())>>4;z<=(Math.max(a.getZ(),b.getZ())>>4);z++)
                if(!level.hasChunkAt(new BlockPos(x<<4,origin.getY(),z<<4)))return false;
        return true;
    }
    public static boolean matches(Level level,BlockPos origin,Direction facing){
        if(!loaded(level,origin,facing))return false;
        for(var c:cells()){
            if(!matchesCell(level,origin,facing,c))return false;
        }
        // The 117k-cell open interior is checked only during formation/invalidation, not per frame/tick.
        for(int y=0;y<49;y++)for(int d=0;d<49;d++)for(int x=-24;x<=24;x++){
            if(expected(x,y,d)!=Blocks.AIR)continue;
            var state=level.getBlockState(new Cell(x,y,d,Blocks.AIR).at(origin,facing));
            if(!state.isAir())return false;
        }
        return provider(level,origin,facing,-1)!=null||provider(level,origin,facing,1)!=null;
    }
    public static boolean matchesCell(Level level,BlockPos origin,Direction facing,Cell cell){
        var state=level.getBlockState(cell.at(origin,facing));
        if(inlet(cell))return state.is(org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACE.get())||org.ae2ts.ae2ts.provider.StructureProviders.isProvider(state);
        return state.is(cell.block);
    }
    public static appeng.blockentity.crafting.PatternProviderBlockEntity provider(Level level,BlockPos origin,Direction facing,int side){
        var pos=origin.relative(facing.getCounterClockWise(),side);
        return org.ae2ts.ae2ts.provider.StructureProviders.loadedEntity(level,pos) instanceof appeng.blockentity.crafting.PatternProviderBlockEntity be&&org.ae2ts.ae2ts.provider.StructureProviders.isProvider(be.getBlockState())&&!be.isRemoved()?be:null;
    }
    public static HollowBlockEntity owner(appeng.blockentity.crafting.PatternProviderBlockEntity provider){
        var level=provider.getLevel();if(level==null||level.isClientSide||provider.isRemoved()||!org.ae2ts.ae2ts.provider.StructureProviders.isProvider(provider.getBlockState()))return null;
        for(var facing:Direction.Plane.HORIZONTAL)for(int side:new int[]{-1,1}){
            var pos=provider.getBlockPos().relative(facing.getCounterClockWise(),-side);
            if(org.ae2ts.ae2ts.provider.StructureProviders.loadedEntity(level,pos) instanceof HollowBlockEntity be
                    &&be.facing()==facing&&be.formed())return be;
        }
        return null;
    }
    public static boolean contains(BlockPos origin,Direction facing,BlockPos pos){
        var p=pos.subtract(origin);var r=facing.getCounterClockWise();var b=facing.getOpposite();
        int x=p.getX()*r.getStepX()+p.getZ()*r.getStepZ(),d=p.getX()*b.getStepX()+p.getZ()*b.getStepZ();
        return Math.abs(x)<=24&&d>=0&&d<=48&&p.getY()>=0&&p.getY()<=48;
    }
    private HollowStructure(){}
}
