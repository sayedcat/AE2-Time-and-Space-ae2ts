#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 uv;
out vec4 tint;
out vec3 viewPos;
flat out vec3 center;
flat out float radius;
flat out float spin;
flat out int kind;

void main() {
    kind = UV2.x;
    spin = float(UV2.y) / 4096.0;
    tint = Color;
    center = (ModelViewMat * vec4(Position, 1.0)).xyz;
    viewPos = center;
    radius = abs(UV0.x);
    uv = UV0;

    if (kind != 2) {
        bool perspective = ProjMat[3][3] == 0.0;
        vec3 front = perspective ? -normalize(center) : vec3(0, 0, 1);
        vec3 right = normalize(cross(vec3(0, 1, 0), front));
        vec3 up = cross(front, right);
        // The silhouette is the tangent cone of the sphere, not its equatorial plane.
        float size = radius;
        if (perspective && kind != 3) {
            size *= inversesqrt(max(.001, 1.0 - radius * radius / dot(center, center)));
        }
        float extent = kind == 0 ? 1.0 : (kind == 1 ? 2.46 : 9.0);
        uv = sign(UV0) * extent;
        viewPos += size * (uv.x * right - uv.y * up * sign(ProjMat[1][1]));
    }
    gl_Position = ProjMat * vec4(viewPos, 1.0);
}
