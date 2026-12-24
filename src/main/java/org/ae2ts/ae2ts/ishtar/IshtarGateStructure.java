package org.ae2ts.ae2ts.ishtar;

import java.util.*;
import com.google.gson.JsonParser;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.block.*;

public final class IshtarGateStructure {
    public record Cell(int x,int y,int depth,Block block){
        public BlockPos at(BlockPos origin,Direction facing){return position(origin,facing,x,y,depth);}
        public boolean core(){return x==0&&y==0&&depth==0;}
    }
    private static List<Cell> cells;
    public static BlockPos position(BlockPos origin,Direction facing,int x,int y,int depth){
        var right=facing.getCounterClockWise();
        return origin.offset(right.getStepX()*x-facing.getStepX()*depth,y,right.getStepZ()*x-facing.getStepZ()*depth);
    }
    public static synchronized List<Cell> cells(){
        if(cells!=null)return cells;
        var result=new ArrayList<Cell>();var positions=new HashSet<BlockPos>();
        try(var stream=IshtarGateStructure.class.getResourceAsStream("/ae2ts/blueprints/ishtar_gate.json")){
            var json=JsonParser.parseReader(new java.io.InputStreamReader(Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(var raw:json.getAsJsonArray("blocks")){
                var a=raw.getAsJsonArray();var id=ResourceLocation.parse(a.get(3).getAsString());
                if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Unknown Ishtar gate material "+id);
                var cell=new Cell(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt(),BuiltInRegistries.BLOCK.get(id));
                if(Math.abs(cell.x)>47||Math.abs(cell.y)>47||Math.abs(cell.depth)>23||!positions.add(new BlockPos(cell.x,cell.y,cell.depth)))throw new IllegalStateException("Invalid Ishtar gate cell");
                result.add(cell);
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        if(result.size()!=34591||result.stream().filter(c->c.core()&&c.block==SilverKeyholeRegistration.BLOCK.get()).count()!=1)throw new IllegalStateException("Invalid Ishtar gate blueprint");
        return cells=List.copyOf(result);
    }
    public static Map<Block,Integer> materials(){var counts=new LinkedHashMap<Block,Integer>();for(var c:cells())counts.merge(c.block,1,Integer::sum);return counts;}
    public static boolean loaded(Level level,BlockPos origin,Direction facing){
        if(!facing.getAxis().isHorizontal()||level.isOutsideBuildHeight(origin.below(47))||level.isOutsideBuildHeight(origin.above(47)))return false;
        var a=position(origin,facing,-47,-47,-23);var b=position(origin,facing,47,47,23);
        for(int x=Math.min(a.getX(),b.getX())>>4;x<=Math.max(a.getX(),b.getX())>>4;x++)for(int z=Math.min(a.getZ(),b.getZ())>>4;z<=Math.max(a.getZ(),b.getZ())>>4;z++)
            if(level.getChunkSource().getChunkNow(x,z)==null)return false;
        return level.getWorldBorder().isWithinBounds(a)&&level.getWorldBorder().isWithinBounds(b);
    }
    public static Iterable<BlockPos> aperture(BlockPos origin,Direction facing){
        return ()->new com.google.common.collect.AbstractIterator<>(){
            private int index;
            @Override protected BlockPos computeNext(){
                while(index<13*13*47){
                    int current=index++,x=current/(13*47)-6,y=current/47%13-6,z=current%47-23;
                    if(x!=0||y!=0||z!=0)return position(origin,facing,x,y,z);
                }
                return endOfData();
            }
        };
    }
    public static boolean matches(Level level,BlockPos origin,Direction facing){
        if(!loaded(level,origin,facing))return false;
        var core=level.getBlockState(origin);
        if(!core.is(SilverKeyholeRegistration.BLOCK.get())||core.getValue(SilverKeyholeBlock.FACING)!=facing)return false;
        for(var c:cells()){
            var state=level.getBlockState(c.at(origin,facing));
            if(!state.is(c.block)||c.core()&&state.getValue(SilverKeyholeBlock.FACING)!=facing)return false;
        }
        for(var pos:aperture(origin,facing))if(!level.getBlockState(pos).isAir())return false;
        return true;
    }
    private IshtarGateStructure(){}
}
