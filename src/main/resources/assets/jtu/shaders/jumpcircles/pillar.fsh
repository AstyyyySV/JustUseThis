#version 330 core

// A column of streaming energy: fbm wisps and thin streaks scroll up the shell, it is brightest
// where it is seen edge-on (fresnel), fades towards the top, and burns away from the top down as
// uDissolve rises, with a glowing edge where it is burning.

in float vHeight;
in float vAngle;
in vec3 vNormal;
in vec3 vPosition;

uniform vec3 uColor;
uniform vec3 uColorLinear;
uniform float uAlpha;
uniform float uDissolve;
uniform float uTime;
uniform float uSeed;
uniform int uEmission;

out vec4 fragColor;

const float TAU = 6.28318530718;

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

// Value noise that tiles every `period` cells along x, so it wraps seamlessly around the column.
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

float fbm(vec2 p, float period) {
    float value = 0.0;
    float amplitude = 0.55;
    for (int octave = 0; octave < 4; octave++) {
        value += amplitude * noise(p, period);
        p *= 2.0;
        period *= 2.0;
        amplitude *= 0.5;
    }
    return value;
}

void main() {
    vec3 toCamera = normalize(-vPosition);
    float facing = abs(dot(normalize(vNormal), toCamera));
    float edge = pow(1.0 - facing, 2.0);

    float u = vAngle / TAU;
    float wisps = fbm(vec2(u * 8.0 + uSeed * 8.0, vHeight * 3.0 - uTime * 1.6), 8.0);
    float streaks = pow(noise(vec2(u * 40.0 + uSeed * 40.0, vHeight * 1.2 - uTime * 2.6), 40.0), 4.0) * 2.2;

    float foot = smoothstep(0.0, 0.08, vHeight);
    float fall = pow(1.0 - vHeight, 1.4) * foot;

    // Burns away from the top down: the field is lowest at the top, so it falls under the threshold first.
    float field = wisps * 0.6 + (1.0 - vHeight) * 0.4;
    float keep = smoothstep(uDissolve, uDissolve + 0.1, field);
    float burn = uDissolve > 0.001 ? (1.0 - smoothstep(0.0, 0.03, abs(field - uDissolve - 0.02))) * (0.4 + 0.6 * edge) : 0.0;

    float body = (0.1 + 0.9 * edge) * (0.35 + 1.1 * wisps + streaks) * fall * keep;
    float light = (body + burn * 0.75 * fall) * uAlpha;
    if (light < 0.002) discard;

    if (uEmission != 0) {
        float hot = (body * 1.2 + burn * 0.9 * fall) * uAlpha;
        fragColor = vec4(uColorLinear * hot, hot);
        return;
    }
    vec3 color = mix(uColor, vec3(1.0), clamp(burn + streaks * 0.3, 0.0, 1.0) * 0.6);
    float shown = clamp(light, 0.0, 1.0);
    fragColor = vec4(color * shown, shown * 0.35);
}
