package org.ae2ts.ae2ts.block.client;

import static java.lang.Math.*;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector3d;

/** The dial repeats every 20 seconds, the gear carrier every 40. Positions are in dial coordinates,
 * with +Y toward XII and +Z out of the face. No change to world block positions. */
final class TimeArrayMechanism {
    static final int FRAME=0, ORBIT=4, WHEEL=5, PINIONS=6, TRACK=10, SECTORS=12, SUN=24, MOON=25, PARTS=26;
    static final double PERIOD=20, UP=PI/2;
    static final double ORBIT_RADIUS=38.1;
    static final double[] INITIAL={-2.35,.383,2.884}, LENGTH={32.45,46.12,53.56};
    private static final double ALIGN_AT=PERIOD/2;
    private static final double APPROACH=3.45, RELEASE=1.50;
    // Round the corners at the violet ring by overlapping the angular and radial strokes.
    private static final double DEPART=RELEASE-.61, ARRIVE=PERIOD-APPROACH+.64;
    private static final double[] SEAM_SPEED={toRadians(16),toRadians(18),toRadians(54)};
    // Compose around the distant pivot in double precision, then round once for the GPU.
    private final Matrix4d transform = new Matrix4d();
    final Matrix4f[] pose = new Matrix4f[PARTS];
    final Vector3d sun=new Vector3d(), moon=new Vector3d();
    double t,u,open,blast,carrier,beat;
    double delta,azimuth,radius,fraction,overlap,total,contact,focus,swell;

    TimeArrayMechanism() {
        for(int i=0;i<PARTS;i++) pose[i]=new Matrix4f();
    }

    static double clamp01(double x){return max(0,min(1,x));}
    static double smooth(double a,double b,double x){
        double f=clamp01((x-a)/(b-a));
        return f*f*(3-2*f);
    }
    static double ease(double a,double b,double x){
        double f=clamp01((x-a)/(b-a));
        return f*f*f*(10+f*(-15+6*f));
    }
    static double bell(double x,double width){return exp(-x*x/(width*width));}
    static double wrap(double x){return x-PERIOD*floor(x/PERIOD);}
    // Integral of smoothstep. Both velocity and acceleration match the constant-speed section.
    private static double rampArea(double u){return u*u*u*(1-.5*u);}
    private static double stroke(double x,double duration,double rise,double fall){
        if(x<=0)return 0;
        if(x>=duration)return 1;
        double area=duration-(rise+fall)*.5;
        if(x<rise)return rise*rampArea(x/rise)/area;
        if(x>duration-fall)return 1-fall*rampArea((duration-x)/fall)/area;
        return (x-rise*.5)/area;
    }

    static double hand(double seconds,int i) {
        // Take the shortest clockwise path to XII, with one extra turn for the second hand.
        // The hands meet at XII only at the instant of totality.
        double t=wrap(seconds);
        boolean approach=t<=ALIGN_AT;
        double x=min(t,PERIOD-t)/ALIGN_AT;
        double start=approach?0:-(i==2?2:1)*TAU;
        double stop=UP-INITIAL[i]-TAU;
        double tangent=(approach?-1:1)*SEAM_SPEED[i]*ALIGN_AT;
        return start+(stop-start)*x*x*(3-2*x)+tangent*x*(1-x)*(1-x);
    }

    // One clockwise turn per cycle. Transit through the center stays on the XII / VI axis.
    private void conjunction(){
        delta=t-ALIGN_AT;
        double orbit=stroke(wrap(delta)-DEPART,ARRIVE-DEPART,.90,.91);
        azimuth=orbit==1?UP:UP-TAU*orbit;
        // The two strokes share a single zero-radius instant, with no stationary interval.
        fraction=delta<0?stroke(-delta,APPROACH,.11,.88):stroke(delta,RELEASE,.125,.85);
        radius=ORBIT_RADIUS*fraction;
        double depth=1.36*(1-smooth(9,18,radius));
        sun.set(radius*cos(azimuth),radius*sin(azimuth),11.5-depth);
        moon.set(-sun.x,-sun.y,11.5+depth);
        double separation=2*radius;
        overlap=1-smooth(0,17.6,separation);
        total=1-smooth(.28,5.5,separation);
        contact=1-smooth(12,19.6,separation);
        focus=smooth(-4.86,-3.28,delta)*(1-smooth(1.03,2.75,delta));
        swell=smooth(-1.13,-.075,delta)*(1-smooth(.014,.46,delta));
        blast=bell(delta-.235,.207);
    }

    void sample(double seconds){
        t=wrap(seconds);u=TAU*t/PERIOD;
        conjunction();
        double d=min(t,PERIOD-t),rev=u+.82*sin(u),split=.36*focus;
        open=.22+.17*(1-cos(u))+.22*focus;
        // Carry the half-turn into the next eclipse cycle instead of snapping back at 20 s.
        carrier=rev*.5+PI*(floor(seconds/PERIOD)%2);
        beat=.33+.67*pow(.5+.5*cos(10*u),8);
        pose[FRAME].set(transform.rotationZ(carrier));
        pose[WHEEL].set(transform.rotationZ(-2*carrier));
        pose[ORBIT].set(transform.rotationZ(-carrier));
        for(int i=0;i<3;i++)pose[1+i].set(transform.rotationZ(hand(t,i)));
        for(int i=0;i<4;i++){
            float x=i==0||i==3?20:-20,y=i<2?20:-20;
            // Planetary gear ratio 2:1 relative to the moving carrier.
            pose[PINIONS+i].set(transform.rotationZ(carrier).translate(x,y,0).rotateZ(6*carrier).translate(-x,-y,0));
        }
        for(int i=0;i<12;i++){
            double a=i*TAU/12,delay=(1-cos(2*a))*.44,w=4*u-2*a;
            double f=ease(.22+delay,3.36+delay,d);
            double angle=a+(.038*sin(2*u)+.034*sin(4*u))*f;
            double move=f*(2.8+1.55*(.5-.5*cos(w)))+split*(3.1+1.25*(i%2))+blast*2.3;
            double depth=1+f*(-5.9-3.7*sin(w))-split*2;
            double tilt=f*(.16+.125*cos(w))+.156*split;
            pose[SECTORS+i].set(transform.rotationZ(angle).translate(45+move,0,depth)
                    .rotateY(-tilt).translate(-45,0,-1).rotateZ(-a));
        }
        pose[SUN].set(transform.translation(sun).rotateZ(rev).translate(0,-24,-3));
        pose[MOON].set(transform.translation(moon).rotateZ(-rev).translate(0,24,-3));
    }
}
