#version 150
uniform sampler2D Sampler0; // block atlas
uniform sampler2D Sampler1; // x + 33*z, y
uniform sampler2D Sampler2; // sprite UVs, biome tint, bounds
uniform sampler2D Sampler3; // baked rectangles, four texels per surface
uniform sampler2D Sampler4; // scene rendered by Immersive Portals
uniform mat4 RemoteProjection;
uniform float Live;
uniform vec3 ExitEye;
uniform vec3 FocusMin;
uniform vec3 FocusMax;
uniform mat4 ViewProjection;
uniform vec3 Center;
uniform vec3 Focus;
uniform float Phase;
uniform vec4 Sky;
uniform float Mode;
uniform vec4 Fog; // RGB biome fog, W: Nether -1, no landscape 0, surface 1
in vec3 viewRay;
out vec4 fragColor;

vec2 uvPair(int col, int row) {
    vec4 b = floor(texelFetch(Sampler2, ivec2(col,row), 0) * 255.0 + 0.5);
    return (b.xz + 256.0*b.yw)/65535.0;
}

vec2 surfaceUV(ivec2 pos) {
    vec4 b=floor(texelFetch(Sampler3,pos,0)*255.0+.5);
    return (b.xz+256.0*b.yw)/65535.0;
}

// Intersect actual baked axis-aligned faces, including partial models and layered
// machine fronts. The six-face fallback also handles fluid and procedural shapes.
vec4 modelHit(ivec3 info,vec3 rel,vec3 inv,vec3 tint,out float t,out float shade) {
    vec4 result=vec4(0.0);
    t=1000.0; shade=1.0;
    for (int j=0;j<info.z;j++) {
        int i=info.x+256*info.y+j;
        ivec2 q=ivec2((i&255)*4,i>>8);
        vec4 lo=texelFetch(Sampler3,q,0);
        int flags=int(lo.a*255.0+.5);
        int f=flags&7;
        int axis=f<2?1:(f<4?2:0);
        if ((inv[axis]>0.0)==((f&1)==1)) continue;
        float hit=(lo[axis]-rel[axis])*inv[axis];
        if (hit<.00001 || hit>t+.0001) continue;
        vec3 hi=texelFetch(Sampler3,q+ivec2(1,0),0).rgb;
        vec3 local=(rel+hit/inv-lo.xyz)/max(hi-lo.xyz,vec3(.0001));
        vec2 st=f<2?local.xz:(f<4?local.xy:local.zy);
        if (min(st.x,st.y)<-.0001 || max(st.x,st.y)>1.0001) continue;
        if ((flags&8)!=0) st=st.yx;
        vec2 uv=mix(surfaceUV(q+ivec2(2,0)),surfaceUV(q+ivec2(3,0)),clamp(st,.002,.998));
        vec4 sampleColor=textureLod(Sampler0,uv,0.0);
        if (sampleColor.a<.08) continue;
        if ((flags&16)!=0) sampleColor.rgb*=tint;
        if (abs(hit-t)<.0001 && result.a>.94) sampleColor=vec4(mix(result.rgb,sampleColor.rgb,sampleColor.a),1.0);
        result=sampleColor;
        shade=(flags&32)!=0?1.0:(f==0?.62:f==1?1.0:f<4?.86:.76);
        t=hit;
    }
    return result;
}

vec3 skyColor(vec3 dir) {
    if (Fog.a<-.5) return Fog.rgb;
    vec3 horizon = mix(Sky.rgb,vec3(0.91,0.94,1.0),0.55);
    vec3 day = mix(horizon,Sky.rgb,smoothstep(0.0,0.62,dir.y));
    vec3 night=mix(vec3(.115,.126,.21),vec3(.019,.021,.063),smoothstep(-.10,.57,dir.y));
    if (Sky.a>.01 && Sky.a<.7 && dir.y>0.0) {
        vec3 grid=dir*97.0;
        vec3 star=fract(grid)-.5;
        float n=fract(sin(dot(floor(grid),vec3(31.71,17.28,83.13)))*1581.18);
        night+=smoothstep(.90,1.0,n)*(1.0-smoothstep(.025,.115,length(star)))*smoothstep(.0,.35,dir.y);
    }
    return mix(night,day,smoothstep(.24,1.0,Sky.a));
}

