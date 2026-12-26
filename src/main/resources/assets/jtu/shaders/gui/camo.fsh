#version 150

in vec4 vertexColor;

uniform vec2 uLocation;
uniform vec2 uSize;
uniform vec2 uResolution;
uniform float uTime;

uniform float RadiusTopLeft;
uniform float RadiusTopRight;
uniform float RadiusBottomLeft;
uniform float RadiusBottomRight;

uniform vec4 color1;
uniform vec4 color2;
uniform vec4 color3;
uniform vec4 color4;

uniform float uSpeed;
uniform float uScale;
uniform float uWarp;
uniform float uShimmer;
uniform int uOctaves;
uniform int uPatternMode;
uniform float uGeoDensity;
uniform float uGeoSoftness;
uniform float uGeoJitter;
uniform vec2 uMouse;
uniform float uMouseRadius;
uniform float uMousePush;

uniform int uSkyMode;
uniform float uYaw;
uniform float uPitch;
uniform float uFov;

out vec4 fragColor;

const int MAX_CAMO_OCTAVES = 8;

vec2 hash(vec2 p) {
    p = vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)));
    return -1.0 + 2.0 * fract(sin(p) * 43758.5453123);
}

float gnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(dot(hash(i), f),
            dot(hash(i + vec2(1.0, 0.0)), f - vec2(1.0, 0.0)), u.x),
        mix(dot(hash(i + vec2(0.0, 1.0)), f - vec2(0.0, 1.0)),
            dot(hash(i + vec2(1.0, 1.0)), f - vec2(1.0, 1.0)), u.x),
        u.y
    );
}

float fbm(vec2 p, int oct) {
    float v = 0.0;
    float a = 0.5;
    mat2 rot = mat2(0.8776, 0.4794, -0.4794, 0.8776);
    for (int i = 0; i < MAX_CAMO_OCTAVES; i++) {
        if (i >= oct) {
            break;
        }
        v += a * gnoise(p);
        p = rot * p * 2.0 + vec2(100.0);
        a *= 0.5;
    }
    return v;
}

float roundedSDF(vec2 p, vec2 size, vec4 rad) {
    vec2 q = abs(p) - size + vec2(
        (p.x >= 0.0 ? (p.y >= 0.0 ? rad.z : rad.y) : (p.y >= 0.0 ? rad.w : rad.x))
    );
    float cornerRadius = (p.x >= 0.0 ? (p.y >= 0.0 ? rad.z : rad.y) : (p.y >= 0.0 ? rad.w : rad.x));
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - cornerRadius;
}

float smoothAlphaAA(float dist, vec2 resolution) {
    float pixel = max(length(fwidth(dist)), 0.0001);
    float aaWidth = pixel * (1920.0 / max(resolution.x, 1.0));
    return 1.0 - smoothstep(-aaWidth, aaWidth, dist);
}

float remap01(float value) {
    return clamp(value * 0.5 + 0.5, 0.0, 1.0);
}

float hash1(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

mat2 rotate2d(float angle) {
    float s = sin(angle);
    float c = cos(angle);
    return mat2(c, -s, s, c);
}

float sdBox(vec2 point, vec2 bounds) {
    vec2 delta = abs(point) - bounds;
    return length(max(delta, 0.0)) + min(max(delta.x, delta.y), 0.0);
}

float sdDiamond(vec2 point, float radius) {
    point = abs(point);
    return (point.x + point.y - radius) * 0.70710678;
}

float geometricPattern(vec2 centered, float density, float softness, float jitter, float time) {
    vec2 gridUv = centered * density;
    vec2 baseCell = floor(gridUv);
    vec2 local = fract(gridUv) - 0.5;
    float fill = 0.0;
    float edge = 0.0;

    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 offset = vec2(float(x), float(y));
            vec2 cell = baseCell + offset;
            vec2 rnd = hash(cell) * 0.5 + 0.5;
            vec2 point = local - offset - (rnd - 0.5) * jitter;
            float angle = (rnd.x - 0.5) * 1.5707963 + (hash1(cell + 17.0) - 0.5) * time * 0.12;
            point = rotate2d(angle) * point;

            float selector = hash1(cell + 31.7);
            float dist;
            if (selector < 0.33) {
                vec2 extents = mix(vec2(0.10, 0.07), vec2(0.30, 0.22), rnd);
                dist = sdBox(point, extents);
            } else if (selector < 0.66) {
                float radius = mix(0.12, 0.31, rnd.x);
                dist = sdDiamond(point, radius);
            } else {
                float radius = mix(0.11, 0.28, rnd.x);
                dist = length(point) - radius;
            }

            float localFill = 1.0 - smoothstep(-softness, softness, dist);
            float localEdge = 1.0 - smoothstep(softness * 0.6, softness * 1.6, abs(dist));
            fill = max(fill, localFill);
            edge = max(edge, localEdge);
        }
    }

    return clamp(fill * 0.88 + edge * 0.12, 0.0, 1.0);
}

