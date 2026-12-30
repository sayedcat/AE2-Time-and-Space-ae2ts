#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out vec2 uv;
out vec4 tint;
out float distanceToEye;
void main() {
    vec4 view = ModelViewMat * vec4(Position,1.);
    gl_Position = ProjMat * view;
    distanceToEye = length(view.xyz);
    tint = Color;
    uv = UV0;
}
