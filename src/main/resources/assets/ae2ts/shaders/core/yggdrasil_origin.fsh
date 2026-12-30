#version 150
#moj_import <fog.glsl>
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec2 OrbitClock;
in vec4 effectColor;
in vec2 spriteUV;
in float vertexDistance;
flat in int family;
flat in int bodyFrom;
flat in int bodyTo;
flat in float bodyMix;
out vec4 fragColor;

const float TAU=6.283185307179586;
float weight(int id){
    return (bodyFrom==id?1.-bodyMix:0.)+(bodyTo==id?bodyMix:0.);
}

// Surface coordinates rotate continuously, including during the two-second crossfade.
vec3 surface(int id,vec3 p){
    if(id==-1){
        float cell=sin(12.*p.x+2.*sin(9.*p.z+3.*p.y))*sin(13.*p.y+3.*p.z+sin(9.*p.x));
        return mix(vec3(1.,.53,.12),vec3(1.,.96,.64),.62+.16*cell+.20*p.y);
    }
    if(id==0){
        float rock=sin(p.x*21.)*sin(p.y*19.+p.z*7.);
        return vec3(.62,.62,.64)*(.92+.12*rock);
    }
    if(id==1)return mix(vec3(.80,.45,.16),vec3(1.,.88,.58),.56+.24*sin(17.*p.y+sin(6.*p.x)));
    if(id==2){
        float land=sin(4.3*p.x+1.7*p.z+1.2*sin(5.*p.y))*cos(4.7*p.y+2.1*p.z)
                  +.30*sin(8.6*p.z-5.9*p.y+.7)*cos(10.*p.x+4.*p.y)
                  +.09*sin(21.*p.x+12.*p.z)*sin(18.*p.y);
        vec3 earth=mix(vec3(.08,.34,.78),vec3(.35,.69,.40),smoothstep(.10,.21,land));
        float cloud=sin(19.*p.y+2.*sin(6.*p.x))*cos(7.*p.z);
        earth=mix(earth,vec3(.91,.96,1.),.65*smoothstep(.52,.92,cloud));
        return mix(earth,vec3(.92,.98,1.),smoothstep(.78,.89,abs(p.y)));
    }
    if(id==3)return mix(vec3(.66,.23,.13),vec3(.97,.53,.26),.5+.3*sin(8.*p.x+4.*p.z)*cos(14.*p.y));
    float lat=p.y+.026*sin(6.*p.x+3.*p.z);
    if(id==4||id==5){
        float bands=.55+.28*sin(lat*(id==4?27.:22.))+.13*sin(lat*52.);
        vec3 gas=mix(id==4?vec3(.59,.31,.19):vec3(.70,.53,.31),vec3(1.,.91,.69),bands);
        if(id==4){
            vec2 storm=(p.xy-vec2(.27,-.26))*vec2(5.8,10.);
            gas=mix(gas,vec3(.85,.34,.18),(1.-smoothstep(.4,1.,dot(storm,storm)))*smoothstep(.1,.6,p.z));
        }
        return gas;
    }
    return (id==6?vec3(.46,.89,.92):vec3(.18,.38,.92))*(.96+.05*sin(16.*lat));
}