void main() {
    vec2 pos = gl_FragCoord.xy - uLocation;
    vec2 halfSize = uSize * 0.5;
    vec2 p = pos - halfSize;

    vec4 radii = vec4(RadiusBottomLeft, RadiusBottomRight, RadiusTopRight, RadiusTopLeft);

    float dist = roundedSDF(p, halfSize, radii);
    float alpha = smoothAlphaAA(dist, uResolution);

    vec2 centered;
    if (uSkyMode == 1) {
        vec2 ndc = (gl_FragCoord.xy / uResolution) * 2.0 - 1.0;
        float aspect = uResolution.x / uResolution.y;
        float tanFov = tan(uFov * 0.5);
        vec3 ray = normalize(vec3(ndc.x * aspect * tanFov, ndc.y * tanFov, -1.0));
        float cp = cos(-uPitch), sp = sin(-uPitch);
        ray = vec3(ray.x, ray.y * cp - ray.z * sp, ray.y * sp + ray.z * cp);
        float cy = cos(-uYaw), sy = sin(-uYaw);
        ray = vec3(ray.x * cy + ray.z * sy, ray.y, -ray.x * sy + ray.z * cy);
        float horizLen = max(length(ray.xz), 0.0001);
        float elevation = acos(clamp(ray.y, -1.0, 1.0));
        centered = (ray.xz / horizLen) * (elevation / 3.14159) * 0.6;
    } else {
        vec2 uv = pos / uSize;
        centered = uv - 0.5;
        centered.x *= uSize.x / max(uSize.y, 1.0);
        vec2 mouseLocal = uMouse - uLocation;
        vec2 mouseDelta = pos - mouseLocal;
        float mouseDistance = length(mouseDelta);
        float mouseTouch = 1.0 - smoothstep(uMouseRadius, uMouseRadius * 1.55, mouseDistance);
        vec2 mouseDir = mouseDistance > 0.0001 ? mouseDelta / mouseDistance : vec2(0.0);
        float mouseBounce = 0.75 + 0.25 * sin(uTime * 18.0 - mouseDistance * 0.085);
        float mouseRepel = mouseTouch * mouseTouch * (uMousePush * mouseBounce);
        centered += mouseDir * mouseRepel;
    }

    float sc = uScale;
    float t = uTime * uSpeed;
    float w = uWarp;
    int oct = clamp(uOctaves, 1, MAX_CAMO_OCTAVES);
    int patternMode = uPatternMode;

    vec2 baseUv = centered * (1.6 + sc * 1.35);
    vec2 q = vec2(
        fbm(baseUv + vec2(0.0, t * 0.10), oct),
        fbm(baseUv + vec2(5.2, t * 0.12 + 1.3), oct)
    );

    vec2 warpUv = baseUv + q * (0.45 + w * 0.35);
    vec2 r = vec2(
        fbm(warpUv + vec2(1.7, t * 0.08 + 9.2), oct),
        fbm(warpUv + vec2(8.3, t * 0.10 + 2.8), oct)
    );

    vec2 detailUv = warpUv + r * (0.30 + w * 0.18);
    float macro = remap01(fbm(detailUv, oct));
    float secondary = remap01(fbm(detailUv * 1.9 - vec2(t * 0.06, -t * 0.04), max(oct - 1, 1)));
    float fine = remap01(gnoise(detailUv * 5.5 + q * 2.0));
    float zone = clamp(mix(macro, secondary, 0.35) + (fine - 0.5) * 0.18, 0.0, 1.0);
    float geometric = geometricPattern(
        centered + q * (0.08 + w * 0.04),
        max(1.0, uGeoDensity * (0.55 + sc * 0.45)),
        max(0.015, uGeoSoftness),
        max(0.0, uGeoJitter),
        t
    );

    if (patternMode == 1) {
        zone = clamp(mix(geometric, geometric * 0.72 + macro * 0.28, 0.55) + (fine - 0.5) * 0.08, 0.0, 1.0);
    }

    float patchA = smoothstep(patternMode == 1 ? 0.14 : 0.18, patternMode == 1 ? 0.34 : 0.42, zone);
    float patchB = smoothstep(patternMode == 1 ? 0.30 : 0.36, patternMode == 1 ? 0.56 : 0.63, zone);
    float patchC = smoothstep(patternMode == 1 ? 0.52 : 0.58, patternMode == 1 ? 0.78 : 0.86, zone);

    vec4 c = color1;
    c = mix(c, color2, patchA);
    c = mix(c, color3, patchB);
    c = mix(c, color4, patchC);

    float contour = smoothstep(0.42, 0.48, zone) - smoothstep(0.48, 0.54, zone);
    contour += smoothstep(0.69, 0.75, zone) - smoothstep(0.75, 0.81, zone);
    if (patternMode == 1) {
        contour += geometric * 0.10;
    }
    float shadow = smoothstep(0.20, 0.95, length(centered * vec2(0.95, 1.15)));
    float topLight = clamp(0.72 - centered.y * 1.15 - centered.x * 0.35, 0.0, 1.0);
    float sheen = pow(max(0.0, 1.0 - abs(centered.x + centered.y * 0.65 + fine * 0.22)), 5.0);

    c.rgb *= 0.92 + topLight * 0.18;
    c.rgb *= 1.0 - shadow * 0.12;
    c.rgb += contour * 0.055;
    c.rgb += sheen * 0.035;

    if (uShimmer > 0.0) {
        float shimmer = remap01(gnoise(detailUv * 8.0 + vec2(t * 1.1, -t * 0.9)));
        shimmer = pow(shimmer, 5.0) * uShimmer;
        c.rgb += mix(vec3(0.0), c.rgb * 0.35 + vec3(0.08), shimmer);
    }

    c.rgb = clamp(c.rgb, 0.0, 1.0);
    fragColor = vec4(c.rgb, alpha * c.a) * vertexColor;
}
