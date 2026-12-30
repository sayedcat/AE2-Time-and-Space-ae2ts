package org.ae2ts.ae2ts.block.client;

import static java.lang.Math.*;
import static org.ae2ts.ae2ts.block.client.TimeArrayMechanism.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

/** Dial-space lighting. Only the lunar silhouette writes depth, before the additive ribbons. */
final class TimeArrayLight {
    private static final int GOLD=0xff8f28, IVORY=0xffd47b, ICE=0x66e3ff, BLUE=0x1e8cff;
    private static final int PEARL=0xffe6ac, FIRE=0xff5a13, FROST=0x5ecfff;
    private static final int[] HAND={0xffffff,IVORY,0xbd8aff};
    private VertexConsumer out;
    private Matrix4f mat;

    private void v(double x,double y,double z,int color,double strength,float u,float v){
        out.addVertex(mat,(float)x,(float)y,(float)z)
                .setColor(color>>16,(color>>8)&255,color&255,(int)round(255*clamp01(strength))).setUv(u,v);
    }

    private void beam(double x,double y,double z,double xx,double yy,double width,double endWidth,int color,double strength,double end){
        double dx=xx-x,dy=yy-y,dist=sqrt(dx*dx+dy*dy);
        if(dist<.0001||max(strength,end)<.002)return;
        double a=-dy*.5/dist,b=dx*.5/dist;
        v(x-a*width,y-b*width,z,color,strength,0,0);
        v(x+a*width,y+b*width,z,color,strength,0,0);
        v(xx+a*endWidth,yy+b*endWidth,z,color,end,0,0);
        v(xx-a*endWidth,yy-b*endWidth,z,color,end,0,0);
    }

    private void glow(double x,double y,double z,double w,double h,int col,double alpha){
        if(alpha<.002)return;
        v(x-w,y-h,z,col,alpha,-1,-1);v(x+w,y-h,z,col,alpha,1,-1);
        v(x+w,y+h,z,col,alpha,1,1);v(x-w,y+h,z,col,alpha,-1,1);
    }

    private void star(double x,double y,double z,double size,int c,double e,double angle){
        if(e<.004)return;
        glow(x,y,z,size*2.4,size*2.4,c,.48*e);
        glow(x,y,z,size*.56,size*.56,c,e);
        for(int i=0;i<4;i++)
            ray(x,y,z,angle+i*UP,0,size*(i%2==0?1:1.4),size*.16,0,c,e,0);
        glow(x,y,z,size*.28,size*.28,0xfff5d6,e*1.8);
    }

    private void ray(double x,double y,double z,double a,double r,double to,double w,double w2,int c,double e,double f){
        double u=cos(a),v=sin(a);
        beam(x+r*u,y+r*v,z,x+to*u,y+to*v,w,w2,c,e,f);
    }

    private void arc(double x,double y,double z,double r,double w,int c,double e,double a,double span){
        arc(x,y,z,r,w,c,e,a,span,0);
    }

    private void arc(double x,double y,double z,double r,double w,int c,double e,double a,double span,double fade){
        if(e<.002||r<=0)return;
        int steps=max(5,(int)ceil(abs(span)*sqrt(r)*5));
        double step=span/steps,cs=cos(step),sn=sin(step),u=cos(a),v=sin(a);
        double intensity=fade==0?e:0;
        for(int i=0;i<steps;i++){
            double nu=u*cs-v*sn,nv=u*sn+v*cs;
            double next=fade==0?e:e*pow((i+1.)/steps,fade);
            v(x+(r-w*.5)*u,y+(r-w*.5)*v,z,c,intensity,0,0);
            v(x+(r+w*.5)*u,y+(r+w*.5)*v,z,c,intensity,0,0);
            v(x+(r+w*.5)*nu,y+(r+w*.5)*nv,z,c,next,0,0);
            v(x+(r-w*.5)*nu,y+(r-w*.5)*nv,z,c,next,0,0);
            u=nu;v=nv;intensity=next;
        }
    }

    private void ring(double x,double y,double z,double r,double w,int c,double e){
        arc(x,y,z,r,w,c,e,0,TAU);
    }

