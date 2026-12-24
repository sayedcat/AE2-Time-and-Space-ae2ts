#version 150
#moj_import <fog.glsl>
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float EffectTime;
in vec4 effectColor;
in vec2 spriteUV;
in float vertexDistance;
flat in int family;
flat in int bodyFrom;
flat in int bodyTo;
flat in float bodyMix;
out vec4 fragColor;
vec3 bodyColor(int i,vec3 n){
    if(i==-1)return mix(vec3(1.,.58,.08),vec3(1.,.88,.28),.55+.45*n.y);
    if(i==0)return vec3(.52,.54,.57)*(1.-.13*sin(n.x*21.)*sin(n.y*19.));
    if(i==1)return vec3(.84,.69,.35);
    if(i==2){
        float land=sin(n.x*9.+sin(n.y*7.))*cos(n.y*8.+n.z*5.);
        return abs(n.y)>.84?vec3(.87,.96,.98):land>.18?vec3(.28,.64,.36):vec3(.17,.53,.87);
    }
    if(i==3)return vec3(.77,.32,.19);
    if(i==4||i==5)return mix(vec3(.64,.46,.28),vec3(.92,.77,.49),.5+.5*sin(n.y*(i==4?27.:22.)));
    return i==6?vec3(.40,.81,.81):vec3(.27,.45,.83);
}
void main(){
    vec4 color=effectColor;
    if(color.a<.001)discard;
    if(family==4||family==5||family==7||family==8||family==9){
        float r2=dot(spriteUV,spriteUV);if(r2>1.)discard;
        if(family==9){
            vec3 n=vec3(spriteUV,sqrt(max(0.,1.-r2)));
            color.rgb=mix(bodyColor(bodyFrom,n),bodyColor(bodyTo,n),bodyMix);
            float lit=.40+.60*max(0.,dot(n,normalize(vec3(-.45,.65,.85))));
            float sun=(bodyFrom==-1?1.-bodyMix:0.)+(bodyTo==-1?bodyMix:0.);
            color.rgb*=mix(lit,.94,sun);color.a*=1.-smoothstep(.96,1.,r2);
        }else color.a*=family==7||family==8?pow(1.-sqrt(r2),2.):1.-smoothstep(.1,1.,r2);
    }
    if(color.a<.003)discard;
    fragColor=linear_fog(color*ColorModulator,vertexDistance,FogStart,FogEnd,FogColor);
}
