#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec2 OrbitClock; // revolution phase, seconds in the three-group cycle
uniform vec4 FlowClock; // field, roots, trunk, seeds
uniform vec3 DrawInfo;  // tree scale, pixel size at unit depth, near detail
out vec4 effectColor;
out vec2 spriteUV;
out float vertexDistance;
flat out int family;
flat out int bodyFrom;
flat out int bodyTo;
flat out float bodyMix;
const float PI=3.141592653589793;
const float TAU=6.283185307179586;

float bodySize(int i){
    if(i<0)return 32./6.;
    if(i==0)return 11./6.;if(i==1)return 12.76/6.;if(i==2)return 14.74/6.;
    if(i==3)return 11./6.;if(i==4)return 27.5/6.;if(i==5)return 22./6.;
    return i==6?17.16/6.:16.72/6.;
}
float weight(int id){
    return (bodyFrom==id?1.-bodyMix:0.)+(bodyTo==id?bodyMix:0.);
}
float orbitPhase(int track){return .25+float(track)*2.05/TAU+OrbitClock.x;}
vec3 orbit(int track,float u,float v){
    float x=u*(track==0?1.:.83646265);
    float y=u*(track==0?0.:track==1?.54802394:-.54802394);
    return vec3((x+v)*.70710678,y,(v-x)*.70710678);
}
vec4 bodyCenter(int track){
    float a=orbitPhase(track)*TAU;
    return vec4(vec3(0.,24.,0.)+39.*orbit(track,cos(a),sin(a)),float(track));
}
void fartherFirst(inout vec4 a,inout vec4 b,vec3 depthAxis){
    if(dot(a.xyz-b.xyz,depthAxis)>0.){
        vec4 tmp=a;a=b;b=tmp;
    }
}
vec4 orderedBody(int slot){
    // Color-only translucent draw: sort just the three billboards back to front.
    // The track travels with its center so sorting cannot swap materials or sizes.
    vec3 depthAxis=vec3(ModelViewMat[0].z,ModelViewMat[1].z,ModelViewMat[2].z);
    vec4 a=bodyCenter(0),b=bodyCenter(1),c=bodyCenter(2);
    fartherFirst(a,b,depthAxis);
    fartherFirst(b,c,depthAxis);
    fartherFirst(a,b,depthAxis);
    return slot==0?a:slot==1?b:c;
}

// Return an analytic tangent with each point. Both segments meeting at q then
// have the same projected normal, including at the seam of a closed orbit.
vec3 curve(int item,float q,out vec3 tangent){
    float i=float(item);
    if(family==0){
        float r,dr,y,dy,angle;
        if(item>=8){
            float s=2.*q-1.;
            r=100.*(1.+s*s)/8.48528137;
            dr=400.*s/8.48528137;
            y=-15.+115.*q;dy=115.;angle=item==8?PI:0.;
        }else{
            float w=item%2==0?38.:56.;
            r=(22.+4.*w*q*(1.-q))/8.48528137;
            dr=4.*w*(1.-2.*q)/8.48528137;
            y=(-30.+q*(-195.+q*(1365.-910.*q)))/6.;
            dy=(-195.+2730.*q*(1.-q))/6.;
            angle=PI/8.+i*PI/4.;
        }
        vec3 dir=vec3(cos(angle),0.,sin(angle));
        tangent=dir*dr+vec3(0.,dy,0.);
        spriteUV.x=q-FlowClock.x-i*.137;
        effectColor.a*=smoothstep(0.,.09,min(q,1.-q));
        return dir*r+vec3(0.,y,0.);
    }
    if(family==1){
        float a=TAU*fract(q),c=cos(a),s=sin(a);
        tangent=orbit(item,-s,c);
        spriteUV.x=orbitPhase(item)-q;
        return vec3(0.,24.,0.)+39.*orbit(item,c,s);
    }
    if(family==2||family==3){
        bool root=family==2;
        float turn=root?.18:1.35,dr=root?-24.:3.;
        float a=i*(root?2.399:PI/4.)+turn*q,r=(root?27.:4.)+q*dr;
        float c=cos(a),s=sin(a),dy=root?56.:48.;
        tangent=vec3(c*dr-s*r*turn,dy,s*dr+c*r*turn);
        spriteUV.x=q-(root?FlowClock.y+i*.117:FlowClock.z+i*.143);
        effectColor.a*=smoothstep(0.,.12,min(q,1.-q));
        return vec3(c*r,(root?-43.:8.)+q*dy,s*r);
    }
    float u=OrbitClock.x,r=5.+u*56.,a=fract(q)*TAU;
    float wave=a*3.+FlowClock.x*TAU;
    tangent=vec3(-sin(a)*r,.96*cos(wave),cos(a)*r);
    effectColor.a*=sin(PI*u);
    return vec3(cos(a)*r,34.+sin(wave)*.32,sin(a)*r);
}