vec3 landscape(vec3 origin,vec3 dir,vec3 sky) {
    if (Fog.a<.5 || dir.y>.96) return sky;
    // Match the square height rings on the server. Sample only after a ray has
    // missed every detailed block. Reuse the block atlas for stepped silhouettes.
    vec2 d=dir.xz;
    float reach=max(abs(d.x),abs(d.y));
    if (reach<.0001) return sky;
    for (int ring=0;ring<6;ring++) {
        float radius=float(18+ring*(ring+2));
        vec2 crossing=(vec2(radius)-origin.xz*sign(d))/max(abs(d),vec2(.00001));
        float t=min(crossing.x,crossing.y);
        vec2 at=origin.xz+d*t;
        bool axis=crossing.x<crossing.y;
        int offset=ring*128+(axis?(d.x>0.0?0:32):(d.y>0.0?64:96));
        int column=clamp(int((axis?at.y:at.x)*16.0/radius+16.0),0,31);
        vec4 sampleData=texelFetch(Sampler1,ivec2(offset+column,33),0);
        if (sampleData.a==0.0) continue;
        float ground=sampleData.a*255.0-127.5;
        float depth=ground-(origin.y+dir.y*t);
        if (depth<0.0) continue;
        int row=int(sampleData.r*255.0+.5)+256*int(sampleData.g*255.0+.5);
        float span=ring==0?1.5:float(2*ring+1);
        bool top=dir.y<0.0 && depth<=-dir.y*span;
        int face=top?1:(axis?(d.x>0.0?4:5):(d.y>0.0?2:3));
        vec2 st=top?at-d*depth/(-dir.y):vec2(axis?at.y:at.x,depth-.5);
        vec2 uv=mix(uvPair(2*face,row),uvPair(2*face+1,row),clamp(fract(st+.5),.015,.985));
        vec3 surface=textureLod(Sampler0,uv,0.0).rgb;
        vec4 tint=texelFetch(Sampler2,ivec2(12,row),0);
        if ((int(tint.a*255.0+.5)&(1<<face))!=0) surface*=tint.rgb;
        surface*=mix(vec3(.18,.22,.32),vec3(1.0),Sky.a)*(top?1.0:axis?.72:.85);
        return mix(surface,sky,.10+.72*smoothstep(16.0,65.0,t));
    }
    return sky;
}

vec3 illumination(vec2 light) {
    float sun=max(0.0,light.x+Sky.a-1.0);
    float lamp=light.y;
    vec3 ambient=Fog.a<-.5?vec3(.40,.31,.29):vec3(.17,.19,.255);
    vec3 daylight=mix(vec3(.44,.56,.86),vec3(1.0),Sky.a)*sun;
    vec3 emitted=vec3(1.0,.70+.26*lamp,.45+.48*lamp)*lamp;
    return mix(ambient,vec3(1.0),min(vec3(1.0),daylight+emitted));
}

