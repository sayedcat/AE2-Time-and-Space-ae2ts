#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float EffectTime;
uniform vec3 ViewRight;
uniform vec3 ViewUp;
uniform vec3 ViewForward;
out vec4 effectColor;
out vec2 spriteUV;
out float vertexDistance;
flat out int family;
flat out int bodyFrom;
flat out int bodyTo;
flat out float bodyMix;
const float PI=3.141592653589793;
const float TAU=6.283185307179586;
float mixWeight(){return smoothstep(24.,26.,mod(EffectTime,26.));}
int fromBody(int track){return int(mod(floor(EffectTime/26.),3.))*3+track-1;}
int toBody(int track){return (int(mod(floor(EffectTime/26.),3.))+1)%3*3+track-1;}
float bodySize(int i){
    if(i<0)return 32./6.;
    if(i==0)return 11./6.;if(i==1)return 12.76/6.;if(i==2)return 14.74/6.;
    if(i==3)return 11./6.;if(i==4)return 27.5/6.;if(i==5)return 22./6.;
    return i==6?17.16/6.:16.72/6.;
}
vec3 orbit(int track,float a){
    float tilt=track==0?0.:track==1?.58:-.58,u=cos(a)*39.,v=sin(a)*39.;
    return vec3((u*cos(tilt)+v)*.70710678,24.+u*sin(tilt),(-u*cos(tilt)+v)*.70710678);
}
vec3 starPosition(int track){return orbit(track,PI/2.+float(track)*2.05+EffectTime/24.*TAU);}
float starSize(int track){return mix(bodySize(fromBody(track)),bodySize(toBody(track)),mixWeight());}
float sunWeight(int track){return (fromBody(track)==-1?1.-mixWeight():0.)+(toBody(track)==-1?mixWeight():0.);}
vec3 field(int i,float q){
    if(i>=8){
        float r=(100.+pow(2.*q-1.,2.)*100.)/8.48528137,a=i==8?PI:0.;
        return vec3(r*cos(a),-15.+115.*q,r*sin(a));
    }
    float width=i%2==0?60.:78.,v=1.-q,r=(22.+4.*(width-22.)*q*v)/8.48528137;
    float sy=v*v*v*690.+3.*v*v*q*755.+3.*v*q*q*365.+q*q*q*430.;
    float a=PI/8.+float(i)*PI/4.;
    return vec3(r*cos(a),(660.-sy)/6.,r*sin(a));
}
vec3 point(int f,int i,float q){
    if(f==0)return field(i,q);
    if(f==1)return orbit(i,q*TAU);
    if(f==2){
        float a=float(i)*2.399+.18*q,r=24.*(1.-q)+3.;
        return vec3(cos(a)*r,-43.+q*56.,sin(a)*r);
    }
    if(f==3){
        float a=float(i)*PI/4.+q*1.35,r=4.+q*3.;
        return vec3(cos(a)*r,8.+q*48.,sin(a)*r);
    }
    if(f==6){
        float u=mod(EffectTime,24.)/24.,r=5.+u*56.,a=q*TAU;
        return vec3(cos(a)*r,34.+sin(a*3.+EffectTime*.02)*.32,sin(a)*r);
    }
    if(f==10){
        float a=q*TAU,r=starSize(i)*1.85;
        return starPosition(i)+vec3(cos(a)*r,sin(a)*r*.23,sin(a)*r*.55);
    }
    return vec3(0.);
}
void main(){
    family=int(Position.x+.5);int item=int(Position.y+.5);
    effectColor=Color;spriteUV=vec2(0.);bodyFrom=-1;bodyTo=-1;bodyMix=0.;
    vec3 p;
    if(family==4||family==5||family==7||family==8||family==9){
        float radius;
        spriteUV=UV0;
        if(family==4){
            float i=float(item),q=fract(EffectTime/39.+fract(i*.618033)),r=19.+mod(i*17.,24.)+q*16.,a=i*2.39996323+q*.23;
            p=vec3(cos(a)*r,36.+mod(i*19.,35.)-q*27.,sin(a)*r);
            radius=item%7==0?.23:.12;effectColor.a*=sin(PI*q);
        }else if(family==5){
            float i=float(item),a=i*2.399963,r=15.+mod(i*7.,20.);
            p=vec3(cos(a)*r,43.+mod(i*11.,27.),sin(a)*r);
            radius=.2;effectColor.a*=.2+.4*(.5+.5*sin(EffectTime*.4+i));
        }else if(family==7){
            p=vec3(-2.,32.,0.);radius=12.;effectColor.a*=.65+.35*sin(EffectTime*TAU/12.);
        }else{
            p=starPosition(item);radius=family==8?14.:starSize(item);
            bodyFrom=fromBody(item);bodyTo=toBody(item);bodyMix=mixWeight();
            if(family==8)effectColor.a*=sunWeight(item);
        }
        p+=(normalize(ViewRight)*UV0.x+normalize(ViewUp)*UV0.y)*radius;
    }else{
        float q=Position.z;
        vec3 a=point(family,item,q),b=point(family,item,UV0.x);
        vec3 tangent=(UV0.x>q?b-a:a-b),right=cross(tangent,ViewForward);
        if(dot(right,right)<1.e-10)right=cross(tangent,vec3(0.,1.,0.));
        right*=inversesqrt(max(dot(right,right),1.e-20));
        p=a+right*UV0.y;
        if(family==0){
            float pulse=.12+fract(EffectTime/32.+float(item)*.137)*.76;
            effectColor.a*=.65+1.5*exp(-pow((q-pulse)/.014,2.));
        }
        if(family==2||family==3){
            float pulse=fract(EffectTime/(family==2?15.:19.)+float(item)*(family==2?.117:.143));
            effectColor.a*=.22+3.5*exp(-pow((q-pulse)/.025,2.));
        }
        if(family==6)effectColor.a*=sin(PI*mod(EffectTime,24.)/24.);
        if(family==10)effectColor.a*=(fromBody(item)==5?1.-mixWeight():0.)+(toBody(item)==5?mixWeight():0.);
    }
    vec4 view=ModelViewMat*vec4(p,1.);
    vertexDistance=length(view.xyz);
    gl_Position=effectColor.a<.001?vec4(2.,2.,2.,1.):ProjMat*view;
}