vec3 sprite(int item,out float radius){
    float i=float(item);
    if(family==4){
        float q=fract(FlowClock.w+i*.618033);
        float sway=sin(q*TAU*2.+i*1.72);
        float r=19.+mod(i*17.,24.)+q*16.+sway*.7;
        float a=i*2.39996323+q*.23+.038*sin(q*TAU+i);
        radius=item%7==0?.46:.26;
        effectColor.a*=sin(PI*q)*(item<56?1.:DrawInfo.z);
        effectColor.rgb=mix(vec3(.40,.92,1.),vec3(1.,.85,.48),.5+.5*sway);
        return vec3(cos(a)*r,36.+mod(i*19.,35.)-q*27.+.45*sway,sin(a)*r);
    }
    if(family==5){
        vec3 leaf=floor(Color.rgb*255.+.5)-128.;
        float pulse=.5+.5*sin(FlowClock.y*TAU-i*PI/8.-leaf.y*.23);
        vec3 outward=normalize(vec3(leaf.x,leaf.y-56.,leaf.z));
        radius=3.1+1.7*pulse;
        effectColor.rgb=mix(vec3(.23,.98,.86),vec3(1.,.81,.34),smoothstep(.71,1.,pulse));
        effectColor.a=(.44+.50*pulse)*max(Position.z,DrawInfo.z);
        return leaf+outward*(1.02+.45*pulse);
    }
    if(family==7){
        radius=12.;
        effectColor.a*=.65+.35*sin(OrbitClock.x*2.*TAU);
        return vec3(-2.,32.,0.);
    }
    vec4 center=family==8?bodyCenter(0):orderedBody(item);
    int track=int(center.w);
    int group=int(floor(OrbitClock.y/26.))%3;
    bodyFrom=group*3+track-1;
    bodyTo=(group+1)%3*3+track-1;
    bodyMix=smoothstep(24.,26.,mod(OrbitClock.y,26.));
    if(family==8){
        radius=14.;
        effectColor.a*=weight(-1);
    }else{
        // Allow space for the atmosphere and for both halves of Saturn's ring.
        float extent=weight(5)>0.?2.08:1.18;
        radius=extent*mix(bodySize(bodyFrom),bodySize(bodyTo),bodyMix);
        spriteUV*=extent;
    }
    return center.xyz;
}

void main(){
    family=int(Position.x+.5);
    int item=int(Position.y+.5);
    effectColor=Color;spriteUV=UV0;bodyFrom=-1;bodyTo=-1;bodyMix=0.;
    vec4 view;
    if(family==4||family==5||family==7||family==8||family==9){
        float radius;
        vec3 p=sprite(item,radius);
        view=ModelViewMat*vec4(p,1.);
        // Avoid a screen-filling translucent disc when flying directly through a light.
        float distanceInRadii=length(view.xyz)/(radius*DrawInfo.x);
        effectColor.a*=smoothstep(.22,1.18,distanceInRadii);
        view.xy+=UV0*radius*DrawInfo.x;
        // Cull only entire billboards, never a single end of a fading ribbon.
        if(effectColor.a<.002){
            vertexDistance=0.;gl_Position=vec4(2.,2.,2.,1.);return;
        }
    }else{
        vec3 tangent;
        vec3 p=curve(item,Position.z,tangent);
        view=ModelViewMat*vec4(p,1.);
        vec3 dir=mat3(ModelViewMat)*tangent;
        vec2 projected=dir.xy*(-view.z)+view.xy*dir.z;
        vec2 normal=vec2(-projected.y,projected.x)*inversesqrt(max(dot(projected,projected),1.e-16));
        float pixel=max(-view.z,0.)*DrawInfo.y;
        float halfWidth=max(UV0.x*DrawInfo.x,2.15*pixel);
        view.xy+=normal*UV0.y*halfWidth;
    }
    vertexDistance=length(view.xyz);
    gl_Position=ProjMat*view;
}