    private void diamond(double x,double y,double z,double a,double len,double w,int c,double e){
        double u=cos(a),v=sin(a);
        v(x+u*len,y+v*len,z,c,e,0,0);v(x-v*w,y+u*w,z,c,e*.97,0,0);
        v(x-u*len,y-v*len,z,c,e*.56,0,0);v(x+v*w,y-u*w,z,c,e*.32,0,0);
    }

    void draw(TimeArrayMechanism m,Matrix4f model,MultiBufferSource buffers){
        mat=model;
        try{
            if(m.contact>=.002){
                out=buffers.getBuffer(TimeArrayRingMaterial.LUNAR_LIMB);
                glow(m.moon.x,m.moon.y,m.moon.z+1.22,9.28,9.28,0xffffff,m.contact);
            }
            out=buffers.getBuffer(TimeArrayRingMaterial.EFFECTS);
            dial(m);
            ring(0,0,4.62,ORBIT_RADIUS,.34,0xa863ff,.34);
            ring(0,0,4.62,ORBIT_RADIUS+1.46,.12,0xd4abff,.60);
            ring(0,0,4.62,ORBIT_RADIUS-1.38,.13,0xbd91ff,.58);
            bodyLight(m,true);
            bodyLight(m,false);
            if(m.contact>.001)corona(m);
            if(m.swell>.001)charge(m);
            if(m.delta>-.35&&m.delta<2.25)burst(m);
        }finally{
            mat=null;out=null;
        }
    }

    private void dial(TimeArrayMechanism m){
        double calm=1-.85*m.swell,alive=(.35+.65*m.open)*calm;
        glow(0,0,-12,76,76,BLUE,.10+.12*m.open+.083*m.beat);
        ring(0,0,-12,34.38,.32,BLUE,.5);
        for(int k=0;k<4;k++){
            double a=PI/4+k*UP+m.carrier,x=sqrt(800)*cos(a),y=sqrt(800)*sin(a);
            ring(x,y,-1.96,8.02,.17,IVORY,.73*calm);
            ring(x,y,1.5,2.27,.22,ICE,.8*alive);
            diamond(x,y,1.5,a,1.3,.63,ICE,alive);
            for(int h=0;h<4;h++){
                double b=h*UP+7*m.carrier;
                arc(x,y,-1.96,6.9,.28,GOLD,.78*calm,b,.83);
                diamond(x+7.56*cos(b),y+7.56*sin(b),-1.96,b,.97,.47,IVORY,.91*calm);
            }
            int c=k%2==0?ICE:GOLD;
            for(int sign=-1;sign<=1;sign+=2){
                ray(0,0,-12,a+.21*sign,10,32,.24,.24,c,.28*alive,.9*alive);
                arc(0,0,-12,32,.2,c,.8*alive,a,.21*sign);
            }
        }
        double sweep=INITIAL[2]+hand(m.t,2);
        for(int k=0;k<60;k++){
            double a=k*TAU/60,hot=pow(max(0,cos(a-sweep)),55);
            boolean major=k%5==0;
            double w=major?.35:.19,e=calm*(.7+.78*hot);
            ray(0,0,4.7,a,35.3,major?33.02:34.14,w,w,major?IVORY:ICE,e,e);
            if(major)diamond(35.94*cos(a),35.94*sin(a),4.7,a,.71,.39,GOLD,alive);
        }
        ring(0,0,4.7,35.76,.18,IVORY,.66*calm);
        ring(0,0,4.7,36.35,.11,BLUE,.83*alive);
        for(int i=0;i<3;i++){
            double r=LENGTH[i],a=INITIAL[i]+hand(m.t,i),x=r*cos(a),y=r*sin(a),z=6.22+i;
            double e=calm*(.71+.24*m.beat);
            star(x,y,z,1.44+.34*i,HAND[i],e,0);
            for(int k=1;k<18;k++){
                double f=k/18.,b=INITIAL[i]+hand(m.t-.43*f,i);
                double xx=r*cos(b),yy=r*sin(b),w=.71-.55*f,intensity=e*pow(1-f,1.4);
                beam(x,y,z,xx,yy,w,w,HAND[i],intensity,intensity);
                x=xx;y=yy;
            }
        }
        ring(0,0,8.55,3.3,.23,IVORY,calm);
        star(0,0,8.55,2.9+1.62*m.beat,ICE,1.44*calm,0);
        glow(0,0,8.55,13,13,BLUE,.18*calm);
        glow(0,0,8.55,29,.48,ICE,calm*m.beat*.52);
    }

