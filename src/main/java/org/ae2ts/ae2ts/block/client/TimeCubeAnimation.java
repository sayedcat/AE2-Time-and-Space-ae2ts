package org.ae2ts.ae2ts.block.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.joml.Matrix3d;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

public final class TimeCubeAnimation {
    public static final double RUN_SECONDS = 26, REST_SECONDS = 15, CYCLE_SECONDS = 41;
    public static final double CUBIE_SIDE = 5.1319730769222;
    private static final double TAU = Math.PI * 2, PITCH = 12.3, SCALE = .450173076923;
    private static final Matrix3d TILT = new Matrix3d(
            .819151558012767, .5299192642332049, -.21949099844821685,
            -.38511255023768654, .7917211032998561, .4742003988179301,
            .4250635818964991, -.303913257335374, .852618134548592);
    private static final List<Grid> GRIDS = new ArrayList<>();
    private static final int[] NODE = new int[27], LAST_EDGE = new int[27];
    public static final int[] PROJECTION_NODES = new int[16];
    private record Grid(int id, int x, int y, int z) {
        int group() { return x*x + y*y + z*z; }
        Vector3d local() { return new Vector3d(x*PITCH,y*PITCH,z*PITCH); }
    }
    public record Pose(Vector3f position, Quaternionf rotation, double side, boolean cyan) { }
    public record Frame(List<Pose> cubies, double guideOpacity, boolean resting, double phaseSeconds) { }
    private record Projection(Vector3d point, double depth) { }
    static {
        Arrays.fill(NODE,-1);Arrays.fill(LAST_EDGE,-1);
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)GRIDS.add(new Grid(GRIDS.size(),x,y,z));
        var corners=GRIDS.stream().filter(g->g.group()==3).toList();
        var edges=GRIDS.stream().filter(g->g.group()==2).toList();
        for(int i=0;i<16;i++) {
            int id=i<8?corners.get(i).id():edges.get(i-8).id();
            NODE[id]=i;PROJECTION_NODES[i]=id;
        }
        for(int i=8;i<12;i++)LAST_EDGE[edges.get(i).id()]=i-8;
    }
    public static Frame sample(double seconds) {
        double phase=((seconds%CYCLE_SECONDS)+CYCLE_SECONDS)%CYCLE_SECONDS;
        boolean resting=phase>=RUN_SECONDS;
        double t=Math.min(phase,RUN_SECONDS),u=Math.clamp((phase-RUN_SECONDS)/REST_SECONDS,0,1);
        double breath=resting?Math.pow((1-Math.cos(TAU*u*3))*.5,2):0;
        var result=new ArrayList<Pose>(27);
        for(var c:GRIDS) {
            Vector3d q=c.local();Matrix3d spin=new Matrix3d();
            if(resting)q.mul(1+.08*breath);
            else if(c.id()==13) {
                if(t>5&&t<22)spin=new Matrix3d(TILT).transpose().mul(new Matrix3d().rotationY(TAU*ease(5,22,t))).mul(TILT);
            } else if(t>1.8&&t<26) {
                double release=ease(1.8,5,t),fold=ease(5,9,t),align=ease(13,22,t),close=ease(22,26,t);
                int g=c.group();double theta=(t-5)*(.20+g*.045)+c.id()*.09,layer=g==3?30:g==2?24:17;
                var folded=rotate4(c.x()*layer,c.y()*layer,c.z()*layer,Math.sin(theta)*24*(g==3?1:-1),theta,theta*.72);
                q=new Matrix3d().rotationZ(theta*.08).rotateY(theta*.12).transform(folded.point().mul(125/(125-folded.depth())));
                q.add(0,Math.sin(theta*1.7+(c.id()%3-1)*.16)*3,0);
                q=orbit(c,t).lerp(q,fold);
                q.lerp(c.local().mul(1.12),align).lerp(c.local(),close);
                q=c.local().lerp(q,release);
                double weight=release*(1-align);
                double ax=theta*.12*fold,ay=(t-5)*.10*(1-fold)+theta*.18*fold,az=(t-5)*.08*(1-fold);
                spin.rotationY(ay*weight).rotateX(ax*weight).rotateZ(az*weight);
            }
            Vector3d position=new Matrix3d(TILT).transform(q.mul(SCALE));
            Quaternionf orientation=new Quaternionf().setFromNormalized(new Matrix3d(TILT).mul(spin));
            // This opaque center also encloses the real 3x3x3 trigger during disassembly.
            double side=CUBIE_SIDE*(1+.012*breath)*(c.id()==13?1.025:1);
            result.add(new Pose(new Vector3f((float)position.x,(float)position.y,(float)position.z),orientation,side,Math.floorMod(c.x()+c.y()+c.z()+3,2)==0));
        }
        double guides=resting?0:ease(4,6,t)*(1-ease(13.8,15,t))*.25;
        return new Frame(List.copyOf(result),guides,resting,phase);
    }
    private static Vector3d orbit(Grid c,double t) {
        double x,y,z,w;
        int node=NODE[c.id()];
        if(node>=0){x=(node&1)!=0?29:-29;y=(node&2)!=0?29:-29;z=(node&4)!=0?29:-29;w=(node&8)!=0?-23:23;}
        else if(c.group()==1){x=c.x()*56;y=c.y()*56;z=c.z()*56;w=0;}
        else{double angle=LAST_EDGE[c.id()]*Math.PI/2;x=42*Math.cos(angle);y=0;z=42*Math.sin(angle);w=0;}
        var projected=rotate4(x,y,z,w,(t-5)*.28,Math.sin((t-5)*.12)*.52);
        return new Matrix3d().rotationZ((t-5)*.08).rotateY((t-5)*.10)
                .transform(projected.point().mul(125/(125-projected.depth())));
    }
    private static Projection rotate4(double x,double y,double z,double w,double a,double b) {
        double next=x*Math.cos(a)-w*Math.sin(a);w=x*Math.sin(a)+w*Math.cos(a);x=next;
        next=y*Math.cos(b)-w*Math.sin(b);w=y*Math.sin(b)+w*Math.cos(b);
        return new Projection(new Vector3d(x,next,z),w);
    }
    private static double ease(double a,double b,double x) {
        double t=Math.clamp((x-a)/(b-a),0,1);return t*t*t*(10+t*(-15+t*6));
    }
    private TimeCubeAnimation() { }
}
