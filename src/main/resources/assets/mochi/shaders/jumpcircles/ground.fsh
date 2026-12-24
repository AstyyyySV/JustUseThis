#version 330 core

// The ground layer: a rotating magic circle (three rune rings, a tick dial, turning arc segments), a pool of light on the ground under it, and ripple waves running out across the ground.
// Every line is anti-aliased from its screen-space footprint, so it stays crisp near and far.
//
// Scene pass (uEmission 0): premultiplied sRGB, alpha below the colour so it lights more than covers.
// Bloom pass (uEmission 1): linear light, rgb = colour x intensity, a = intensity.

in vec2 vLocal;

uniform vec3 uColor;
uniform vec3 uColorLinear;
uniform float uCircleRadius;
uniform float uCircleAlpha;
uniform float uSpin;
uniform float uWaveRadius;
uniform float uWaveAlpha;
uniform float uPoolRadius;
uniform float uPoolAlpha;
uniform float uTime;
uniform int uEmission;

out vec4 fragColor;

const float TAU = 6.28318530718;

// 1 on a line |d| < width, fading over aa.
float stroke(float d, float width, float aa) {
    return 1.0 - smoothstep(width, width + aa, abs(d));
}

void main() {
    float r = length(vLocal);
    float angle = atan(vLocal.y, vLocal.x);
    float aa = max(fwidth(r), 1e-4) * 1.3;

    float circle = 0.0;
    float R = uCircleRadius;
    if (uCircleAlpha > 0.001 && R > 0.02) {
        float w = 0.006 + R * 0.004;
        // Rune rings.
        circle += stroke(r - R, w * 1.4, aa) * 1.1;
        circle += stroke(r - R * 0.88, w * 0.7, aa) * 0.75;
        circle += stroke(r - R * 0.6, w, aa) * 0.9;
        circle += stroke(r - R * 0.2, w * 0.8, aa) * 0.7;

        // Tick dial between 0.88R and R; every sixth tick runs the full band. The angular footprint
        // comes from the radius, not the angle, so there is no seam where atan wraps.
        float ticks = 72.0;
        float x = angle / TAU * ticks + uSpin * 3.0;
        float toTick = abs(fract(x + 0.5) - 0.5);
        float tickAa = aa / max(r * TAU / ticks, 1e-4);
        float major = step(mod(floor(x + 0.5), 6.0), 0.5);
        float inner = mix(R * 0.92, R * 0.885, major);
        float band = smoothstep(inner - aa, inner + aa, r) * (1.0 - smoothstep(R * 0.985 - aa, R * 0.985 + aa, r));
        circle += (1.0 - smoothstep(0.09, 0.09 + tickAa, toTick)) * band * (0.55 + 0.45 * major);

        // Three arc segments turning the other way in the band between the inner rings.
        float arcR = R * 0.74;
        float arcBand = stroke(r - arcR, R * 0.035, aa);
        float s = fract(angle / TAU * 3.0 - uSpin * 1.6);
        float arcAa = aa / max(r * TAU / 3.0, 1e-4);
        float arcs = smoothstep(0.0, arcAa + 0.01, s) * (1.0 - smoothstep(0.58 - arcAa - 0.01, 0.58, s));
        circle += arcBand * arcs * 0.55;
        circle += stroke(r - arcR, w * 0.6, aa) * (1.0 - arcs) * 0.35;

        // A shimmer running around the circle.
        circle *= 0.82 + 0.18 * sin(angle * 7.0 - uTime * 5.0) * sin(angle * 3.0 + uTime * 2.3);
        circle *= uCircleAlpha;
    }

    // Ripples running outward behind a bright front.
    float ripple = 0.0;
    if (uWaveAlpha > 0.001) {
        float wr = uWaveRadius;
        float behind = smoothstep(wr - 0.9, wr, r) * (1.0 - smoothstep(wr, wr + aa * 2.0, r));
        float waves = pow(0.5 + 0.5 * sin((r - wr) * 38.0), 6.0);
        ripple = (behind * waves * 0.45 + stroke(r - wr, 0.012, aa) * 0.9) * uWaveAlpha;
    }

    // The ground lit from the effect above it.
    float pool = uPoolAlpha * exp(-(r * r) / max(uPoolRadius * uPoolRadius, 1e-4) * 2.2);

    float light = circle + ripple + pool * 0.55;
    if (light < 0.002) discard;

    if (uEmission != 0) {
        float hot = circle * 1.7 + ripple * 1.3 + pool * 0.35;
        fragColor = vec4(uColorLinear * hot, hot);
        return;
    }
    float lines = clamp(circle + ripple, 0.0, 1.0);
    vec3 color = mix(uColor, vec3(1.0), lines * 0.5);
    float shown = clamp(light, 0.0, 1.0);
    fragColor = vec4(color * shown, clamp(lines * 0.7 + pool * 0.1, 0.0, 1.0));
}
