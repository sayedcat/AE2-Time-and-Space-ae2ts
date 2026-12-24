package org.ae2ts.ae2ts.injector.client;

import java.util.ArrayList;
import java.util.List;

public final class TimeInjectorAnimation {
    public record Point(double x,double y,double z){}
    public record Quad(Point a,Point b,Point c,Point d,int color,float alpha){}
    private static final int CYAN=0x70d2f4,ICE=0xd4f7ff;
    private static final java.util.Map<Integer,List<Quad>> CACHE=new java.util.LinkedHashMap<>(32,.75f,true){
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<Integer,List<Quad>> e){return size()>32;}
    };
    public static List<Quad> sampleCached(double seconds,int cards){
        int frame=(int)Math.floor(((seconds%6)+6)%6*60),key=cards*360+frame;
        synchronized(CACHE){return CACHE.computeIfAbsent(key,k->List.copyOf(sample(frame/60.0,cards)));}
    }
    private static double smooth(double t){t=Math.clamp(t,0,1);return t*t*(3-2*t);}
    private static void face(List<Quad> q,Point a,Point b,Point c,Point d,int color,double alpha){q.add(new Quad(a,b,c,d,color,(float)alpha));}
    private static Point rotate(double a,double b,double y,double turn){return new Point(8+a*Math.cos(turn)-b*Math.sin(turn),y,8+a*Math.sin(turn)+b*Math.cos(turn));}
    private static void ring(List<Quad> q,double y,double r,double turn,double alpha){
        double[][] c={{-r,-r},{r,-r},{r,r},{-r,r}};
        for(int i=0;i<4;i++){var a=c[i];var b=c[(i+1)%4];face(q,rotate(a[0],a[1],y,turn),rotate(b[0],b[1],y,turn),rotate(b[0]*.92,b[1]*.92,y,turn),rotate(a[0]*.92,a[1]*.92,y,turn),i%2==1?ICE:CYAN,alpha);}
    }
    private static void box(List<Quad> q,double x,double y,double z,double X,double Y,double Z,int color,double alpha){
        var a=new Point(x,y,z);var b=new Point(X,y,z);var c=new Point(X,Y,z);var d=new Point(x,Y,z);
        var e=new Point(x,y,Z);var f=new Point(X,y,Z);var g=new Point(X,Y,Z);var h=new Point(x,Y,Z);
        face(q,a,b,c,d,color,alpha);face(q,e,h,g,f,color,alpha);face(q,a,e,f,b,color,alpha);face(q,d,c,g,h,color,alpha);face(q,a,d,h,e,color,alpha);face(q,b,f,g,c,color,alpha);
    }
    public static List<Quad> sample(double seconds,int cards){
        var q=new ArrayList<Quad>(96);double t=((seconds%6)+6)%6;
        double envelope=smooth(t/.7)*(1-smooth((t-5.2)/.8)),baseline=Math.max(0,cards-1)*.13;
        double fade=baseline+(1-baseline)*envelope,converge=smooth((t-1.3)/2.2),collapse=smooth((t-3.6)/1.1);
        for(int i=0;i<3;i++){
            double distance=(2.65-i*.65)*(1-converge),r=(2.4+i*.45)*(1-.78*collapse),a=.28+i*.17;
            for(int sign:new int[]{-1,1})ring(q,8+sign*distance-collapse*3.5,r,sign*(t*.35+i*.13),fade*a);
        }
        for(int i=0;i<8;i++){
            double p=(t*.55+i/8.0)%1,y=11.5-p*7,x=i%2==1?11.6:4.4,z=i%4<2?5:11;
            box(q,x-.09,y-.24,z-.09,x+.09,y+.24,z+.09,i%3!=0?CYAN:ICE,.65*fade);
        }
        if(collapse>0){double y=8-3.5*collapse,r=.24+.1*Math.sin(t*12);box(q,8-r,y-r,8-r,8+r,y+r,8+r,ICE,fade);ring(q,4.15,1+collapse*2.9,0,Math.sin(collapse*Math.PI)*.7*fade);}
        return q;
    }
    private TimeInjectorAnimation(){}
}
