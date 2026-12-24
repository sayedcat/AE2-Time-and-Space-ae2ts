package org.ae2ts.ae2ts.vector;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class VectorFaceGeometry {
    public static final int CYAN=0xA048E0E8, WHITE=0xB0FFFFFF;
    public record Mark(List<Integer> ports,BlockPos position,Direction face,float[] surface,float[] inputHalf,float[] outputHalf,float[] blueFrame,float[] whiteFrame){}
    private record Face(BlockPos position,Direction side){}
    private VectorFaceGeometry(){}
    public static List<Mark> create(BlockPos origin,List<VectorConnections.Port> ports){
        var grouped=new LinkedHashMap<Face,List<Integer>>();
        for(var port:ports)if(port.connected()){
            grouped.computeIfAbsent(new Face(port.target(),port.targetFace()),k->new ArrayList<>()).add(port.number());
        }
        return grouped.entrySet().stream().map(entry->{
            var face=entry.getKey();
            return new Mark(List.copyOf(entry.getValue()),face.position(),face.side(),
                    surface(origin,face,-.48,.48),surface(origin,face,-.48,0),surface(origin,face,0,.48),
                    frame(origin,face.position(),face.side(),false),frame(origin,face.position(),face.side(),true));
        }).toList();
    }
    public static int directions(Mark mark,java.util.function.IntFunction<VectorConnections.Settings> settings,java.util.function.IntPredicate visible){
        int result=0;
        for(int port:mark.ports())if(visible.test(port)){
            var mode=settings.apply(port);
            if(mode.inputEnabled())result|=1;
            if(mode.outputEnabled())result|=2;
        }
        return result;
    }
    private static float[] surface(BlockPos origin,Face face,double left,double right){
        var normal=Vec3.atLowerCornerOf(face.side().getNormal());
        var u=face.side().getAxis()==Direction.Axis.Y?new Vec3(1,0,0):normal.cross(new Vec3(0,1,0));
        var v=normal.cross(u);
        var center=Vec3.atCenterOf(face.position()).subtract(Vec3.atLowerCornerOf(origin)).add(normal.scale(.503));
        var vertices=new float[4*3];int i=0;
        for(var xy:new double[][]{{left,-.48},{right,-.48},{right,.48},{left,.48}}){
            var point=center.add(u.scale(xy[0])).add(v.scale(xy[1]));
            vertices[i++]=(float)point.x;vertices[i++]=(float)point.y;vertices[i++]=(float)point.z;
        }
        return vertices;
    }
    public static float[] frame(BlockPos origin,BlockPos position,Direction side,boolean inner){
        double radius=inner?.31:.39,thickness=inner?.02:.035,inside=radius-thickness;
        var normal=Vec3.atLowerCornerOf(side.getNormal());
        var u=side.getAxis()==Direction.Axis.Y?new Vec3(1,0,0):normal.cross(new Vec3(0,1,0));
        var v=normal.cross(u);
        var center=Vec3.atCenterOf(position).subtract(Vec3.atLowerCornerOf(origin)).add(normal.scale(.504));
        double[][] bands={{-radius,-radius,radius,-inside},{-radius,inside,radius,radius},
                {-radius,-inside,-inside,inside},{inside,-inside,radius,inside}};
        var vertices=new float[48];int i=0;
        for(var band:bands)for(var xy:new double[][]{{band[0],band[1]},{band[2],band[1]},{band[2],band[3]},{band[0],band[3]}}){
            var point=center.add(u.scale(xy[0])).add(v.scale(xy[1]));
            vertices[i++]=(float)point.x;vertices[i++]=(float)point.y;vertices[i++]=(float)point.z;
        }
        return vertices;
    }
}