vec4 planet(vec2 uv){
    float r=length(uv);
    float pixel=clamp(fwidth(r),.001,.13);
    float saturn=weight(5);
    float ring=0.,band=0.;
    if(saturn>0.){
        // Tilt the annulus in the same plane as the sphere. Only its near arc covers the disc.
        vec2 q=mat2(.940,-.342,.342,.940)*uv;
        float d=length(vec2(q.x,q.y/.36));
        float edge=clamp(fwidth(d),.014,.16);
        ring=smoothstep(1.22-edge,1.22+edge,d)*(1.-smoothstep(1.97-edge,1.97+edge,d));
        ring*=1.-.83*(1.-smoothstep(.014,.04+edge,abs(d-1.69)));
        ring*=saturn*(q.y<0.?1.:smoothstep(1.-pixel,1.+pixel,r));
        band=.62+.21*cos(30.*d)+.13*sin(12.*d);
    }
    if(r>1.18&&ring<.002)discard;
    vec3 rgb=vec3(0.);
    float alpha=0.;
    if(r<=1.18){
        float sun=weight(-1);
        vec3 n=vec3(uv,sqrt(max(0.,1.-r*r)));
        float angle=OrbitClock.x*TAU,c=cos(angle),s=sin(angle);
        vec3 p=vec3(c*n.x-s*n.z,n.y,s*n.x+c*n.z);
        rgb=surface(bodyFrom,p);
        if(bodyMix>0.)rgb=mix(rgb,surface(bodyTo,p),bodyMix);
        float light=dot(n,vec3(-.39,.57,.72));
        float lit=.21+.79*smoothstep(-.32,1.,light);
        vec3 rim=mix(vec3(.45,.80,1.),vec3(1.,.67,.16),sun);
        rgb*=mix(lit,1.,sun);
        rgb=mix(rgb,rim,(1.-n.z)*(1.-n.z)*.65);
        float disk=1.-smoothstep(1.-.65*pixel,1.+.65*pixel,r);
        float glow=1.-smoothstep(.98,1.18,r);
        rgb=mix(rim,rgb,disk);
        alpha=disk+(1.-disk)*glow*glow*(.28+.38*sun);
    }
    if(ring>.0){
        vec3 tint=mix(vec3(.64,.46,.29),vec3(1.,.90,.67),band);
        float a=.91*ring;
        alpha=a+alpha*(1.-a);
        rgb=mix(rgb,tint,a/max(alpha,.001));
    }
    return vec4(rgb,alpha);
}

vec4 ribbon(){
    float edge=abs(spriteUV.y);
    float bloom=1.-edge;
    float core=1.-smoothstep(.045,.45,edge);
    float pulse=0.,base=1.;
    if(family==1){
        // A short, soft wake follows the body, including across the angular seam.
        float phase=fract(spriteUV.x);
        float tail=1.-smoothstep(.0,.18,phase);
        pulse=max(tail*tail,smoothstep(.975,1.,phase));
        base=.75;
    }else if(family!=6){
        float d=abs(fract(spriteUV.x+.5)-.5);
        pulse=1.-smoothstep(0.,.052,d);
        base=family==0?.65:.43;
    }
    vec3 light=mix(effectColor.rgb,vec3(1.,.99,.88),core*(.20+.66*pulse));
    float opacity=base*(.76*core+.24*bloom*bloom)+pulse*(1.1*core+.67*bloom*bloom);
    return vec4(light,min(1.,effectColor.a*opacity));
}

void main(){
    vec4 color=effectColor;
    if(family==9){
        color=planet(spriteUV);
        color.a*=effectColor.a;
    }else if(family==4||family==5||family==7||family==8){
        float r2=dot(spriteUV,spriteUV);
        if(r2>1.)discard;
        if(family==5){
            float core=1.-smoothstep(.002,.022,r2);
            color.rgb=mix(color.rgb,vec3(1.,1.,.87),core*.92);
            color.a*=.78*core+.31*exp2(-8.*r2);
        }else if(family==4){
            float core=1.-smoothstep(.012,.22,r2);
            color.rgb=mix(color.rgb,vec3(1.,1.,.90),.65*core);
            color.a*=.68*core+.32*(1.-r2)*(1.-r2);
        }else{
            float falloff=1.-sqrt(r2);
            color.a*=falloff*falloff;
            if(family==8&&r2>.00001){
                float a=atan(spriteUV.y,spriteUV.x);
                color.a*=1.42+.20*cos(12.*a+TAU*OrbitClock.x)+.15*cos(19.*a-TAU*OrbitClock.x);
            }
        }
    }else{
        color=ribbon();
    }
    if(color.a<.003)discard;
    fragColor=linear_fog(color*ColorModulator,vertexDistance,FogStart,FogEnd,FogColor);
}
