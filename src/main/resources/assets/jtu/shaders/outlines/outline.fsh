#version 330 core

uniform sampler2D uSilhouette;
uniform sampler2D uField;
// Screen size in pixels, and the size of the target this pass draws into (half size for bloom).
uniform vec2 uResolution;
uniform vec2 uTarget;

uniform float uWidth;
uniform float uOuterGlow;
uniform float uInnerGlow;

// 0 = Solid, 1 = Gradient, 2 = Chroma.
uniform int uMode;
uniform vec4 uColor1;
uniform vec4 uColor2;
uniform vec4 uColor3;
uniform vec4 uColor4;
uniform float uChromaScale;
uniform float uChromaPhase;

uniform int uFill;
uniform vec3 uFillColor;
uniform float uFillAlpha;

// 0 = normal draw, 1 = bloom source.
uniform int uEmission;
// 0..2: how strongly the whole body lights up (bloom source and composite).
uniform float uInnerBloom;

out vec4 fragColor;

vec3 easedHue(float h) {
    vec3 rgb = clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
    rgb = rgb * rgb * (3.0 - 2.0 * rgb);
    return mix(vec3(1.0), rgb, 0.92);
}

vec4 outlineColor(vec2 local) {
    if (uMode == 1) {
        vec4 top = mix(uColor1, uColor2, local.x);
        vec4 bottom = mix(uColor3, uColor4, local.x);
        return mix(bottom, top, local.y);
    }
    if (uMode == 2) {
        float h = fract((local.x + local.y * 0.35) * uChromaScale - uChromaPhase);
        return vec4(easedHue(h), uColor1.a);
    }
    return uColor1;
}

vec3 toLinear(vec3 c) {
    return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(vec3(0.04045), c));
}

ivec2 texelAt(vec2 px) {
    return clamp(ivec2(floor(px)), ivec2(0), ivec2(uResolution) - 1);
}

void main() {
    vec2 uv = gl_FragCoord.xy / uTarget;
    vec2 px = uv * uResolution;
    float pixel = max(1.0, uResolution.x / uTarget.x);
    float aa = 0.6 * pixel;

    ivec2 ip = texelAt(px);
    vec4 silhouette = texelFetch(uSilhouette, ip, 0);
    bool inside = silhouette.a > 0.5;
    vec2 seed = texelFetch(uField, ip, 0).xy;
    bool hasSeed = seed.x >= 0.0;
    float d = hasSeed ? distance(px, seed) : 1e6;
    float sd = inside ? -(d + 0.5) : d - 0.5;
    if (!inside && sd > uWidth + uOuterGlow + aa) discard;

    // Outside the body every pixel takes the coordinate of the body pixel nearest to it.
    vec2 local = inside ? silhouette.rg : texelFetch(uSilhouette, texelAt(seed), 0).rg;
    vec4 color = outlineColor(local);

    // Inside the body the band only covers the rim. The share of the 3x3 neighbourhood that is
    // outside smooths the silhouette's pixel steps on that inner side.
    float innerEdge = 1.0;
    if (inside) {
        int outsideCount = 0;
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                if (texelFetch(uSilhouette, texelAt(px + vec2(x, y) * pixel), 0).a <= 0.5) outsideCount++;
            }
        }
        innerEdge = smoothstep(0.0, 0.45, float(outsideCount) / 9.0);
    }
    float coverage = innerEdge * (1.0 - smoothstep(uWidth - aa, uWidth + aa, sd));

    if (uEmission != 0) {
        // Bloom source, in linear light: the band at full strength, the outer glow's falloff, and the
        // whole body evenly with Inner Bloom, so the bloom radiates from all of it.
        float light = coverage;
        if (inside) light = max(light, 0.45 * min(uInnerBloom, 2.0));
        if (!inside && uOuterGlow > 0.0) {
            float t = clamp(1.0 - (sd - uWidth) / uOuterGlow, 0.0, 1.0);
            light = max(light, 0.65 * t * t);
        }
        light *= color.a;
        if (light <= 0.002) discard;
        fragColor = vec4(toLinear(color.rgb), light);
        return;
    }

    float baseA = 0.0;
    vec3 baseRgb = color.rgb;
    if (inside) {
        if (uFill != 0) {
            baseA = uFillAlpha;
            baseRgb = uMode == 0 ? uFillColor : color.rgb;
        }
        if (uInnerGlow > 0.0) {
            float t = clamp(1.0 + sd / uInnerGlow, 0.0, 1.0);
            float glow = t * t * color.a;
            float a = glow + baseA * (1.0 - glow);
            if (a > 0.0) baseRgb = (color.rgb * glow + baseRgb * baseA * (1.0 - glow)) / a;
            baseA = a;
        }
    } else if (uOuterGlow > 0.0) {
        float t = clamp(1.0 - (sd - uWidth) / uOuterGlow, 0.0, 1.0);
        baseA = t * t * color.a;
        baseRgb = color.rgb;
    }

    float alpha = baseA * (1.0 - coverage) + color.a * coverage;
    if (alpha <= 0.002) discard;
    vec3 rgb = (baseRgb * baseA * (1.0 - coverage) + color.rgb * color.a * coverage) / alpha;
    fragColor = vec4(rgb, alpha);
}