// Grid traversal in the destination. Cells use real state IDs mapped to the active atlas,
// and the light of the empty cell before the hit, not the dark interior of a solid cube.
vec3 remote(vec3 origin,vec3 dir) {
    vec3 eye=origin+16.5;
    ivec3 p=ivec3(floor(eye));
    vec3 inv=1.0/mix(dir,vec3(0.000001),lessThan(abs(dir),vec3(0.000001)));
    ivec3 signD=ivec3(sign(inv));
    vec3 delta=abs(inv);
    vec3 edge=(vec3(p)+max(vec3(signD),vec3(0.0))-eye)*inv;
    vec3 sky=skyColor(dir);
    vec3 filterColor=vec3(0.0);
    float transmission=1.0;
    vec2 light=vec2(0.0);
    bool submerged=false;
    for (int i=0;i<64;i++) {
        if (any(lessThan(p,ivec3(0))) || any(greaterThan(p,ivec3(32)))) break;
        vec4 cell=texelFetch(Sampler1,ivec2(p.x+p.z*33,p.y),0);
        int row=int(cell.r*255.0+.5)+256*int(cell.g*255.0+.5);
        bool fluid=false;
        if (row>0) {
            vec3 low=texelFetch(Sampler2,ivec2(13,row),0).rgb;
            vec3 high=texelFetch(Sampler2,ivec2(14,row),0).rgb;
            vec3 a=(vec3(p)+low-eye)*inv;
            vec3 b=(vec3(p)+high-eye)*inv;
            vec3 nearT=min(a,b),farT=max(a,b);
            float t=max(nearT.x,max(nearT.y,nearT.z));
            ivec4 info=ivec4(texelFetch(Sampler2,ivec2(15,row),0)*255.0+.5);
            fluid=info.w==2;
            float endT=min(farT.x,min(farT.y,farT.z));
            // The eye may already be inside the outer box, or the model just one plane.
            bool overlaps=endT>=max(0.0,t)-.0001;
            bool hit=t>0.0 && t<endT;
            if (info.w==1 && overlaps) {
                hit=false;
                t=1000.0;
                for (int j=0;j<info.z;j++) {
                    int k=info.x+256*info.y+j;
                    ivec2 q=ivec2((k&255)*4,k>>8);
                    vec3 a1=(vec3(p)+texelFetch(Sampler3,q,0).rgb-eye)*inv;
                    vec3 b1=(vec3(p)+texelFetch(Sampler3,q+ivec2(1,0),0).rgb-eye)*inv;
                    vec3 lo=min(a1,b1),hi=max(a1,b1);
                    float entry=max(lo.x,max(lo.y,lo.z));
                    if (entry>0.0 && entry<t && entry<min(hi.x,min(hi.y,hi.z))) {
                        hit=true;
                        t=entry;
                        nearT=lo;
                    }
                }
            }
            bool baked=info.z>0 && info.w==0;
            if (overlaps && (baked || (hit && !(submerged && fluid)))) {
                int f;
                vec2 uv;
                float shade;
                vec4 tex;
                vec4 tint=texelFetch(Sampler2,ivec2(12,row),0);
                if (baked) {
                    tex=modelHit(info.xyz,eye-vec3(p),inv,tint.rgb,t,shade);
                } else if (info.w==3) {
                    // Crossed cutout planes for plants instead of opaque bounding boxes.
                    vec3 local=eye-vec3(p);
                    tex=vec4(0.0);
                    shade=1.0;
                    t=1000.0;
                    for (int j=0;j<2;j++) {
                        float s=j==0?1.0:-1.0;
                        float denom=dir.x+s*dir.z;
                        if (abs(denom)<.00001) continue;
                        float d=((.5-local.x)+s*(.5-local.z))/denom;
                        if (d<0.0 || d>=t) continue;
                        vec3 v=local+d*dir;
                        if (min(v.x,v.y)<0.0 || max(v.x,v.y)>1.0) continue;
                        vec4 leaf=textureLod(Sampler0,mix(uvPair(0,row),uvPair(1,row),clamp(vec2(v.x,1.0-v.y),.002,.998)),0.0);
                        if (leaf.a<.1) continue;
                        tex=leaf;
                        tex.rgb*=tint.rgb;
                        t=d;
                    }
                } else {
                vec3 h=clamp(eye+t*dir-vec3(p),0.0,1.0);
                if (nearT.y==t) {
                    f=dir.y>0.0?0:1; uv=h.xz; shade=f==0?0.58:1.0;
                } else if (nearT.z==t) {
                    f=dir.z>0.0?2:3; uv=vec2(f==2?1.0-h.x:h.x,1.0-h.y); shade=0.84;
                } else {
                    f=dir.x>0.0?4:5; uv=vec2(f==5?1.0-h.z:h.z,1.0-h.y); shade=0.70;
                }
                vec2 st=mix(uvPair(f*2,row),uvPair(f*2+1,row),clamp(uv,0.002,0.998));
                tex=textureLod(Sampler0,st,0.0);
                if ((int(tint.a*255.0+0.5)&(1<<f))!=0) tex.rgb*=tint.rgb;
                }
                if (tex.a>0.08) {
                    vec3 h=clamp(eye+t*dir-vec3(p),0.0,1.0);
                    vec3 color=tex.rgb*shade*illumination(max(light,cell.ba));
                    float fogAmount=Fog.a<-.5?.62*smoothstep(4.0,23.0,t):.22*smoothstep(10.0,23.0,t);
                    color=mix(color,sky,fogAmount);
                    if (all(equal(p,ivec3(Focus)))) {
                        vec3 q=clamp((h-low)/max(high-low,vec3(.001)),0.0,1.0);
                        vec3 line=min(q,1.0-q);
                        float middle=max(min(line.x,line.y),min(max(line.x,line.y),line.z));
                        float border=1.0-smoothstep(.008,.022,middle);
                        color=mix(color,vec3(.48,.94,1.0),.09+.85*border);
                    }
                    if (tex.a>0.94 || transmission<0.12) return filterColor+transmission*color;
                    filterColor+=transmission*color*tex.a;
                    transmission*=1.0-tex.a;
                }
            }
        }
        submerged=fluid;
        light=cell.ba;
        if (edge.x<edge.y && edge.x<edge.z) { edge.x+=delta.x; p.x+=signD.x; }
        else if (edge.y<edge.z) { edge.y+=delta.y; p.y+=signD.y; }
        else { edge.z+=delta.z; p.z+=signD.z; }
    }
    return filterColor+landscape(origin,dir,sky)*transmission;
}

