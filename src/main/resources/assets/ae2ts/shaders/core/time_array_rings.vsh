#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in vec3 Normal;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 PartPose;

out vec3 n, col, world, local;
out vec2 map;
flat out int rimMaterial;
void main() {
    rimMaterial = UV1.x;
    local = vec3(Position.x, -Position.z, Position.y + 7.5);
    world = (PartPose * vec4(local, 1.0)).xyz;
    n = mat3(ModelViewMat) * mat3(PartPose) * vec3(Normal.x, -Normal.z, Normal.y);
    map = UV0;
    col = Color.rgb;
    gl_Position = ProjMat * ModelViewMat * vec4(world, 1.0);
}
