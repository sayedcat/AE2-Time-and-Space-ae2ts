#version 150
#moj_import <fog.glsl>

uniform mat4 ProjMat;
uniform vec4 ColorModulator;
uniform vec4 FogColor;
uniform float FogStart;
uniform float FogEnd;

in vec2 uv;
in vec4 tint;
in vec3 viewPos;
flat in vec3 center;
flat in float radius;
flat in float spin;
flat in int kind;
out vec4 fragColor;

float bell(float x, float width) {
    float t = x / width;
    return exp(-t * t);
}

// Preserve the emissive profile against night skies and keep the tint visible in daylight.
vec4 light(vec3 rgb) {
    float alpha = min(1.0, max(max(rgb.r, rgb.g), rgb.b));
    if (alpha < .002) discard;
    return vec4(rgb / alpha, alpha);
}

vec4 hole() {
    float d = length(uv);
    float px = length(vec2(dFdx(d), dFdy(d)));
    bool solid = kind == 0;
    if (solid != (d <= 1.0) || d > 2.46) discard;

    // Write the actual front surface, so even the physical 3x3x3 core is behind it.
    if (solid) {
        vec3 hit;
        if (ProjMat[3][3] == 0.0) {
            vec3 ray = normalize(viewPos);
            vec3 offset = cross(center, ray);
            float halfChord = sqrt(max(0.0, radius * radius - dot(offset, offset)));
            hit = ray * (dot(center, ray) - halfChord);
        } else {
            hit = viewPos + vec3(0, 0, radius * sqrt(max(0.0, 1.0 - d * d)));
        }
        vec4 clip = ProjMat * vec4(hit, 1.0);
        gl_FragDepth = .5 + .5 * clip.z / clip.w;
    }

    float mood = .687 + .074 * sin(spin - .4);
    float warm = smoothstep(-.58, .58, -dot(vec2(sin(mood), cos(mood)), uv) / max(.001, d));
    vec3 surface = (vec3(1, 2, 7) + pow(d, 8.0) * vec3(4.0 + warm * 8.0, 10, 21.0 - 15.0 * warm)) / 255.0;
    if (d < .73) return vec4(surface, 1);

    float dr = d - 1.0;
    float a = atan(uv.y, uv.x);
    float tide = .97 + .065 * sin(3.0 * spin) + .085 * cos(4.0 * a - 3.0 * spin);
    float edge = bell(dr, .034 + .30 * px);
    float inner = bell(dr - .024, .086);
    float broad = .37 * bell(dr - .086, .225) + .19 * bell(dr - .16, .49) + .062 * bell(dr - .42, .73);
    float shine = bell(dr - .032, .057) * pow(.5 + .5 * sin(5.0 * a - 3.0 * spin), 5.0);
    float beam = 1.12 * edge + .55 * inner + .22 * shine + broad * smoothstep(.77, .971, d);
    vec3 hue = mix(vec3(48, 186, 255), vec3(255, 172, 65), warm) / 255.0;
    vec3 glow = hue * (tide * beam) + (41.0 * edge + 14.0 * inner) / 255.0;
    if (solid) return vec4(surface + glow, 1);
    return light(glow);
}

float line(float x, float halfWidth, float px) {
    return 1.0 - smoothstep(halfWidth - .5 * px, halfWidth + .5 * px, abs(x));
}

vec4 trail() {
    float x = uv.x;
    float h = uv.y;
    float px = clamp(length(vec2(dFdx(x), dFdy(x))), .0001, 1.0);
    float u = max(0.0, 1.0 - h);
    float b = u * u;
    float track = line(x, max(.031, .58 * px), px) + .19 * bell(x, .21);
    float tail = 1.55 * u * (line(x, max(.046 + .071 * b, .66 * px), px) + .22 * bell(x, .37));
    float sep = (.11 + .24 * h) * smoothstep(0.0, .18, h);
    float strands = .68 * u * line(x - sep, .017, px) + .58 * b * line(x + .82 * sep, .012, px);
    float white = max(0.0, 1.0 - h / .65) * line(x, max(.015 + .029 * b, .37 * px), px);
    vec3 glow = tint.rgb * (track + tail + strands + (.06 + .24 * b) * bell(x, .62));
    return light((glow + vec3(.85, .95, 1) * white) * tint.a);
}

float halo(float d, float r) {
    float f = max(0.0, 1.0 - d * d / (r * r));
    return f * f * f;
}

vec4 spark() {
    float d = length(uv);
    float px = max(.001, fwidth(d));
    float bloom = .125 * halo(d, 9.0) + .26 * halo(d, 5.0) + .52 * halo(d, 3.4) + .71 * halo(d, 1.86);
    float flare = .48 * line(uv.y, max(.032, .43 * px), px) * (1.0 - smoothstep(3.25, 3.9, abs(uv.x)));
    float rim = .63 * bell(d - .92, .133 + .2 * px);
    float body = 1.0 - smoothstep(.85 - .25 * px, 1.08 + .25 * px, d);
    vec3 spot = mix(tint.rgb, vec3(1), .58 + .36 * bell(d - .21, .54));
    vec3 glow = mix(tint.rgb * (bloom + flare) * tint.a, spot, body);
    return light(glow + tint.rgb * rim + .36 * halo(d, .8));
}

void main() {
    gl_FragDepth = gl_FragCoord.z;
    vec4 color;
    if (kind <= 1) color = hole();
    else if (kind == 2) color = trail();
    else color = spark();
    fragColor = linear_fog(color * ColorModulator, length(viewPos), FogStart, FogEnd, FogColor);
}
