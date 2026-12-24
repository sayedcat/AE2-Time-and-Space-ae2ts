package org.ae2ts.ae2ts.spatial;

public final class SpatialFoldGeometry {
    public static final int VERTICES=32, EDGES=80;
    public static final double PERIOD=72;
    public static void sample(double seconds,boolean inner,double[][] points){
        double phase=seconds%PERIOD;
        double time=inner?-phase*.71+8:phase;
        double radius=inner?20:30+12*(.5-.5*Math.cos(phase*Math.PI/18));
        for(int i=0;i<VERTICES;i++){
            var p=points[i];for(int j=0;j<5;j++)p[j]=(i>>j&1)==0?-1:1;
            rotate(p,0,3,time*.31);rotate(p,1,4,-time*.23);rotate(p,2,3,time*.19);
            rotate(p,0,4,time*.11);rotate(p,1,3,time*.17);
            double d=3.5/(3.5-p[4]),e=3.8/(3.8-p[3]*d);
            double x=p[0]*d*e*radius,y=p[1]*d*e*radius,z=p[2]*d*e*radius;
            double length=Math.sqrt(x*x/(46*46)+y*y/(46*46)+z*z/(33*33));
            double scale=length==0?1:Math.tanh(length)/length;
            p[0]=x*scale;p[1]=y*scale;p[2]=z*scale;
        }
    }
    private static void rotate(double[] p,int a,int b,double angle){double c=Math.cos(angle),s=Math.sin(angle),x=p[a];p[a]=x*c-p[b]*s;p[b]=x*s+p[b]*c;}
    public static double[][] points(){return new double[VERTICES][5];}
    private SpatialFoldGeometry(){}
}
