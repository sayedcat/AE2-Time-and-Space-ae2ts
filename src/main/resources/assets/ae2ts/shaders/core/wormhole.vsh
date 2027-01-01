#version 150
in vec3 Position;
uniform mat4 ViewProjection;
out vec3 viewRay;
void main() {
    viewRay=Position;
    gl_Position=ViewProjection*vec4(Position,1.0);
}
