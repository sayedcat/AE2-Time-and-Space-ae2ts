package org.ae2ts.ae2ts.block.client;

import static java.lang.Math.*;
import static org.ae2ts.ae2ts.block.client.TimeArrayMechanism.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Standalone animation geometry check. No game, world, or renderer required. */
public final class TimeArrayMechanismCheck {
    private static void check(boolean ok,String text){
        if(!ok)throw new AssertionError(text);
    }

    public static void main(String[] args){
        var m=new TimeArrayMechanism();
        var tmp=new Vector3f();
        var before=new Matrix4f[PARTS];
        var first=new Matrix4f[PARTS];
        var identity=new Matrix4f();
        double lastAzimuth=0,orbitTravel=0,lastRadius=0;
        int nearCenterFrames=0;
        var peak=new double[3];
        var travel=new double[3];
        for(int i=0;i<PARTS;i++)before[i]=new Matrix4f();
        for(int frame=0;frame<=2400;frame++){
            double t=frame/60.;
            // Wrap integer frames first so the second cycle starts its approach at exactly the same sample.
            double phase=(frame%1200)/60.;
            m.sample(t);
            check(abs(m.t-phase)<1e-12,"Cycle time at "+frame);
            for(int i=0;i<PARTS;i++){
                Matrix4f pose=m.pose[i];
                check(pose.isFinite() && abs(pose.determinant3x3()-1)<.00001,"Non-rigid pose");
                if(frame==0)first[i]=new Matrix4f(pose);
                if(frame==2400)check(pose.equals(first[i],.00002f),"Seam "+i);
                if(frame!=0)check(pose.equals(before[i],2.5f),"Abrupt jump "+i+" at "+t);
                before[i].set(pose);
            }
            double rev=m.u+.82*sin(m.u);
            check(abs(sin(2*m.carrier-rev))<1e-8 && cos(2*m.carrier-rev)>0,"Half-speed carrier");
            if(frame==1200)check(abs(m.carrier-PI)<1e-8,"Half turn after first eclipse cycle");
            for(int i=0;i<3;i++){
                if(frame==0)continue;
                double delta=IEEEremainder(hand(t,i)-hand(t-1./60,i),TAU);
                check(delta<=1e-8,"Hand reversed "+i+" at "+t);
                peak[i]=max(peak[i],-toDegrees(delta)*60);
                travel[i]-=delta;
            }
            for(int i=0;i<4;i++){
                m.pose[PINIONS+i].transformPosition(tmp.set(i==0||i==3?20:-20,i<2?20:-20,-3));
                check(abs(tmp.x*tmp.x+tmp.y*tmp.y-800)<.002,"Gear spacing");
                double a=PI/4+i*UP+m.carrier;
                check(hypot(tmp.x-sqrt(800)*cos(a),tmp.y-sqrt(800)*sin(a))<.0001,"Gear light alignment");
            }
            m.pose[SUN].transformPosition(tmp.set(0,24,3));
            check(m.sun.distance(tmp.x,tmp.y,tmp.z)<.0001,"Sun alignment");
            m.pose[MOON].transformPosition(tmp.set(0,-24,3));
            check(m.moon.distance(tmp.x,tmp.y,tmp.z)<.0001,"Moon alignment");
            check(m.pose[TRACK].equals(identity),"Purple track moved");
            check(m.sun.x==-m.moon.x&&m.sun.y==-m.moon.y,"Opposition");
            check(m.sun.z>=10&&m.moon.z>=m.sun.z,"Hand clearance");
            double radius=hypot(m.sun.x,m.sun.y);
            if(phase<=6.55||phase>=11.5)check(abs(radius-38.1)<1e-8,"Off track");
            if(phase>=7.19&&phase<=10.89)check(abs(m.sun.x)<1e-7&&m.sun.y>=0,"Vertical transit");
            if(phase>6.55&&phase<=10)check(radius<lastRadius,"Approach paused or reversed");
            if(phase>10&&phase<=11.5)check(radius>lastRadius,"Release paused or reversed");
            if(radius<ORBIT_RADIUS*.1)nearCenterFrames++;
            if(phase==10)check(radius<1e-8&&m.total==1&&m.contact==1,"Totality");
            else check(radius>0,"Unexpected hold at center");
            if(frame>0){
                double step=IEEEremainder(m.azimuth-lastAzimuth,TAU);
                check(step<=1e-8&&abs(step)<.01,"Orbit direction or jump");
                check(step!=0||radius!=lastRadius,"Stationary sun and moon");
                check(abs(radius-lastRadius)*60<38,"Abrupt radial motion");
                orbitTravel-=step;
            }
            lastRadius=radius;
            lastAzimuth=m.azimuth;
            if(frame==600||frame==1800){
                check(m.sun.lengthSquared()==m.sun.z*m.sun.z && hypot(m.moon.x,m.moon.y)<.0001
                        && m.moon.z>m.sun.z+2,"Eclipse depth");
                for(int i=0;i<3;i++){
                    m.pose[i+1].transformDirection(tmp.set((float)cos(INITIAL[i]),(float)sin(INITIAL[i]),0));
                    check(tmp.y>.99999,"All hands point to XII");
                }
            }
        }
        check(abs(orbitTravel-2*TAU)<1e-8,"Two complete orbits");
        check(nearCenterFrames>=60&&nearCenterFrames<=64,"Expected about 0.51 s near center per cycle");
        for(double t:new double[]{8.4675,10.56875}){
            m.sample(t);
            check(abs(m.sun.y-19.05)<1e-8,"Half radius at "+t);
        }
        m.sample(10.235);
        check(abs(m.blast-1)<1e-8&&m.radius>0,"Burst peaks during release");
        for(int i=0;i<3;i++)
            check(abs(travel[i]/TAU-(i==2?4:2))<.00001,"Hand cycle distance "+i);
        check(peak[0]<33 && peak[1]<43 && peak[2]<62,"Hand speed limit");
        System.out.println("PASS 2401 frames, two eclipses, carrier, seams, clockwise hands, peak deg/s "
                +java.util.Arrays.toString(peak));
    }
}
