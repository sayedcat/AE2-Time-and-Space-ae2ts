#version 150
#moj_import <fog.glsl>
uniform mat4 ProjMat;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in vec4 effectColor;
out vec4 fragColor;
void main(){
    if(effectColor.a<.001)discard;
    float distance=-ProjMat[3].z/(gl_FragCoord.z*-2.+1.-ProjMat[2].z);
    vec4 color=effectColor*ColorModulator;
    // Raise the mineral-colored linework without increasing opacity or washing out the whole scene.
    color.rgb=min(color.rgb*1.18,vec3(.94));
    fragColor=linear_fog(color,distance,FogStart,FogEnd,FogColor);
}
