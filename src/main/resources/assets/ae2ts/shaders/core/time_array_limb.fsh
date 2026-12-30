#version 150
#moj_import <fog.glsl>
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in vec2 uv;
in vec4 tint;
in float distanceToEye;
out vec4 fragColor;
void main() {
    float r = length(uv);
    if (r > 1.0) discard;
    float az = atan(uv.y, uv.x);
    vec3 disk = vec3(.009,.010,.021) + vec3(.024,.017,.034)*r*r;
    disk += vec3(.018,.014,.030)*pow(r,6.);
    float edge = smoothstep(.925,.98,r)*(.34+.22*cos(az*2.+1.5707963));
    disk += vec3(.38,.128,.035)*edge;
    float rim = smoothstep(.979,.995,r)*(.92+.08*cos(az*3.));
    vec3 rgb = mix(disk,vec3(1.,.71,.30),rim);
    fragColor = linear_fog(vec4(rgb,tint.a)*ColorModulator,distanceToEye,FogStart,FogEnd,FogColor);
}