vec3 destination(vec3 dir) {
    if (Live < 0.5) return remote(ExitEye,dir);
    vec4 clip=RemoteProjection*vec4(dir,0.0);
    if (clip.w<=0.0) return remote(ExitEye,dir);
    vec2 uv=clip.xy/clip.w*0.5+0.5;
    float edge=min(min(uv.x,uv.y),min(1.0-uv.x,1.0-uv.y));
    if (edge<=0.0) return remote(ExitEye,dir);
    vec3 color=textureLod(Sampler4,uv,0.0).rgb;
    if (edge<.012) color=mix(remote(ExitEye,dir),color,smoothstep(0.0,.012,edge));
    if (Focus.x>=0.0) {
        vec3 inv=1.0/mix(dir,vec3(.000001),lessThan(abs(dir),vec3(.000001)));
        vec3 a=(FocusMin-ExitEye)*inv, b=(FocusMax-ExitEye)*inv;
        vec3 lo=min(a,b), hi=max(a,b);
        float t=max(lo.x,max(lo.y,lo.z));
        if (t>0.0 && t<min(hi.x,min(hi.y,hi.z))) {
            vec3 h=ExitEye+t*dir;
            vec3 line=min(h-FocusMin,FocusMax-h);
            float side=max(min(line.x,line.y),min(max(line.x,line.y),line.z));
            color=mix(color,vec3(.48,.94,1.0),.045+.86*(1.0-smoothstep(.005,.016,side)));
        }
    }
    return color;
}

void main() {
    vec3 ray=normalize(viewRay);
    if (Mode>1.5) {
        gl_FragDepth=Mode>2.5?0.00001:0.99999;
        fragColor=vec4(destination(ray),1.0);
        return;
    }
    float depth=dot(Center,ray);
    vec3 offset=depth*ray-Center;
    float b2=dot(offset,offset);
    if (depth<=0.0 || b2>2.25) discard;
    float chord=sqrt(max(0.0,2.25-b2));
    float t=max(0.06,depth-chord);
    vec4 clip=ViewProjection*vec4(ray*t,1.0);
    gl_FragDepth=clamp(0.5+0.5*clip.z/clip.w,0.0,1.0);
    float r=sqrt(b2)/1.5;
    vec3 axis=normalize(Center);
    vec3 tangent=ray-axis*dot(axis,ray);
    tangent/=max(0.00001,length(tangent));
    float z=min(.99999,r);
    // Match WormholeLens.project. The ray mapping is monotonic through the rim,
    // and becomes a straight view as the camera reaches the sphere.
    float distanceToCenter=length(Center);
    float bend=smoothstep(1.80,2.82,distanceToCenter);
    vec3 direction=normalize(ray+(ray-axis)*(bend*(.58-.50*z*z)));
    vec3 color;
    if (Mode<0.5) {
        // A closed, unpaired throat. No fabricated destination.
        float highlight=pow(max(0.0,dot(normalize(ray*t-Center),normalize(vec3(-.4,.7,.6)))),12.0);
        color=mix(vec3(.036,.032,.11),vec3(.28,.17,.52),r*r);
        color+=vec3(.39,.55,.75)*highlight;
        color+=vec3(.15,.26,.34)*exp(-abs(direction.y)*24.0);
    } else {
        color=destination(direction);
        // Wavelength separation only at grazing incidence. The reticle stays sharp.
        if (Live>.5 && z>.83 && bend>.05) {
            float spread=.008*bend*smoothstep(.83,1.0,z);
            color.r=mix(color.r,destination(normalize(direction+spread*tangent)).r,.68);
            color.b=mix(color.b,destination(normalize(direction-spread*tangent)).b,.68);
        }
    }
    if (bend<=0.0 || r<.70) { fragColor=vec4(color,1.0); return; }
    vec3 right=normalize(cross(abs(axis.y)>.98?vec3(0,0,1):vec3(0,1,0),axis));
    float phi=atan(dot(tangent,cross(axis,right)),dot(tangent,right)+.000001);
    float shimmer=.5+.5*cos(3.0*phi-Phase*5.0+sin(phi*2.0+Phase*3.0));
    float ring=exp(-abs(r-.893)*480.0)+.43*exp(-abs(r-.962)*635.0);
    float edge=exp(-abs(1.0-r)*48.0);
    vec3 spectral=mix(vec3(.49,.32,1.0),vec3(.24,.84,1.0),.5+.5*sin(2.0*phi+Phase*4.0));
    color*=1.0-.25*smoothstep(.73,.975,r)*bend;
    color+=spectral*(edge*(.42+.46*shimmer)+ring*(.14+.48*shimmer))*bend;
    color+=vec3(.87,.95,1.0)*(.9*exp(-abs(.996-r)*356.0)+.24*exp(-abs(.981-r)*520.0))*bend;
    fragColor=vec4(color,1.0);
}
