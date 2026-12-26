#version 330 core

// Lays the blurred light of the jump circles onto the frame (screen blend, alpha untouched).
// uBloom: linear light, premultiplied (rgb = colour x intensity, a = intensity).

uniform sampler2D uBloom;
uniform vec2 uBloomTexel;
uniform vec2 uResolution;
uniform float uExposure;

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
    vec4 bloom = tap(uv, 0.0, 0.0) * 4.0;
    bloom += (tap(uv, -1.0, 0.0) + tap(uv, 1.0, 0.0) + tap(uv, 0.0, -1.0) + tap(uv, 0.0, 1.0)) * 2.0;
    bloom += tap(uv, -1.0, -1.0) + tap(uv, 1.0, -1.0) + tap(uv, -1.0, 1.0) + tap(uv, 1.0, 1.0);
    bloom = max(bloom / 16.0, 0.0);

    vec3 light = bloom.rgb * uExposure;
    float peak = max(max(light.r, light.g), light.b);
    if (peak <= 1e-5) discard;
    // Filmic shoulder on the brightest channel; the hottest light drifts towards a white core.
    float mapped = 1.0 - exp(-peak);
    vec3 glow = light * (mapped / peak);
    glow = mix(glow, vec3(mapped), smoothstep(0.55, 2.5, peak) * 0.35);
    vec3 srgb = toSrgb(glow);

    float level = max(max(srgb.r, srgb.g), srgb.b);
    srgb += (hash(gl_FragCoord.xy) - 0.5) / 255.0 * min(1.0, level * 64.0);
    fragColor = vec4(max(srgb, 0.0), 0.0);
}
