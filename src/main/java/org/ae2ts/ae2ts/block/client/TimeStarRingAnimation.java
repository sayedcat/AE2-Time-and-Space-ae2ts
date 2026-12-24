package org.ae2ts.ae2ts.block.client;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation.Point;

public final class TimeStarRingAnimation {
    public static final int COUNT=8, VISIBLE_COUNT=3, SEGMENTS=80, BANDS=3;
    public static final double PERIOD_SECONDS=8.8, ARC_ANGLE=2*Math.PI*.34, HALF_WIDTH=.55, CORE_HALF_WIDTH=.12;
    public static final double SLOT_SECONDS=PERIOD_SECONDS/VISIBLE_COUNT, FADE_SECONDS=.35;
    public static final double FIRST_RADIUS=16.4, RADIUS_STEP=.8;
    private static final double[] BAND_OFFSETS={-HALF_WIDTH,-CORE_HALF_WIDTH,CORE_HALF_WIDTH,HALF_WIDTH};
    public record Track(int index,double radius,double tilt,double node,double initial,int direction) {}
    public record Quad(Point a,Point b,Point c,Point d,int color) {}
    public record Arc(Track track,List<Quad> mesh) {}
    private static final List<Track> TRACKS=tracks();
    private static final List<Arc> ARCS;
    private static final double[][][] CENTERS=new double[COUNT][SEGMENTS+1][3];
    static {
        // Store unit circle samples; runtime only applies the current phase.
        for(int i=0;i<COUNT;i++)for(int j=0;j<=SEGMENTS;j++){
            double angle=-TRACKS.get(i).direction*ARC_ANGLE*(1-j/(double)SEGMENTS);
            CENTERS[i][j][0]=Math.cos(angle);CENTERS[i][j][2]=Math.sin(angle);
        }
        ARCS=TRACKS.stream().map(track->new Arc(track,trackMesh(track,0))).toList();
    }
    private static List<Track> tracks(){
        var result=new ArrayList<Track>();
        for(int i=0;i<COUNT;i++)result.add(new Track(i,FIRST_RADIUS+RADIUS_STEP*(i%4),(.28+.10*(i%3))*(i%2==1?-1:1),i*Math.PI/4,i*Math.PI/4,i%2==1?-1:1));
        return List.copyOf(result);
    }
    public static List<Track> tracksView(){return TRACKS;}
    public static List<Arc> arcsView(){return ARCS;}
    public static double age(int index,double seconds){
        double cycle=COUNT*SLOT_SECONDS;
        double time=Math.max(0,seconds)-index*SLOT_SECONDS;
        return time-Math.floor(time/cycle)*cycle;
    }
    public static double trackOpacity(int index,double seconds){
        double age=age(index,seconds);
        if(age>=PERIOD_SECONDS)return 0;
        return TimePolyhedronAnimation.sweep(age,0,FADE_SECONDS)
                *(1-TimePolyhedronAnimation.sweep(age,PERIOD_SECONDS-FADE_SECONDS,PERIOD_SECONDS));
    }
    public static Quaternionf rotation(Track track,double seconds){
        double sine=Math.sin(track.tilt),cosine=Math.cos(track.tilt);
        // Positive position angles rotate opposite to JOML's positive Y axis.
        return new Quaternionf().rotationAxis((float)-(head(track,seconds)-head(track,0)),
                (float)(sine*Math.sin(track.node)),(float)cosine,(float)(sine*Math.cos(track.node)));
    }
    public static double opacity(double seconds){return TimePolyhedronAnimation.sweep(seconds,.15,1.7);}
    public static double head(Track track,double seconds){
        // Reduce the angle for numerical stability, without resetting at a shape change.
        double turns=TimePolyhedronAnimation.rampClock(seconds,6)/PERIOD_SECONDS;
        return track.initial+track.direction*2*Math.PI*(turns%1);
    }
    public static Point position(Track track,double angle,double radius){
        double x=radius*Math.cos(angle),z=radius*Math.sin(angle),y=-z*Math.sin(track.tilt);
        z*=Math.cos(track.tilt);double c=Math.cos(track.node),s=Math.sin(track.node);
        return new Point(x*c+z*s,y,-x*s+z*c);
    }
    public static List<Quad> sample(double seconds){
        var result=new ArrayList<Quad>(VISIBLE_COUNT*SEGMENTS*BANDS);
        for(var track:TRACKS)if(trackOpacity(track.index,seconds)>0)result.addAll(trackMesh(track,seconds));
        return List.copyOf(result);
    }
    public static List<Quad> trackMesh(Track track,double seconds){
        var result=new ArrayList<Quad>(SEGMENTS*BANDS);
            double angle=head(track,seconds),c=Math.cos(angle),s=Math.sin(angle);
            var boundaries=new Point[BANDS+1][SEGMENTS+1];
            for(int j=0;j<=SEGMENTS;j++){
                var p=CENTERS[track.index][j];double x=p[0]*c-p[2]*s,z=p[0]*s+p[2]*c;
                double tiltedZ=z*Math.cos(track.tilt),y=-z*Math.sin(track.tilt),nc=Math.cos(track.node),ns=Math.sin(track.node);
                var unit=new Point(x*nc+tiltedZ*ns,y,-x*ns+tiltedZ*nc);
                for(int band=0;band<=BANDS;band++)boundaries[band][j]=unit.mul(track.radius+BAND_OFFSETS[band]);
            }
            int color=track.index==2||track.index==6?0xf4fcff:0x58bfd9;
            // Reuse identical boundary points: no coplanar overlay, gap or camera-dependent bias.
            for(int band=0;band<BANDS;band++)for(int j=0;j<SEGMENTS;j++){
                result.add(new Quad(boundaries[band][j],boundaries[band+1][j],boundaries[band+1][j+1],boundaries[band][j+1],band==1?0xf4fcff:color));
            }
        return List.copyOf(result);
    }
    private TimeStarRingAnimation(){}
}
