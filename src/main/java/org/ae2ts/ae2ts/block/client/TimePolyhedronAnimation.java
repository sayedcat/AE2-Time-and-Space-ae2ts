package org.ae2ts.ae2ts.block.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.joml.Quaternionf;

public final class TimePolyhedronAnimation {
    public static final double STARTUP_SECONDS=6, CYCLE_SECONDS=72, RING_SECONDS=96, RADIUS=12;
    public static final double STEP_SECONDS=12, HOLD_SECONDS=2, SUB_CYCLE_SECONDS=10;
    public static final int SAMPLE_RATE=30, CACHE_LIMIT=12;
    public static final int CURVED_EDGE_SEGMENTS=4, CURVED_FACE_DEPTH=2;
    private static final int[] SEQUENCE={0,1,2,3,2,1};
    private static final double[] INSETS={1,.992,.978,.950,.941,0};
    private static final int[] COLORS={0xa4bcc7,0xe3cc96,0xf6fafb,0x9bdee8,0xfbfdff};
    // A whole cycle of curved meshes would retain millions of triangles.
    private static final Map<Integer,Frame> SAMPLE_CACHE=new LinkedHashMap<>(CACHE_LIMIT,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,Frame> entry){return size()>CACHE_LIMIT;}
    };
    public record Point(double x,double y,double z) {
        public Point add(Point b){return new Point(x+b.x,y+b.y,z+b.z);}
        public Point sub(Point b){return new Point(x-b.x,y-b.y,z-b.z);}
        public Point mul(double s){return new Point(x*s,y*s,z*s);}
        public double dot(Point b){return x*b.x+y*b.y+z*b.z;}
        public Point cross(Point b){return new Point(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x);}
        public double length(){return Math.sqrt(dot(this));}
        public Point normal(){double length=length();return length>1e-12?mul(1/length):new Point(0,1,0);}
    }
    public record Face(List<Point> points,Point normal,Point center,Point u,Point v,double radius) {}
    public record DrawVertex(Point point,float u,float v) {}
    public record Triangle(DrawVertex a,DrawVertex b,DrawVertex c,Point normal,int color) {}
    public record DrawFace(Point normal,List<Triangle> surface,List<Triangle> edge) {}
    public record Frame(List<Face> faces,List<Point> vertices,int from,int to,double blend,double phase,
                        double subAnimation,List<DrawFace> mesh) {}
    private static final Point Y=new Point(0,1,0);
    private static final List<List<Face>> SHAPES=shapes();
    private static final Frame[] REST=new Frame[4];
    static {for(int i=0;i<4;i++)REST[i]=frame(SHAPES.get(i),i,i,0,0,0);}

    private static List<List<Face>> shapes(){
        double r=RADIUS/Math.sqrt(3),phi=(1+Math.sqrt(5))/2;
        var cubeVertices=new ArrayList<Point>();var tetraVertices=new ArrayList<Point>();
        var octNormals=new ArrayList<Point>();
        for(int x:new int[]{-1,1})for(int y:new int[]{-1,1})for(int z:new int[]{-1,1}){
            var p=new Point(x*r,y*r,z*r);cubeVertices.add(p);octNormals.add(new Point(x,y,z).normal());
            if(x*y*z<0)tetraVertices.add(p);
        }
        var cubeNormals=List.of(new Point(1,0,0),new Point(-1,0,0),Y,new Point(0,-1,0),new Point(0,0,1),new Point(0,0,-1));
        var octVertices=cubeNormals.stream().map(n->n.mul(RADIUS)).toList();
        var dodecaVertices=new ArrayList<>(cubeVertices);var dodecaNormals=new ArrayList<Point>();
        for(int a:new int[]{-1,1})for(int b:new int[]{-1,1}){
            dodecaVertices.add(new Point(0,a*r*phi,b*r/phi));
            dodecaVertices.add(new Point(a*r*phi,b*r/phi,0));
            dodecaVertices.add(new Point(b*r/phi,0,a*r*phi));
            dodecaNormals.add(new Point(0,a,b*phi).normal());
            dodecaNormals.add(new Point(a,b*phi,0).normal());
            dodecaNormals.add(new Point(b*phi,0,a).normal());
        }
        var tetraNormals=octNormals.stream().filter(n->n.x*n.y*n.z>0).toList();
        var base=new Point(-1,-1,1).normal();var target=new Point(0,-1,0);
        var axis=base.cross(target).normal();double angle=Math.acos(base.dot(target));
        var tetra=hull(tetraVertices,tetraNormals).stream().map(f->face(f.points.stream().map(p->turn(p,axis,angle)).toList(),turn(f.normal,axis,angle))).toList();
        return List.of(tetra,hull(cubeVertices,cubeNormals),hull(octVertices,octNormals),hull(dodecaVertices,dodecaNormals));
    }
    private static List<Face> hull(List<Point> points,List<Point> normals){
        var result=new ArrayList<Face>();
        for(var normal:normals){
            double bound=points.stream().mapToDouble(normal::dot).max().orElseThrow();
            result.add(sortedFace(points.stream().filter(p->Math.abs(normal.dot(p)-bound)<1e-7).toList(),normal));
        }
        return List.copyOf(result);
    }
    private static Face sortedFace(List<Point> points,Point normal){
        var center=average(points);var u=normal.cross(Math.abs(normal.y)<.9?Y:new Point(1,0,0)).normal();var v=normal.cross(u);
        var sorted=new ArrayList<>(points);
        sorted.sort(Comparator.comparingDouble(p->Math.atan2(p.sub(center).dot(v),p.sub(center).dot(u))));
        return face(sorted,normal);
    }
    private static Point average(List<Point> points){
        var sum=new Point(0,0,0);for(var p:points)sum=sum.add(p);return sum.mul(1.0/points.size());
    }
    private static Face face(List<Point> points,Point normal){
        var center=average(points);var u=normal.cross(Math.abs(normal.y)<.9?Y:new Point(1,0,0)).normal();
        double radius=points.stream().mapToDouble(p->p.sub(center).length()).max().orElse(0);
        return new Face(List.copyOf(points),normal,center,u,normal.cross(u),radius);
    }
    private static List<Point> unique(List<Point> points){
        var result=new ArrayList<Point>();
        for(var p:points)if(result.stream().noneMatch(q->p.sub(q).length()<1e-7))result.add(p);
        return List.copyOf(result);
    }
    public static List<Face> morph(int from,int to,double blend){
        if(blend<=1e-7)return SHAPES.get(from);if(blend>=1-1e-7)return SHAPES.get(to);
        double s=smooth(blend);var normals=new ArrayList<Point>();
        for(int shape:new int[]{from,to})for(var f:SHAPES.get(shape))
            if(normals.stream().noneMatch(n->n.dot(f.normal)>.99999))normals.add(f.normal);
        var start=SHAPES.get(from).stream().flatMap(f->f.points.stream()).toList();
        var end=SHAPES.get(to).stream().flatMap(f->f.points.stream()).toList();
        List<Face> shell=SHAPES.get(1).stream().map(f->face(f.points.stream().map(p->p.mul(6)).toList(),f.normal)).toList();
        for(var n:normals){
            double bound=(1-s)*start.stream().mapToDouble(n::dot).max().orElseThrow()+s*end.stream().mapToDouble(n::dot).max().orElseThrow();
            var next=new ArrayList<Face>();var cap=new ArrayList<Point>();
            for(var f:shell){
                var points=new ArrayList<Point>();
                for(int j=0;j<f.points.size();j++){
                    var a=f.points.get(j);var b=f.points.get((j+1)%f.points.size());double da=n.dot(a)-bound,db=n.dot(b)-bound;
                    if(da<=1e-9)points.add(a);
                    if(da< -1e-9&&db>1e-9||da>1e-9&&db< -1e-9){var p=a.add(b.sub(a).mul(da/(da-db)));points.add(p);cap.add(p);}
                    else if(Math.abs(da)<=1e-9)cap.add(a);
                }
                var clean=unique(points);if(clean.size()>=3)next.add(face(clean,f.normal));
            }
            var clean=unique(cap);if(clean.size()>=3)next.add(sortedFace(clean,n));shell=next;
        }
        return List.copyOf(shell);
    }
    public static Frame sampleCached(double seconds){
        int index=(int)Math.floor(phase(seconds)*SAMPLE_RATE);
        synchronized(SAMPLE_CACHE){return SAMPLE_CACHE.computeIfAbsent(index,k->sample(STARTUP_SECONDS+k/(double)SAMPLE_RATE));}
    }
    public static int cachedFrames(){synchronized(SAMPLE_CACHE){return SAMPLE_CACHE.size();}}
    private static double phase(double seconds){double t=Math.max(0,seconds-STARTUP_SECONDS);return t%CYCLE_SECONDS;}
    public static Frame sample(double seconds){
        double phase=phase(seconds);int step=(int)(phase/STEP_SECONDS),from=SEQUENCE[step],to=SEQUENCE[(step+1)%SEQUENCE.length];
        double local=phase-step*STEP_SECONDS,blend=Math.clamp((local-HOLD_SECONDS)/SUB_CYCLE_SECONDS,0,1);
        if(blend==0){var rest=REST[from];return new Frame(rest.faces,rest.vertices,from,to,0,phase,0,rest.mesh);}
        double u=smooth(blend),amount=16*u*u*(1-u)*(1-u);
        return frame(morph(from,to,blend),from,to,blend,phase,amount);
    }
    public static Point deform(Point p,int from,int to,double blend){
        double u=smooth(blend),a=16*u*u*(1-u)*(1-u);var q=p.mul(1/RADIUS);
        if(from==1&&to==2||from==2&&to==1){
            boolean forward=from==1;double stretch=Math.exp((forward?.10:-.10)*a);
            return turn(new Point(q.x/Math.sqrt(stretch),q.y*stretch,q.z/Math.sqrt(stretch)),Y,(forward?1:-1)*Math.PI/2*u).mul(RADIUS);
        }
        if(from==2&&to==3){
            double width=1-.088*a*(1-q.y*q.y);
            return turn(new Point(q.x*width,q.y*(1+.112*a),q.z*width),Y,q.y*a*(.66+.20*Math.sin(2*Math.PI*u))).mul(RADIUS);
        }
        if(from==3&&to==2){
            double y=q.y/q.length(),latitude=1-y*y,longitude=Math.atan2(q.z,q.x);
            return p.mul(1+.0684*a*Math.cos(3*longitude-2*Math.PI*u)*latitude*latitude+.025*a*Math.sin(Math.PI*u));
        }
        return p;
    }
    private static Frame frame(List<Face> faces,int from,int to,double blend,double phase,double action){
        UnaryOperator<Point> transform=deformation(from,to,blend);
        boolean curved=blend>0&&(from==3||from==2&&to==3);
        var mesh=new ArrayList<DrawFace>();
        for(var f:faces){
            var triangles=new ArrayList<Triangle>();
            for(int j=0;j<f.points.size();j++){
                var a=f.points.get(j);var b=f.points.get((j+1)%f.points.size());int segments=curved?CURVED_EDGE_SEGMENTS:1;
                for(int k=0;k<INSETS.length-2;k++)for(int segment=0;segment<segments;segment++){
                    double s=segment/(double)segments,t=(segment+1.0)/segments;
                    var u=a.mul(1-s).add(b.mul(s));var v=a.mul(1-t).add(b.mul(t));
                    var p=inset(f,u,INSETS[k]);var q=inset(f,v,INSETS[k]);
                    var r=inset(f,v,INSETS[k+1]);var z=inset(f,u,INSETS[k+1]);
                    triangle(triangles,p,q,r,COLORS[k],0,transform);triangle(triangles,p,r,z,COLORS[k],0,transform);
                }
                triangle(triangles,f.center,inset(f,a,INSETS[4]),inset(f,b,INSETS[4]),COLORS[4],curved?CURVED_FACE_DEPTH:0,transform);
            }
            mesh.add(new DrawFace(f.normal,List.copyOf(triangles),List.of()));
        }
        var moved=faces.stream().map(f->face(f.points.stream().map(transform).toList(),f.normal)).toList();
        return new Frame(moved,unique(moved.stream().flatMap(f->f.points.stream()).toList()),from,to,blend,phase,action,List.copyOf(mesh));
    }
    /** Hoist shared trigonometry and avoid temporary vectors for every subdivided vertex. */
    private static UnaryOperator<Point> deformation(int from,int to,double blend){
        double u=smooth(blend),a=16*u*u*(1-u)*(1-u);
        if(from==1&&to==2||from==2&&to==1){
            int direction=from==1?1:-1;double stretch=Math.exp(direction*.10*a),root=Math.sqrt(stretch);
            double angle=direction*Math.PI/2*u,c=Math.cos(angle),s=Math.sin(angle);
            return p->new Point((p.x*c+p.z*s)/root,p.y*stretch,(-p.x*s+p.z*c)/root);
        }
        if(from==2&&to==3){
            double twist=a*(.66+.20*Math.sin(2*Math.PI*u));
            return p->{double y=p.y/RADIUS,width=1-.088*a*(1-y*y),angle=y*twist,c=Math.cos(angle),s=Math.sin(angle);
                return new Point((p.x*c+p.z*s)*width,p.y*(1+.112*a),(-p.x*s+p.z*c)*width);};
        }
        if(from==3&&to==2){
            double phase=2*Math.PI*u,pulse=.025*a*Math.sin(Math.PI*u);
            return p->{double y=p.y/p.length(),latitude=1-y*y;
                double scale=1+.0684*a*Math.cos(3*Math.atan2(p.z,p.x)-phase)*latitude*latitude+pulse;
                return new Point(p.x*scale,p.y*scale,p.z*scale);};
        }
        return UnaryOperator.identity();
    }
    private static Point inset(Face f,Point p,double scale){return f.center.add(p.sub(f.center).mul(scale));}
    private static void triangle(List<Triangle> out,Point a,Point b,Point c,int color,int depth,UnaryOperator<Point> transform){
        if(depth>0){
            var ab=a.add(b).mul(.5);var bc=b.add(c).mul(.5);var ca=c.add(a).mul(.5);
            triangle(out,a,ab,ca,color,depth-1,transform);triangle(out,ab,b,bc,color,depth-1,transform);
            triangle(out,ca,bc,c,color,depth-1,transform);triangle(out,ab,bc,ca,color,depth-1,transform);return;
        }
        a=transform.apply(a);b=transform.apply(b);c=transform.apply(c);
        var n=b.sub(a).cross(c.sub(a));if(n.length()<1e-12)return;
        out.add(new Triangle(new DrawVertex(a,.5f,.5f),new DrawVertex(b,.5f,.5f),new DrawVertex(c,.5f,.5f),n.normal(),color));
    }
    public static Point turn(Point p,Point axis,double angle){
        double c=Math.cos(angle),s=Math.sin(angle);return p.mul(c).add(axis.cross(p).mul(s)).add(axis.mul(axis.dot(p)*(1-c)));
    }
    public static double smooth(double t){t=Math.clamp(t,0,1);return t*t*t*(t*(t*6-15)+10);}
    public static double sweep(double t,double from,double to){return smooth((t-from)/(to-from));}
    public static double rampClock(double t,double duration){
        if(t>=duration)return t-duration/2;double u=Math.max(0,t)/duration;
        return duration*(Math.pow(u,6)-3*Math.pow(u,5)+2.5*Math.pow(u,4));
    }
    public static double surfaceOpacity(double seconds){return sweep(seconds,1.7,5.7);}
    public static double outlineOpacity(double seconds){return sweep(seconds,.15,2)*(1-sweep(seconds,4.8,5.9));}
    public static Quaternionf rotation(double seconds){return new Quaternionf().rotationY((float)(2*Math.PI*rampClock(Math.max(0,seconds-6),3)/216));}
    public static double upperRingAngle(double seconds){return 2*Math.PI*rampClock(seconds,6)/RING_SECONDS;}
    public static double lowerRingAngle(double seconds){return -upperRingAngle(seconds);}
    private TimePolyhedronAnimation(){}
}
