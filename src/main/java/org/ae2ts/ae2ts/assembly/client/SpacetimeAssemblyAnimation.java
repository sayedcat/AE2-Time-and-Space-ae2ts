package org.ae2ts.ae2ts.assembly.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SpacetimeAssemblyAnimation {
    public static final double CYCLE_SECONDS=6;
    public static final int SAMPLE_RATE=30,CACHE_LIMIT=16;
    private static final int CYAN=0x72d9e8,LIGHT=0xe4fcff;
    public record Point(double x,double y,double z){}
    public record Quad(Point a,Point b,Point c,Point d,int color,float alpha){}
    private static final Map<Integer,List<Quad>> CACHE=new LinkedHashMap<>(CACHE_LIMIT,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,List<Quad>> entry){return size()>CACHE_LIMIT;}
    };
    private static double smooth(double t){t=Math.clamp(t,0,1);return t*t*(3-2*t);}
    public static List<Quad> sampleCached(double seconds){
        int frame=(int)Math.floor(((seconds%CYCLE_SECONDS+CYCLE_SECONDS)%CYCLE_SECONDS)*SAMPLE_RATE);
        synchronized(CACHE){return CACHE.computeIfAbsent(frame,k->sample(k/(double)SAMPLE_RATE));}
    }
    public static int cachedFrames(){synchronized(CACHE){return CACHE.size();}}
    public static List<Quad> sample(double seconds){
        double t=(seconds%CYCLE_SECONDS+CYCLE_SECONDS)%CYCLE_SECONDS;
        double gather=smooth(t/1.8),scan=smooth((t-1.6)/2.4),alpha=1-smooth((t-4.9)/1.1),extent=4.9-gather*1.6;
        var out=new ArrayList<Quad>();
        for(int sx:new int[]{-1,1})for(int sz:new int[]{-1,1}){
            double x=8+sx*extent,z=8+sz*extent;
            box(out,x-.07,6.4,z-.07,x+.07,9.6,z+.07,CYAN,.75*alpha);
            box(out,Math.min(x,x-sx*.8),6.4,z-.07,Math.max(x,x-sx*.8),6.52,z+.07,LIGHT,.8*alpha);
        }
        for(int x=0;x<3;x++)for(int y=0;y<3;y++)for(int z=0;z<3;z++){
            int index=y*9+x*3+z;double appear=smooth((scan*32-index)/3)*alpha;
            if(appear>.01){
                double a=5.4+x*1.8,b=5.4+y*1.8,c=5.4+z*1.8;
                box(out,a,b,c,a+1.64,b+1.64,c+1.64,(x+y+z)%3==0?LIGHT:CYAN,appear*.9);
            }
        }
        double scanY=4.5+7*scan;
        if(t<4.4){
            out.add(new Quad(new Point(4.3,scanY,4.3),new Point(11.7,scanY,4.3),new Point(11.7,scanY,11.7),new Point(4.3,scanY,11.7),CYAN,(float)(.16*alpha)));
            for(int i=0;i<5;i++)box(out,4.5,scanY-.025,4.5+i*1.4,11.5,scanY+.025,4.55+i*1.4,LIGHT,.75*alpha);
        }
        for(int x:new int[]{3,13}){
            double y=3.8+(t/2%1)*8.2;
            box(out,x-.08,y,3,x+.08,y+.42,3.14,LIGHT,alpha);
        }
        return List.copyOf(out);
    }
    private static void box(List<Quad> out,double x,double y,double z,double X,double Y,double Z,int color,double alpha){
        Point a=new Point(x,y,z),b=new Point(x,Y,z),c=new Point(X,Y,z),d=new Point(X,y,z);
        Point e=new Point(x,y,Z),f=new Point(x,Y,Z),g=new Point(X,Y,Z),h=new Point(X,y,Z);
        float opacity=(float)alpha;
        out.add(new Quad(a,b,c,d,color,opacity));out.add(new Quad(e,h,g,f,color,opacity));
        out.add(new Quad(a,d,h,e,color,opacity));out.add(new Quad(b,f,g,c,color,opacity));
        out.add(new Quad(a,e,f,b,color,opacity));out.add(new Quad(d,c,g,h,color,opacity));
    }
    private SpacetimeAssemblyAnimation(){}
}
