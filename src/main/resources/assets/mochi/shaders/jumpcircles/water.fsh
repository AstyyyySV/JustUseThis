#version 330 core

// Water mode's liquid tube, shaded as a solid, glossy body of white liquid light: lit from above with a
// cool shadow side, occluded where it meets the ground, with rippling surface detail, sharp wet specular
// highlights, caustic streaks sliding along it and a blue fresnel rim where the surface curves away from
// the camera. Fully opaque while it lives; only the last moments of its fade let the ground through.
//
// Scene pass (uEmission 0): premultiplied sRGB. Bloom pass (uEmission 1): a soft blue-white glow
// from the rim and highlights.

in vec3 vPosition;
in vec3 vNormal;
in vec3 vAlong;
in vec2 vSurface;

uniform vec3 uColor;
uniform vec3 uColorLinear;
uniform float uAlpha;
uniform float uTime;
uniform float uSeed;
uniform int uEmission;

out vec4 fragColor;

const vec3 FRINGE = vec3(0.5, 0.66, 1.0);
const vec3 SHADOW = vec3(0.42, 0.5, 0.72);
const float TAU = 6.28318530718;

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p, float period) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float x0 = mod(i.x, period);
    float x1 = mod(i.x + 1.0, period);
    float a = hash(vec2(x0, i.y));
    float b = hash(vec2(x1, i.y));
    float c = hash(vec2(x0, i.y + 1.0));
    float d = hash(vec2(x1, i.y + 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

vec3 toLinear(vec3 c) {
    return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(vec3(0.04045), c));
}

void main() {
    float seed = uSeed * 37.0;
    // Surface ripples: a bump field flowing along the tube, bending the normal.
    vec2 p = vec2(vSurface.x * 64.0 + seed, vSurface.y * 6.0 - uTime * 1.3);
    float h = noise(p, 64.0);
    float hx = noise(p + vec2(0.35, 0.0), 64.0) - h;
    float hy = noise(p + vec2(0.0, 0.35), 64.0) - h;
    vec3 normal = normalize(vNormal);
    vec3 bitangent = normalize(cross(normal, vAlong));
    normal = normalize(normal - (vAlong * hx + bitangent * hy) * 0.6);

    vec3 toCamera = normalize(-vPosition);
    vec3 lightDir = normalize(vec3(0.35, 1.0, 0.25));
    float facing = max(dot(normal, toCamera), 0.0);
    // Wrapped lambert: the top is lit white, the flanks roll off into a cool shadow.
    float lit = clamp((dot(normal, lightDir) + 0.3) / 1.3, 0.0, 1.0);
    // Contact occlusion: darker toward the underside, where the liquid presses on the ground.
    float lift = sin(vSurface.y * TAU);
    float occlusion = mix(0.5, 1.0, smoothstep(-0.55, 0.45, lift));
    float fresnel = pow(1.0 - facing, 3.0);
    vec3 halfway = normalize(lightDir + toCamera);
    float sheen = max(dot(normal, halfway), 0.0);
    float specular = pow(sheen, 110.0) * 1.8 + pow(sheen, 16.0) * 0.22;
    float caustic = pow(noise(vec2(vSurface.x * 30.0 + uTime * 0.8 + seed, vSurface.y * 3.0 + uTime * 1.7), 30.0), 3.0);

    vec3 base = mix(uColor, vec3(1.0), 0.4);
    vec3 body = mix(base * SHADOW, base, lit) * occlusion * (0.95 + 0.25 * caustic);
    vec3 color = mix(body, mix(uColor, FRINGE, 0.8), clamp(fresnel * 0.75, 0.0, 1.0)) + vec3(specular);

    if (uEmission != 0) {
        float glow = (0.12 + fresnel * 0.8 + specular * 0.5 + caustic * 0.15) * uAlpha;
        vec3 tint = mix(uColorLinear, toLinear(FRINGE), 0.45 + 0.5 * clamp(fresnel * 1.5, 0.0, 1.0));
        fragColor = vec4(tint * glow, glow);
        return;
    }
    // Solid: opaque until the fade has nearly run out, whatever the Intensity (which only drives the glow).
    float alpha = clamp(uAlpha * 2.5, 0.0, 1.0);
    fragColor = vec4(min(color, vec3(1.0)) * alpha, alpha);
}
