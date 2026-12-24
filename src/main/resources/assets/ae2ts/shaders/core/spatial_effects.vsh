#version 150

// Static parametric topology; each quad is a beam segment or ruled surface cell.
in vec3 Position;
in vec4 Color;
in vec2 UV0;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float EffectTime;
uniform float StructureScale;
uniform vec3 ViewForward;
uniform vec3 Anchor0;
uniform vec3 Anchor1;
uniform vec3 Anchor2;
uniform vec3 Anchor3;
uniform vec3 Anchor4;
uniform vec3 Anchor5;
out vec3 effectPosition;
out vec4 effectColor;

const float PI=3.141592653589793;
const float TAU=6.283185307179586;
float phase,unlock,strata,crown,weave,seal;
float ramp(float u,float a,float b){float x=clamp((u-a)/(b-a),0.,1.);return x*x*x*(x*(x*6.-15.)+10.);}
float gate(float u,float a,float b,float c,float d){return ramp(u,a,b)*(1.-ramp(u,c,d));}
vec3 plane(int axis,float a,float b,float offset){
    return axis==0?vec3(offset,a,b):axis==1?vec3(a,offset,b):vec3(a,b,offset);
}
// Poles use Cartesian axes; plane() describes the plane normal instead.
vec3 direction(int i){float s=i%2==0?1.:-1.;return i/2==0?vec3(s,0.,0.):i/2==1?vec3(0.,s,0.):vec3(0.,0.,s);}
// Evaluate the original effect proportions, then scale once with the rigid shell.
vec3 anchor(int i){return (i==0?Anchor0:i==1?Anchor1:i==2?Anchor2:i==3?Anchor3:i==4?Anchor4:Anchor5)/StructureScale;}
vec3 circular(int axis,float r,float y,float rotation,int division,int divisions,float t){
    float a=rotation+float(division)*TAU/float(divisions)+TAU/float(divisions)*.73*t/7.;
    return plane(axis,r*cos(a),r*sin(a),y);
}
vec3 tick(int axis,float r,float y,float rotation,int division,int divisions,float t){
    float a=rotation+float(division)*TAU/float(divisions),radius=r+1.8+1.5*t;
    return plane(axis,radius*cos(a),radius*sin(a),y);
}
vec3 point(int f,int item,float t,float side){
    if(f<=1){int axis=item/8,k=item%8;float r=13.+float(axis)*2.,rot=(axis%2==0?1.:-1.)*phase;
        return f==0?circular(axis,r,0.,rot,k,8,t):tick(axis,r,0.,rot,k,8,t);}
    if(f==2){int edge=0;for(int i=0;i<6;i++)for(int j=i+1;j<6;j++)if(i/2!=j/2){if(edge==item)return mix(direction(i)*8.,direction(j)*8.,t);edge++;}}
    if(f==3){
        int a=item/8,k=(item%8)/2,edge=item%2;vec3 n=direction(a);
        vec3 basis=normalize(cross(n,abs(n.y)>.9?vec3(1.,0.,0.):vec3(0.,1.,0.))),other=cross(n,basis);
        float angle=float(k)*PI/2.+PI/4.,r=5.7+1.5*unlock;
        vec3 corner=anchor(a)+basis*r*cos(angle)+other*r*sin(angle);
        return corner-(edge==0?basis*sign(cos(angle))*2.5*(1.-t):other*sign(sin(angle))*2.5*t);
    }
    if(f==4||f==5){
        vec3 center=anchor(item),a=normalize(center)*18.,b=center*.86;
        float packet=mod(EffectTime/6.,1.);
        return mix(a,b,f==4?t:mix(packet,min(1.,packet+.09),t));
    }
    if(f>=6&&f<=10){
        int divisions=f<=7?24:f<=9?12:6,layer=item/divisions-1,k=item%divisions;
        float y=float(layer)*(27.+8.*strata),r=37.-abs(float(layer))*3.;
        if(f==10){float a=float(k)*TAU/6.;return vec3(r*cos(a),y-2.+4.*t,r*sin(a));}
        float rot=f<=7?phase*(layer==0?-1.:1.)/2.:0.;if(f>=8)r-=3.5;
        return f%2==0?circular(1,r,y,rot,k,divisions,t):tick(1,r,y,rot,k,divisions,t);
    }
    if(f==11){float a=float(item)*TAU/6.,y=-35.+t*70./32.,r=31.+5.*cos(y/35.*PI);return vec3(r*cos(a),y,r*sin(a));}
    if(f>=12&&f<=15){
        float angle=float(item)*TAU/12.+phase/8.,radius=32.+8.*crown;
        vec3 n=vec3(cos(angle),0.,sin(angle)),tangent=vec3(-sin(angle),0.,cos(angle));
        if(f==15)return n*(radius+2.*t)+vec3(0.,34.+5.*t,0.);
        float v=t/16.,w=3.4*sin(PI*v),r=radius-11.*sin(PI*v);
        return n*r+vec3(0.,-12.+46.*v,0.)+tangent*w*(f==12?-1.:f==13?1.:side);
    }
    if(f==16||f==17){
        int level=item/12,k=item%12;float y=level==0?-12.:34.,r=32.+8.*crown;
        return f==16?circular(1,r,y,phase/8.,k,12,t):tick(1,r,y,phase/8.,k,12,t);
    }
    if(f>=18&&f<=20){
        float s=item==0?-1.:1.,a=t/96.*TAU+s*phase/3.,r=29.+3.*cos(2.*a),y=s*20.*sin(2.*a);
        float edge=f==18?-1.:f==19?1.:side;
        r+=edge*2.3;y+=edge*1.5;return vec3(r*cos(a),y,r*sin(a));
    }
    if(f==21||f==22){int axis=item/8,k=item%8;return f==21?circular(axis,22.,0.,-phase/2.,k,8,t):tick(axis,22.,0.,-phase/2.,k,8,t);}
    if(f>=23){
        float r=46.-27.*ramp(EffectTime/72.,.80,.985);
        if(f<=24){int axis=item/16,k=item%16;return f==23?circular(axis,r,0.,0.,k,16,t):tick(axis,r,0.,0.,k,16,t);}
        int axis=item/8,k=(item%8)/2,edge=item%2;float a=float(k)*PI/2.;
        vec3 inner=plane(axis,r*cos(a),r*sin(a),0.);
        float angle=a+(edge==0?-.045:.045);vec3 outer=plane(axis,(r+4.)*cos(angle),(r+4.)*sin(angle),0.);
        return edge==0?mix(outer,inner,t):mix(inner,outer,t);
    }
    return vec3(0.);
}
void main(){
    float u=EffectTime/72.;phase=TAU*u;
    unlock=gate(u,.012,.08,.18,.27);strata=gate(u,.12,.25,.40,.54);
    crown=gate(u,.34,.43,.54,.66);weave=gate(u,.48,.57,.70,.80);seal=gate(u,.70,.82,.95,1.);
    int f=int(Position.x+.5),item=int(Position.y+.5);
    float weight=f<=2?1.:f==3?.32+.38*unlock:f<=5?unlock+seal:f<=11?strata:f<=17?crown:f<=22?weave:seal;
    if(f==5)weight*=sin(PI*mod(EffectTime/6.,1.));
    effectColor=vec4(Color.rgb,Color.a*weight);
    if(f==14||f==20)effectPosition=point(f,item,Position.z+UV0.x,UV0.y);
    else{
        vec3 a=point(f,item,Position.z,0.),b=point(f,item,Position.z+1.,0.);
        vec3 right=cross(b-a,ViewForward);if(length(right)<.0001)right=cross(b-a,vec3(0.,1.,0.));
        right*=inversesqrt(max(dot(right,right),1.e-20));
        effectPosition=mix(a,b,UV0.x)+right*UV0.y;
    }
    effectPosition*=StructureScale;
    gl_Position=effectColor.a<.001?vec4(2.,2.,2.,1.):ProjMat*ModelViewMat*vec4(effectPosition,1.);
}
