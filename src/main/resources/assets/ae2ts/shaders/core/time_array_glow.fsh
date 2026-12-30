#version 150
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
in vec2 uv;
in vec4 tint;
in float distanceToEye;
out vec4 fragColor;
void main() {
    float shape = max(0., (exp(-4.8 * dot(uv,uv)) - .00823) * 1.0083);
    float alpha = tint.a * shape * (1. - smoothstep(FogStart, max(FogEnd,FogStart+.01), distanceToEye));
    fragColor = vec4(tint.rgb,alpha) * ColorModulator;
}
