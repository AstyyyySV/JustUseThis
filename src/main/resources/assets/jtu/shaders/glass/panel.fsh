#version 330 core

out vec4 fragColor;

uniform sampler2D u_backdrop;
uniform vec2 u_resolution;
uniform vec4 u_rect;
uniform float u_radius;
uniform float u_unit;
uniform vec4 u_tint;
uniform vec3 u_rim;
uniform float u_refraction;
uniform float u_brightness;
uniform vec2 u_mouse;
uniform float u_hoverRadius;
uniform float u_hoverStrength;

const float EDGE_DISTORT_WIDTH = 11.0;
const float RIM_WIDTH = 3.5;
const float RIM_INTENSITY = 0.45;
const float FROST_GRAIN_STRENGTH = 0.020;

float sqCornerNorm(vec2 q) {
    vec2 q2 = q * q;
    float n4 = sqrt(sqrt(dot(q2, q2)));
    return mix(length(q), n4, 0.40);
}

float roundedSDF(vec2 p, vec2 halfSize, float radius) {
    vec2 q = abs(p) - halfSize + vec2(radius);
    return min(max(q.x, q.y), 0.0) + sqCornerNorm(max(q, 0.0)) - radius;
}

float frostGrain(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715))));
}

void main() {
    vec2 halfSize = u_rect.zw * 0.5;
    vec2 p = gl_FragCoord.xy - u_rect.xy - halfSize;
    float radius = min(u_radius, min(halfSize.x, halfSize.y));
    float sdf = roundedSDF(p, halfSize, radius);
    if (sdf > 1.5) discard;

    vec2 grad = vec2(
        roundedSDF(p + vec2(0.75, 0.0), halfSize, radius) - roundedSDF(p - vec2(0.75, 0.0), halfSize, radius),
        roundedSDF(p + vec2(0.0, 0.75), halfSize, radius) - roundedSDF(p - vec2(0.0, 0.75), halfSize, radius));
    float gradLen = length(grad);
    grad = gradLen > 1e-4 ? grad / gradLen : vec2(0.0);

    float unit = max(u_unit, 0.25);
    float lens = 1.0 - clamp(-sdf / (EDGE_DISTORT_WIDTH * unit), 0.0, 1.0);
    lens = lens * lens * lens;
    vec2 uvOffset = grad * (lens * u_refraction * unit) / u_resolution;
    vec2 uv = clamp(gl_FragCoord.xy / u_resolution + uvOffset, vec2(0.0), vec2(1.0));
    vec3 rgb = texture(u_backdrop, uv).rgb * u_brightness;

    rgb = mix(rgb, u_tint.rgb, clamp(u_tint.a, 0.0, 1.0));
    float luma = dot(rgb, vec3(0.299, 0.587, 0.114));
    rgb = clamp(rgb + (frostGrain(gl_FragCoord.xy) - 0.5) * FROST_GRAIN_STRENGTH, vec3(0.0), vec3(1.0));

    float rim = 1.0 - clamp(-sdf / (RIM_WIDTH * unit), 0.0, 1.0);
    float topFacing = clamp(grad.y * 0.5 + 0.5, 0.0, 1.0);
    rgb += u_rim * (rim * rim * RIM_INTENSITY * (0.35 + 0.65 * topFacing) * (0.5 + luma));

    if (u_hoverStrength > 0.0 && u_mouse.x >= 0.0) {
        float hoverRadius = max(u_hoverRadius, 1.0);
        float hd = length(gl_FragCoord.xy - u_mouse) / hoverRadius;
        float halo = exp(-hd * hd * 2.2);
        float inside = clamp(-sdf / max(hoverRadius * 0.06, 1.0), 0.0, 1.0);
        rgb += u_rim * (halo * inside * u_hoverStrength * (0.55 + 0.45 * luma));
    }

    fragColor = vec4(clamp(rgb, vec3(0.0), vec3(1.0)), 1.0);
}
