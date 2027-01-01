#version 150
in vec3 Position;
uniform mat4 InverseViewProjection;
out vec3 viewRay;

void main() {
    gl_Position = vec4(Position, 1.0);
    viewRay = (InverseViewProjection * vec4(Position.xy, 1.0, 1.0)).xyz;
}
