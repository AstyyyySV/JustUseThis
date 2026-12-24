#version 330 core

// Adds the outline bloom onto the frame (screen blend; alpha untouched).
//
// uBloom holds linear light, premultiplied: rgb = colour x intensity, a = intensity. Outside the
// body that is the outer bloom. Inside it, Inner Bloom sets how much of that light comes through
// and makes the whole body glow evenly in its own colour (the body also emits into the source).

uniform sampler2D uBloom;
uniform sampler2D uSilhouette;
uniform sampler2D uField;
uniform vec2 uBloomTexel;
uniform vec2 uResolution;
// Strength x the radius normalisation: maps blurred intensity to light.
uniform float uExposure;
// 0..2: 0 keeps the body clean, 1 a steady glow, 2 a bright one.
uniform float uInnerBloom;

out vec4 fragColor;

vec3 toSrgb(vec3 c) {
    c = max(c, 0.0);
    return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec4 tap(vec2 uv, float x, float y) {
    return texture(uBloom, uv + vec2(x, y) * uBloomTexel * 0.5);
}

void main() {
    vec2 uv = gl_FragCoord.xy / uResolution;
    // 3x3 tent at half a bloom texel: a smooth upsample to full resolution.
    vec4 bloom = tap(uv, 0.0, 0.0) * 4.0;
    bloom += (tap(uv, -1.0, 0.0) + tap(uv, 1.0, 0.0) + tap(uv, 0.0, -1.0) + tap(uv, 0.0, 1.0)) * 2.0;
    bloom += tap(uv, -1.0, -1.0) + tap(uv, 1.0, -1.0) + tap(uv, -1.0, 1.0) + tap(uv, 1.0, 1.0);
    bloom /= 16.0;
    bloom = max(bloom, 0.0);

    ivec2 pixel = ivec2(gl_FragCoord.xy);
    bool inside = texelFetch(uSilhouette, pixel, 0).a > 0.5;
    float depth = 0.0;
    if (inside) {
        vec2 seed = texelFetch(uField, pixel, 0).xy;
        depth = seed.x >= 0.0 ? distance(gl_FragCoord.xy, seed) : 1e6;
    }
    // 0 on the outline, 1 two pixels into the body: the body's edge never shows as a seam.
    float body = inside ? smoothstep(0.0, 2.0, depth) : 0.0;

    // Outside the body: the halo. Inside: Inner Bloom sets how much of the bloom comes through, and
    // the whole body glows evenly in the outline's colour on top of it. 0 keeps the body clean.
    float inner = min(uInnerBloom, 2.0);
    vec3 light = bloom.rgb * uExposure * mix(1.0, min(inner, 1.0), body);

    if (inside && inner > 0.0 && bloom.a > 1e-5) {
        // The body's own colour (it emits into the bloom source), at full saturation.
        vec3 tint = bloom.rgb / bloom.a;
        float reach = smoothstep(0.0, 0.02, bloom.a);
        light += tint * reach * body * inner * 0.3 * min(uExposure * 1.6, 2.5);
    }

    // Filmic shoulder on the brightest channel, so colours keep their hue as they saturate; the
    // hottest parts drift towards a white core like real light does.
    float peak = max(max(light.r, light.g), light.b);
    if (peak <= 1e-5) discard;
    float mapped = 1.0 - exp(-peak);
    vec3 glow = light * (mapped / peak);
    glow = mix(glow, vec3(mapped), smoothstep(0.55, 2.5, peak) * 0.35);
    vec3 srgb = toSrgb(glow);

    // Dither away the banding of 8-bit gradients.
    float level = max(max(srgb.r, srgb.g), srgb.b);
    srgb += (hash(gl_FragCoord.xy) - 0.5) / 255.0 * min(1.0, level * 64.0);
    fragColor = vec4(max(srgb, 0.0), 0.0);
}
