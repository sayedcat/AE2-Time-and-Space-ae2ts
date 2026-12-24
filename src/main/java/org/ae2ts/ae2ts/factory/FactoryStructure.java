package org.ae2ts.ae2ts.factory;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.provider.*;

public final class FactoryStructure {
    public record Cell(int x,int y,int depth,Block block) {
        public BlockPos at(BlockPos origin,Direction facing){
            return origin.relative(facing.getCounterClockWise(),x).relative(facing.getOpposite(),depth).above(y);
        }
    }
    private static List<Cell> cells;
    public static List<Cell> cells(){
        if(cells!=null)return cells;
        var result=new ArrayList<Cell>(343);
        for(int y=0;y<7;y++)for(int d=0;d<7;d++)for(int x=-3;x<=3;x++){
            Block block;
            if(y==0&&d==0&&x==0)block=SpacetimeFactoryNucleusRegistration.BLOCK.get();
            else if(y==0&&d==0&&x==1)block=ConjugatePatternProviderRegistration.BLOCK.get();
            else if(y==0||y==6||(Math.abs(x)==3&&(d==0||d==6)))block=ConstraintCubeRegistration.TIME.get();
            else if(Math.abs(x)==3||d==0||d==6)block=PolishedCrystalRegistration.GLASS_BLOCK.get();
            else if(x%2==0&&d%2==1)block=((x+2)/2+(d-1)/2)%2==0?Ae2ts.TIME_CRYSTAL_BLOCK.get():LuxCrystalBlockRegistration.BLOCK.get();
            else block=Blocks.AIR;
            result.add(new Cell(x,y,d,block));
        }
        return cells=List.copyOf(result);
    }
    public static Map<Block,Integer> materials(){
        var result=new LinkedHashMap<Block,Integer>();
        for(var cell:cells())if(cell.block()!=Blocks.AIR)result.merge(cell.block(),1,Integer::sum);
        return Collections.unmodifiableMap(result);
    }
    public static boolean loaded(Level level,BlockPos origin,Direction facing){
        for(int x:new int[]{-3,3})for(int d:new int[]{0,6})if(!level.hasChunkAt(new Cell(x,0,d,Blocks.AIR).at(origin,facing)))return false;
        return !level.isOutsideBuildHeight(origin)&&!level.isOutsideBuildHeight(origin.above(6));
    }
    public static boolean matches(Level level,BlockPos origin,Direction facing){
        if(!loaded(level,origin,facing))return false;
        for(var cell:cells())if(!matchesCell(level,origin,facing,cell))return false;
        return provider(level,origin,facing,-1)!=null||provider(level,origin,facing,1)!=null;
    }
    public static boolean inlet(Cell c){return Math.abs(c.x)==1&&c.y==0&&c.depth==0;}
    public static boolean matchesCell(Level level,BlockPos origin,Direction facing,Cell c){
        var state=level.getBlockState(c.at(origin,facing));
        if(inlet(c))return state.is(ConstraintCubeRegistration.TIME.get())||StructureProviders.isProvider(state);
        return c.block==Blocks.AIR?state.isAir():state.is(c.block);
    }
    public static appeng.blockentity.crafting.PatternProviderBlockEntity provider(Level level,BlockPos origin,Direction facing,int side){
        var pos=origin.relative(facing.getCounterClockWise(),side);
        return StructureProviders.loadedEntity(level,pos) instanceof appeng.blockentity.crafting.PatternProviderBlockEntity be
            &&StructureProviders.isProvider(be.getBlockState())&&!be.isRemoved()?be:null;
    }
    public static List<Cell> buildCells(Level level,BlockPos origin,Direction facing){
        boolean left=provider(level,origin,facing,-1)!=null;
        var result=new ArrayList<Cell>();
        for(var c:cells()){
            if(!inlet(c)){result.add(c);continue;}
            var existing=provider(level,origin,facing,c.x);
            result.add(new Cell(c.x,c.y,c.depth,existing!=null?existing.getBlockState().getBlock():c.x==1&&!left?ConjugatePatternProviderRegistration.BLOCK.get():ConstraintCubeRegistration.TIME.get()));
        }
        return result;
    }
    public static boolean contains(BlockPos origin,Direction facing,BlockPos pos){
        var offset=pos.subtract(origin);var right=facing.getCounterClockWise();var back=facing.getOpposite();
        int x=offset.getX()*right.getStepX()+offset.getZ()*right.getStepZ();
        int d=offset.getX()*back.getStepX()+offset.getZ()*back.getStepZ();
        return x>=-3&&x<=3&&d>=0&&d<=6&&offset.getY()>=0&&offset.getY()<=6;
    }
    public static FactoryBlockEntity owner(appeng.blockentity.crafting.PatternProviderBlockEntity provider){
        var level=provider.getLevel();if(level==null||level.isClientSide||provider.isRemoved()||!StructureProviders.isProvider(provider.getBlockState()))return null;
        for(var facing:Direction.Plane.HORIZONTAL)for(int side:new int[]{-1,1}){
            var pos=provider.getBlockPos().relative(facing.getCounterClockWise(),-side);
            if(StructureProviders.loadedEntity(level,pos) instanceof FactoryBlockEntity factory
                    &&factory.facing()==facing&&factory.formed())return factory;
        }
        return null;
    }
    private FactoryStructure(){}
}
