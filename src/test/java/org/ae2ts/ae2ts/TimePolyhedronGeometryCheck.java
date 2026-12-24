package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation.Point;
import org.ae2ts.ae2ts.block.client.TimeStarRingAnimation;

/** Headless verification of installed geometry, material, startup and persistent arcs. */
public final class TimePolyhedronGeometryCheck {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void closed(TimePolyhedronAnimation.Frame f){
        var edges=new HashMap<String,Integer>();var vertices=new java.util.ArrayList<Point>();
        for(var face:f.faces())for(int j=0;j<face.points().size();j++){
            int a=vertexId(vertices,face.points().get(j)),b=vertexId(vertices,face.points().get((j+1)%face.points().size()));
            String key=Math.min(a,b)+"|"+Math.max(a,b);edges.merge(key,1,Integer::sum);
        }
        check(edges.values().stream().allMatch(n->n==2),"Open or duplicate shell at "+f.phase());
    }
    private static int vertexId(java.util.ArrayList<Point> vertices,Point p){
        for(int i=0;i<vertices.size();i++)if(p.sub(vertices.get(i)).length()<1e-6)return i;
        vertices.add(p);return vertices.size()-1;
    }
    private static double distance(List<Point> a,List<Point> b){
        return a.stream().mapToDouble(p->b.stream().mapToDouble(q->p.sub(q).length()).min().orElseThrow()).max().orElseThrow();
    }
    private static double frameInnerRadius(){
        try(var input=TimePolyhedronGeometryCheck.class.getResourceAsStream("/ae2ts/blueprints/recursive_time_entropy_array.json")){
            check(input!=null,"Missing actual frame blueprint");
            var data=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            double radius=Double.POSITIVE_INFINITY;
            for(var entry:data.getAsJsonArray("runs")){
                var run=entry.getAsJsonArray();int y=run.get(1).getAsInt();if(y<25||y>27)continue;
                for(int dx=0;dx<run.get(3).getAsInt();dx++){
                    double x=Math.max(0,Math.abs(run.get(0).getAsInt()+dx)-.5),z=Math.max(0,Math.abs(run.get(2).getAsInt())-.5);
                    radius=Math.min(radius,Math.hypot(x,z));
                }
            }
            check(Double.isFinite(radius),"No frame blocks in blueprint");return radius;
        }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
    public static void main(String[] args) {
        int[] faces={4,6,8,12,8,6,4},vertices={4,8,6,20,6,8,4};
        int maxTriangles=0;var colors=new HashSet<Integer>();
        for(int i=0;i<faces.length;i++){
            var f=TimePolyhedronAnimation.sample(6+i*12);
            check(f.faces().size()==faces[i]&&f.vertices().size()==vertices[i],"Wrong topology at stage "+i);
            closed(f);
        }
        for(double t=6;t<78;t+=.25){
            var frame=TimePolyhedronAnimation.sample(t);closed(frame);int triangleCount=0;
            for(var p:frame.vertices())check(Double.isFinite(p.length())&&p.length()<15,"Unbounded geometry at "+t);
            for(var face:frame.mesh())for(var tri:face.surface()){
                triangleCount++;colors.add(tri.color());
                check(Math.abs(tri.normal().length()-1)<1e-8,"Non-unit deformed normal");
                var n=tri.b().point().sub(tri.a().point()).cross(tri.c().point().sub(tri.a().point())).normal();
                check(n.dot(tri.normal())>.999999,"Normal does not follow curved skin");
                for(var v:new TimePolyhedronAnimation.DrawVertex[]{tri.a(),tri.b(),tri.c()})
                    check(Double.isFinite(v.point().length())&&v.point().length()<15&&Float.isFinite(v.u())&&Float.isFinite(v.v()),"Invalid mesh vertex");
            }
            maxTriangles=Math.max(maxTriangles,triangleCount);
            check(Math.abs(TimePolyhedronAnimation.rotation(t).lengthSquared()-1)<1e-5,"Invalid rotation");
        }
        check(colors.equals(java.util.Set.of(0xa4bcc7,0xe3cc96,0xf6fafb,0x9bdee8,0xfbfdff)),"Confirmed material palette changed");
        for(int i=0;i<6;i++){
            double start=6+i*12;
            var source=TimePolyhedronAnimation.sample(start);var mid=TimePolyhedronAnimation.sample(start+7);
            check(mid.blend()>.4&&mid.blend()<.6&&mid.subAnimation()>.9,"Action and morph must happen together");
            check(distance(mid.vertices(),source.vertices())>.1,"Action leaves the source shape");
            var before=TimePolyhedronAnimation.sample(start+12-.00001);var next=TimePolyhedronAnimation.sample(start+12);
            check(distance(before.vertices(),next.vertices())<.0001&&distance(next.vertices(),before.vertices())<.0001,"Action must end as next shape");
            for(double offset:new double[]{0,2,7,12}){
                double t=start+offset;var a=TimePolyhedronAnimation.sample(t-.00001);var b=TimePolyhedronAnimation.sample(t+.00001);
                check(distance(a.vertices(),b.vertices())<.001&&distance(b.vertices(),a.vertices())<.001,"Discontinuous timeline at "+t);
            }
        }
        check(TimePolyhedronAnimation.surfaceOpacity(0)==0&&TimePolyhedronAnimation.surfaceOpacity(6)==1,"Startup shell opacity");
        check(TimePolyhedronAnimation.outlineOpacity(1)>.1&&TimePolyhedronAnimation.outlineOpacity(6)==0,"Startup outline lifecycle");
        check(Math.abs(TimePolyhedronAnimation.upperRingAngle(116)-TimePolyhedronAnimation.upperRingAngle(20)-2*Math.PI)<1e-8,"96-second rings after acceleration");
        check(TimePolyhedronAnimation.upperRingAngle(37)==-TimePolyhedronAnimation.lowerRingAngle(37),"Opposite ring directions");
        check(TimePolyhedronAnimation.sampleCached(13)==TimePolyhedronAnimation.sampleCached(85),"Shared cycle cache");
        for(int i=0;i<80;i++)TimePolyhedronAnimation.sampleCached(8+i/30.0);
        check(TimePolyhedronAnimation.cachedFrames()<=TimePolyhedronAnimation.CACHE_LIMIT,"Unbounded geometry cache");
        double innerRadius=frameInnerRadius();
        for(var track:TimeStarRingAnimation.tracksView())
            check(track.radius()+TimeStarRingAnimation.HALF_WIDTH<=innerRadius-1,"Full revolution and both edges stay inside rotating frame with one block clearance");
        var seen=new HashSet<Integer>();
        int segments=TimeStarRingAnimation.SEGMENTS,perTrack=segments*3;
        check(TimeStarRingAnimation.COUNT==8 && TimeStarRingAnimation.arcsView().size()==8,"Eight total tracks retained");
        for(double t=0;t<=80;t+=.125){
            double time=t;
            var active=TimeStarRingAnimation.tracksView().stream().filter(track->TimeStarRingAnimation.trackOpacity(track.index(),time)>0).toList();
            check(active.size()>=2 && active.size()<=3,"Only two or three arcs visible");
            var quads=TimeStarRingAnimation.sample(t);
            check(quads.size()==active.size()*perTrack,"No invisible tracks build geometry");
            if(t==0||t>=1.7)check(t==0?TimeStarRingAnimation.opacity(t)==0:TimeStarRingAnimation.opacity(t)==1,"Persistent arc opacity");
            check(quads.stream().allMatch(q->java.util.Set.of(0x58bfd9,0xf4fcff).contains(q.color())),"Only cyan and white arcs");
            for(var q:quads)for(var p:List.of(q.a(),q.b(),q.c(),q.d()))
                check(Double.isFinite(p.length())&&Math.hypot(p.x(),p.z())<=innerRadius-1,"Arc escapes frame interior");
            for(int track=0;track<active.size();track++)for(int segment=0;segment<segments;segment++){
                int identity=active.get(track).index();seen.add(identity);
                int base=track*perTrack+segment;var left=quads.get(base);var core=quads.get(base+segments);var right=quads.get(base+2*segments);
                check(left.b()==core.a()&&left.c()==core.d()&&core.b()==right.a()&&core.c()==right.d(),"White core and edges must share exact boundaries");
                check(left.a().length()<left.b().length()&&core.a().length()<core.b().length()&&right.a().length()<right.b().length(),"Bands overlap or reverse");
                int edgeColor=identity==2||identity==6?0xf4fcff:0x58bfd9;
                check(core.color()==0xf4fcff&&left.color()==edgeColor&&right.color()==edgeColor,"Six cyan arcs with white cores and two entirely white arcs");
            }
        }
        check(seen.size()==8,"Every track appears over the rotation");
        for(var arc:TimeStarRingAnimation.arcsView())for(double t:new double[]{0,1,8.8,18,37,80,1000000}){
            var sampled=TimeStarRingAnimation.trackMesh(arc.track(),t);
            var rotation=TimeStarRingAnimation.rotation(arc.track(),t);
            for(int i=0;i<sampled.size();i++){
                var original=arc.mesh().get(i);var expected=sampled.get(i);
                Point[] a={original.a(),original.b(),original.c(),original.d()},b={expected.a(),expected.b(),expected.c(),expected.d()};
                for(int j=0;j<4;j++){
                    var v=new org.joml.Vector3d(a[j].x(),a[j].y(),a[j].z()).rotate(new org.joml.Quaterniond(rotation.x,rotation.y,rotation.z,rotation.w));
                    check(v.distance(b[j].x(),b[j].y(),b[j].z())<.00002,"Reused mesh rotation matches sampled orbit");
                }
            }
            double fade=TimeStarRingAnimation.trackOpacity(arc.track().index(),t);
            check(fade>=0&&fade<=1,"Track fade bounded");
        }
        for(int i=0;i<8;i++)for(double boundary:new double[]{i*TimeStarRingAnimation.SLOT_SECONDS,i*TimeStarRingAnimation.SLOT_SECONDS+8.8}){
            double a=TimeStarRingAnimation.trackOpacity(i,boundary-.000001),b=TimeStarRingAnimation.trackOpacity(i,boundary+.000001);
            check(Math.abs(a-b)<.0001,"No popping at track entry or exit");
        }
        for(var track:TimeStarRingAnimation.tracksView()){
            var a=TimeStarRingAnimation.position(track,TimeStarRingAnimation.head(track,18-.00001),track.radius());
            var b=TimeStarRingAnimation.position(track,TimeStarRingAnimation.head(track,18+.00001),track.radius());
            check(a.sub(b).length()<.001,"Star phase reset at shape boundary");
            double t=20;var c=TimeStarRingAnimation.position(track,TimeStarRingAnimation.head(track,t),track.radius());
            var d=TimeStarRingAnimation.position(track,TimeStarRingAnimation.head(track,t+8.8),track.radius());
            check(c.sub(d).length()<1e-8,"Star revolution period");
        }
        if(args.length>0){
            var json=new StringBuilder("[");boolean comma=false;
            for(double t:new double[]{6,10,13,16,18,25,30,34,37,40,42,49,54,61,66,73,78}){
                if(comma)json.append(',');comma=true;var f=TimePolyhedronAnimation.sample(t);
                json.append("{\"time\":").append(t).append(",\"points\":[");boolean vertexComma=false;
                for(var p:f.vertices()){
                    if(vertexComma)json.append(',');vertexComma=true;
                    json.append('[').append(p.x()).append(',').append(p.y()).append(',').append(p.z()).append(']');
                }
                json.append("],\"stars\":[");boolean starComma=false;
                for(int i=0;i<TimeStarRingAnimation.COUNT;i++)for(int j:new int[]{0,segments/2-1,segments-1,segments,segments+segments/2-1,2*segments-1,2*segments,2*segments+segments/2-1,3*segments-1}){
                    if(starComma)json.append(',');starComma=true;var q=TimeStarRingAnimation.trackMesh(TimeStarRingAnimation.tracksView().get(i),t).get(j);
                    json.append("{\"track\":").append(i).append(",\"quad\":").append(j).append(",\"points\":[");boolean pointComma=false;
                    for(var p:List.of(q.a(),q.b(),q.c(),q.d())){
                        if(pointComma)json.append(',');pointComma=true;
                        json.append('[').append(p.x()).append(',').append(p.y()).append(',').append(p.z()).append(']');
                    }
                    json.append("]}");
                }
                json.append("]}");
            }
            json.append(']');var target=Path.of(args[0]);
            try{Files.createDirectories(target.getParent());Files.writeString(target,json);}
            catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
        }
        System.out.println("PASS: 72-second evolution, closed shells, normals, palette and cache; eight tracks alternating in at most three visible slots, reused orbit meshes with non-overlapping white cores, inside actual frame with >=1 block clearance (inner radius="+innerRadius+"); max mesh triangles="+maxTriangles);
    }
}