    private void bodyLight(TimeArrayMechanism m,boolean solar){
        var p=solar?m.sun:m.moon;
        int c=solar?GOLD:BLUE,hi=solar?PEARL:FROST;
        double theta=m.azimuth+(solar?0:PI),z=p.z+1.12;
        double light=solar?1-.86*m.overlap:1-m.contact;
        // The wakes lie on the violet ring, then follow the straight inward and outward strokes.
        double trail=smooth(.68,1,m.fraction)*(1-.88*m.focus);
        for(int i=-1;i<=1;i++){
            double span=i==0?1.39:1.03;
            arc(0,0,6.1,ORBIT_RADIUS+i*1.03,i==0?.72:.24,c,.72*trail,theta+span,.18-span,1.35);
        }
        arc(0,0,5.8,ORBIT_RADIUS,2.3,c,.18*trail,theta+1.39,-1.21,1.6);
        boolean departing=m.delta>0;
        double link=departing?sin(PI*m.fraction):smooth(.05,.45,1-m.fraction)*(1-m.total)*.70;
        if(link>.001){
            double start=departing?3:ORBIT_RADIUS,end=departing?max(4,m.radius-3):min(ORBIT_RADIUS,m.radius+3);
            ray(0,0,10.02,theta,start,end,2.1,3.9,c,.12*link,.56*link);
            ray(0,0,10.02,theta,start,end,.33,.97,hi,.16*link,1.12*link);
            for(int sign=-1;sign<=1;sign+=2)
                ray(sign*2.6,0,10.02,theta,start,end,.16,.34,c,.15*link,.94*link);
        }
        double pin=m.focus*(1-.58*m.swell);
        arc(0,0,5.4,ORBIT_RADIUS,.55,hi,pin,theta-.29,.58);
        diamond(ORBIT_RADIUS*cos(theta),ORBIT_RADIUS*sin(theta),5.6,theta,2.22,.78,hi,pin);
        if(light<.002)return;
        glow(p.x,p.y,z,21,21,c,(solar?.31:.25)*light);
        ring(p.x,p.y,z,8.56,.29,hi,.83*light);
        ring(p.x,p.y,z,9,.12,c,.7*light);
        if(solar){
            for(int k=0;k<32;k++){
                double a=k*TAU/32+m.u,len=k%4==0?5.15:k%2==1?1.64:3.08;
                ray(p.x,p.y,z,a,8.56,8.56+len+.6*m.beat,k%2==1?.32:.65,.055,GOLD,light*(k%4==0?1.55:1.06),0);
                if(k%4==0)diamond(p.x+10.4*cos(a),p.y+10.4*sin(a),z,a,1.72,.54,PEARL,light);
            }
        }else{
            for(int k=0;k<4;k++){
                double a=k*UP-m.u;
                arc(p.x,p.y,z,9.95,.21,FROST,.87*light,a-.49,.98);
                diamond(p.x+9.95*cos(a),p.y+9.95*sin(a),z,a,1.61,.52,FROST,light);
            }
        }
    }

    private void corona(TimeArrayMechanism m){
        var sun=m.sun;
        double z=sun.z+1.21;
        glow(sun.x,sun.y,sun.z-1.4,31,31,FIRE,.65*m.overlap);
        glow(sun.x,sun.y,sun.z-1.4,52,52,GOLD,.14*m.total);
        ring(sun.x,sun.y,z,9.04,.64,PEARL,.96*m.contact);
        for(int k=0;k<150;k++){
            double a=TAU*k/150+.15*sin(4*m.u),q=random(k*17);
            double length=3.2+q*q*11.5+3.5*pow(abs(cos(3*a+.41)),8)+2.6*m.blast;
            ray(sun.x,sun.y,z,a,8.4,9.4+length*(.63+.37*m.total),.26+q*.58,.02,
                    k%8==0?PEARL:FIRE,m.overlap*(.38+.58*q),0);
        }
        for(int i=0;i<7;i++)
            arc(sun.x,sun.y,z,10.8+i%3*.53,.15,IVORY,m.overlap*.94,TAU*i/7+m.u,.59);

        var moon=m.moon;
        z=moon.z+1.46;
        ring(moon.x,moon.y,z,9.4,.28,PEARL,m.total*1.46);
        ring(moon.x,moon.y,z,9.86,.15,GOLD,m.total);
        for(int sign=-1;sign<=1;sign+=2){
            double a=m.azimuth+sign*UP+.12*sin(6*m.delta);
            double x=moon.x+9.41*cos(a),y=moon.y+9.41*sin(a),e=bell(m.delta-(sign<0?-.162:.093),.077);
            star(x,y,z,4.7,PEARL,e*1.52,m.azimuth);
            glow(x,y,z,.5,18,IVORY,e*.82);
        }
    }

