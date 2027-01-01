#version 150
uniform sampler2D Sampler0; // local scene before the wormholes
uniform sampler2D Sampler1; // matching unfiltered depth
uniform mat4 ViewProjection;
uniform mat4 InverseViewProjection;
uniform float Centers[24];
uniform int LensCount;
uniform vec2 LensSize; // sphere radius in blocks, field range in radii
in vec3 viewRay;
out vec4 fragColor;

float distanceAt(vec2 uv) {
    float z = texture(Sampler1, uv).r;
    vec4 p = InverseViewProjection * vec4(vec3(uv, z) * 2.0 - 1.0, 1.0);
    return length(p.xyz) / max(p.w, 0.00001);
}

void main() {
    vec2 pixels = vec2(textureSize(Sampler0, 0));
    vec2 uv = gl_FragCoord.xy / pixels;
    vec3 ray = normalize(viewRay);
    float sceneDistance = distanceAt(uv);
    float radius = LensSize.x;
    vec3 bend = vec3(0.0);
    float nearest = 1e6;
    float dispersion = 0.0;
    for (int i = 0; i < LensCount; ++i) {
        int j = i * 3;
        vec3 center = vec3(Centers[j], Centers[j+1], Centers[j+2]);
        float t = dot(center, ray);
        if (t <= 0.0) continue;
        float b = length(center - t * ray);
        if (b < radius || b >= radius * LensSize.y) continue;
        float d2 = dot(center, center);
        // Tangent-plane radius is exactly one at the apparent limb, even off-axis.
        float r = b * sqrt(max(0.0, d2 - radius*radius)) / (radius*t);
        if (r >= LensSize.y) continue;
        float visibility = smoothstep(0.52*t, 0.91*t, sceneDistance);
        float envelope = visibility * smoothstep(1.08, 2.86, sqrt(d2)/radius)
                       * (1.0 - smoothstep(2.60, LensSize.y, r));
        if (envelope <= 0.0) continue;
        // The outer image stretches around the axis. Just outside the limb rays
        // cross it, yielding a narrow inverted image of the opposite surroundings.
        float pull = envelope * (0.96 / (r*sqrt(r)) + 0.57 * exp(-6.5*(r-1.0)));
        bend += (center * (t/d2) - ray) * pull;
        nearest = min(nearest, t);
        dispersion = max(dispersion, envelope * exp(-3.0*(r-1.0)));
    }
    if (dot(bend, bend) < 1e-12) discard;
    vec4 sampleClip = ViewProjection * vec4(ray + bend, 0.0);
    if (sampleClip.w <= 0.0) discard;
    vec2 shift = sampleClip.xy * (0.5 / sampleClip.w) + 0.5 - uv;

    // Ease the displacement back inside the captured image when looking past a
    // gate at the screen edge. Avoid stretching a single outside texel into a band.
    vec2 room = mix(uv, 1.0-uv, step(vec2(0.0), shift));
    vec2 ratio = abs(shift) / room;
    float excess = max(0.0, max(ratio.x,ratio.y) - 0.78);
    shift *= (0.78 + 0.22 * excess / (0.22 + excess)) / (0.78 + excess);
    vec2 source = uv + shift;
    // Do not pull a foreground wall out over the image of a more distant gate.
    float visible = smoothstep(0.52*nearest, 0.86*nearest, distanceAt(source));
    if (visible <= 0.0) discard;
    vec4 color = texture(Sampler0, source);
    if (dispersion > 0.035) {
        // Integrate along the compressed radial footprint. Slightly offset the
        // channel weights instead of making three sharp copies of every edge.
        vec2 stepUV = shift * (1.18 * dispersion / max(1.0, length(shift * pixels)));
        vec3 a = texture(Sampler0, source - 2.0*stepUV).rgb;
        vec3 b = texture(Sampler0, source - stepUV).rgb;
        vec3 c = texture(Sampler0, source + stepUV).rgb;
        vec3 d = texture(Sampler0, source + 2.0*stepUV).rgb;
        color.rgb = 0.28*color.rgb + a*vec3(.06,.14,.22) + b*vec3(.16,.22,.28)
                  + c*vec3(.28,.22,.16) + d*vec3(.22,.14,.06);
        color.rgb *= 1.0 - 0.16 * dispersion;
    }
    fragColor = mix(texture(Sampler0, uv), color, visible);
}
