package org.ae2ts.ae2ts.block;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.Ae2ts;

public final class PhotoelectricStructure {
    public record Cell(int x, int y, int depth, Block block) {
        public BlockPos at(BlockPos origin, Direction facing) {
            return position(origin, facing, x, y, depth);
        }
    }
    public static BlockPos position(BlockPos origin, Direction facing, int x, int y, int depth) {
        var right = facing.getCounterClockWise();
        return origin.offset(right.getStepX()*x-facing.getStepX()*depth, y,
                right.getStepZ()*x-facing.getStepZ()*depth);
    }
    public static List<Cell> cells() { return Blueprint.CELLS; }
    private static final class Blueprint {
        static final List<Cell> CELLS = create();
        private static List<Cell> create() {
            var result = new ArrayList<Cell>();
            for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int d=0;d<=6;d++) {
                int edges=(Math.abs(x)==3?1:0)+(Math.abs(y)==3?1:0)+(d==0||d==6?1:0);
                if(edges==0)continue;
                Block block=x==0&&y==0&&d==0?Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get():
                        edges>=2?ConstraintCubeRegistration.TIME.get():PolishedCrystalRegistration.GLASS_BLOCK.get();
                result.add(new Cell(x,y,d,block));
            }
            return List.copyOf(result);
        }
    }
    public static Map<Block,Integer> materials() {
        var result=new LinkedHashMap<Block,Integer>();
        for(var c:cells())result.merge(c.block(),1,Integer::sum);
        return result;
    }
    public static boolean loaded(Level level,BlockPos origin,Direction facing) {
        if(!facing.getAxis().isHorizontal())return false;
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int d=0;d<=6;d++) {
            var p=position(origin,facing,x,y,d);
            if(level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)||!level.hasChunkAt(p))return false;
        }
        return true;
    }
    public static Iterable<BlockPos> aperture(BlockPos origin,Direction facing) {
        var result=new ArrayList<BlockPos>(125);
        for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)for(int d=1;d<=5;d++)result.add(position(origin,facing,x,y,d));
        return result;
    }
    public static boolean matches(Level level,BlockPos origin,Direction facing) {
        if(!loaded(level,origin,facing))return false;
        var core=level.getBlockState(origin);
        if(!core.is(Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get())||core.getValue(PhotoelectricIrradiationControllerBlock.FACING)!=facing)return false;
        for(var cell:cells())if(!level.getBlockState(cell.at(origin,facing)).is(cell.block()))return false;
        for(var p:aperture(origin,facing))if(!level.getBlockState(p).isAir())return false;
        return true;
    }
    private PhotoelectricStructure() {}
}