    private void charge(TimeArrayMechanism m){
        double e=smooth(-.68,-.05,m.delta)*(1-smooth(0,.18,m.delta));
        if(e<.002)return;
        glow(0,0,9.15,53,53,0x853bff,.34*e);
        double r=10.36+19*(1-smooth(-.73,-.015,m.delta));
        for(int n=0;n<12;n++){
            double a=n*TAU/12;
            int c=n%2==0?FROST:IVORY;
            ray(0,0,9.15,a,9,37,.79,.09,c,.88*e,0);
            arc(0,0,9.15,r,.34,c,.96*e,a+.08,.27);
        }
    }

    private void burst(TimeArrayMechanism m){
        double dt=m.delta,z=15.9,pulse=bell(dt-.068,.078);
        double burst=smooth(-.025,.09,dt)*(1-smooth(.095,.665,dt));
        glow(0,0,z,51,51,PEARL,.32*bell(dt-.16,.20));
        glow(0,0,z,24,24,0xff7d1f,.91*pulse);
        glow(0,0,z,16,16,PEARL,3.3*pulse);
        glow(0,0,z,73,1.15,PEARL,pulse*1.62);
        star(0,0,z,10.4,PEARL,pulse*1.42,m.azimuth);
        double travel=1-pow(1-clamp01((dt+.016)/.79),2.7);
        if(burst>.002){
            for(int n=0;n<144;n++){
                double q=random(n+462),a=n*TAU/144+(random(n*7)-.5)*.035;
                double reach=9.4+travel*(12+20*q+8*pow(abs(cos(6*a)),11));
                int ink=n%3==0?PEARL:cos(a-m.azimuth)>0?GOLD:FROST;
                double base=3+travel*(reach-4)*.78;
                ray(0,0,z,a,base,reach,.23+.7*q,.046,ink,burst*(.36+q*.51),0);
            }
            for(int n=0;n<12;n++){
                double a=n*TAU/12;
                int c=n%2==0?FROST:PEARL;
                ray(0,0,z,a,4,travel*44+3,.95,.085,c,.84*burst,0);
                ray(0,0,z,a,4,travel*44,3.7,.6,c,.16*burst,0);
            }
        }
        // Each wave fades across the inner dial before it can illuminate the outer frame.
        for(int i=0;i<3;i++){
            double f=clamp01((dt-.14*i)/(1.32+.12*i));
            if(f<=0||f>=1)continue;
            double r=5+76*(1-pow(1-f,2.2));
            double e=pow(1-f,.85)*smooth(0,.08,f)*(1-smooth(38,49,r));
            if(e<.002)continue;
            int c=i==0?PEARL:i==1?FROST:GOLD;
            ring(0,0,z,r,.64,c,1.2*e);
            ring(0,0,z,r-1.36,2.7,c,.22*e);
            for(int k=0;k<12;k++)
                arc(0,0,z,r+1.17,.24,c,.98*e,k*TAU/12+(i==1?-f:f),.32);
        }
        double impact=bell(dt-.323,.138);
        ring(0,0,6.1,ORBIT_RADIUS,1.3,0xcc96ff,.5*impact);
        for(int n=0;n<12;n++){
            double a=n*TAU/12;
            star(ORBIT_RADIUS*cos(a),ORBIT_RADIUS*sin(a),6.22,3,n%2==0?FROST:PEARL,.83*impact,a);
        }
    }

    private static double random(int i){
        double x=sin(i*193.237+13.5)*41817.1717;
        return x-floor(x);
    }
}
