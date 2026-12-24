package org.ae2ts.ae2ts.spatial;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class SpatialMotion {
    public record Key(double u,double[] pos,double[] q,double[] posVelocity,double[] qVelocity){}
    public record Check(double time,double[] matrix){}
    public record Part(String name,int[][] cells,double[] center,Key[] keys,Check[] checks){}
    public record Definition(double duration,double[] bounds,List<Part> parts){}
    private static final Definition DATA=load();
    public static Definition definition(){return DATA;}
    private static Definition load(){
        try(var in=SpatialMotion.class.getResourceAsStream("/assets/ae2ts/structure_animations/spatial_tri_axis.json")){
            if(in==null)throw new IllegalStateException("Missing spatial motion");
            return new Gson().fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Definition.class);
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    private static double hermite(double a,double b,double va,double vb,double t,double h){
        double t2=t*t,t3=t2*t;
        return (2*t3-3*t2+1)*a+(t3-2*t2+t)*h*va+(-2*t3+3*t2)*b+(t3-t2)*h*vb;
    }
    public static Matrix4f pose(Part part,double seconds){
        return pose(part,seconds,new Matrix4f(),new Quaternionf());
    }
    /** Reuses the render thread's matrices and quaternion; no per-frame geometry or array allocation. */
    public static Matrix4f pose(Part part,double seconds,Matrix4f target,Quaternionf rotation){
        double u=Math.clamp(seconds/DATA.duration(),0,1);var keys=part.keys();int i=0;
        while(i<keys.length-2&&u>keys[i+1].u())i++;
        var a=keys[i];var b=keys[i+1];double h=b.u()-a.u(),t=Math.clamp((u-a.u())/h,0,1);
        float x=(float)hermite(a.pos()[0],b.pos()[0],a.posVelocity()[0],b.posVelocity()[0],t,h);
        float y=(float)hermite(a.pos()[1],b.pos()[1],a.posVelocity()[1],b.posVelocity()[1],t,h);
        float z=(float)hermite(a.pos()[2],b.pos()[2],a.posVelocity()[2],b.posVelocity()[2],t,h);
        rotation.set((float)hermite(a.q()[0],b.q()[0],a.qVelocity()[0],b.qVelocity()[0],t,h),
                (float)hermite(a.q()[1],b.q()[1],a.qVelocity()[1],b.qVelocity()[1],t,h),
                (float)hermite(a.q()[2],b.q()[2],a.qVelocity()[2],b.qVelocity()[2],t,h),
                (float)hermite(a.q()[3],b.q()[3],a.qVelocity()[3],b.qVelocity()[3],t,h)).normalize();
        var c=part.center();
        return target.translation(x,y,z).rotate(rotation).translate((float)-c[0],(float)-c[1],(float)-c[2]);
    }
    public static double loopTime(double seconds){return Math.max(0,seconds)%DATA.duration();}
    public static List<Matrix4f> sample(double seconds){
        double time=loopTime(seconds);
        return DATA.parts().stream().map(p->pose(p,time)).toList();
    }
    private SpatialMotion(){}
}
