#version 150
#moj_import <fog.glsl>
in vec3 n,col,world,local;in vec2 map;
flat in int rimMaterial;
uniform sampler2D Sampler0;
uniform int Part;
uniform float ClockTime;
uniform vec3 EclipseState;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec4 ColorModulator;
uniform mat4 ModelViewMat;
out vec4 fragColor;
void main(){
 vec3 base=texture(Sampler0,map).rgb*pow(col,vec3(1.15));
 float key=max(0.,dot(n,normalize(vec3(-.37,.71,1.))));
 float rim=max(0.,dot(n,normalize(vec3(.72,-.39,.25))));
 float r=length(local.xy),t=ClockTime;
 float edge=10.-abs(t-10.);
 float move=smoothstep(.2,3.7,edge);
 float eclipse=EclipseState.x;
 float impact=EclipseState.z;
 vec3 aqua=vec3(.19,.74,1.),gold=vec3(1.,.614,.214),ivory=vec3(1.,.852,.6);
 vec3 light=vec3(.25,.30,.43)+vec3(.77,.70,.60)*key+vec3(.26,.4,.49)*rim;
 vec3 rgb=base*light;
 float f=smoothstep(.32,.87,base.r);
 float glitter=1.-max(n.z,0.);
 float beat=pow(max(0.,cos(3.14159265*t)),18.);
 float u=atan(world.y,world.x);
 float lick=pow(max(0.,cos(u-1.5707963+ClockTime*.62831853)),17.);
 if(rimMaterial==1) {
   // Neutralize the time cube's blue texture and lighting, retaining the beveled edges.
   float luminance = dot(rgb,vec3(.2126,.7152,.0722));
   rgb = vec3(.92*luminance+.052*f);
   rgb *= .96-.37*eclipse;
 }else if(rimMaterial==2) {
   vec3 crystal = vec3(.71,.49,1.);
   float sweep = pow(max(0.,cos(u-1.5707963-ClockTime*.62831853)),17.);
   vec3 highlight = mix(crystal,vec3(1.),.58*sweep+.28*impact);
   rgb = rgb*mix(crystal,vec3(1.),.18) + highlight*f*(.12+.12*move+.36*sweep+.31*impact);
   rgb *= .96-.37*eclipse;
 }else if(Part>=12 && Part<24) {
   vec3 tint=((Part-12)%3==0)?aqua:gold;
   float panel=smoothstep(38.,40.,r)*(1.-smoothstep(50.,52.,r));
   vec3 accent=mix(tint,ivory,panel);
   rgb*=mix(mix(vec3(.95,.80,.66),vec3(.92,.94,1.11),float(Part%3==0)),vec3(.68,.82,.98)+f*.34,panel);
   rgb+=accent*f*(.08+.26*lick+.10*move+.28*impact)*panel;
   rgb+=aqua*glitter*.1*panel;
   rgb*=.92-.22*eclipse;
 }else if(Part==24||Part==25){
   bool sun=Part==24;
   vec3 tint=sun?gold:aqua;
   rgb*=sun?vec3(1.16,.92,.59):vec3(.61,.88,1.17);
   rgb+=tint*(.095+move*.057+.24*f+beat*.093);
   if(!sun)rgb*=1.-.96*EclipseState.y;
 }else if(Part>=1&&Part<=3){
   // Desaturate the lit hour hand so both the blue texture and the rim light stay neutral.
   if(Part==1)rgb=vec3(dot(rgb,vec3(.2126,.7152,.0722)));
   vec3 tint=Part==1?vec3(1.):(Part==2?ivory:vec3(.72,.56,1.));
   rgb=rgb*(.15+tint*.96)+tint*(.063+.138*lick+.23*impact);
   rgb*=1.-.52*eclipse;
 }else{
   vec3 tint=Part==5||Part==4?gold:aqua;
   rgb*=Part==4?vec3(1.03,.9,.66):vec3(.68,.8,.91);
   rgb+=tint*f*(.09+.12*glitter+.25*impact+.055*beat);
   rgb*=.87-.53*eclipse;
 }
 rgb*=(.85+.08*move)*(Part<24?1.-.22*eclipse:1.);
 float dist = length((ModelViewMat * vec4(world,1.)).xyz);
 fragColor = linear_fog(vec4(rgb,1.) * ColorModulator, dist, FogStart, FogEnd, FogColor);
}
