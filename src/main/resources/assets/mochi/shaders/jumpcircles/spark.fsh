#version 330 core

// A streak of light: a thin hot core with a soft halo, brightest at its head and fading along its
// tail. Heat leans the core towards white.

in vec2 vUv;
in vec2 vAlphaHeat;

uniform vec3 uColor;
uniform vec3 uColorLinear;
uniform int uEmission;

out vec4 fragColor;

void main() {
    float along = clamp((vUv.x + 1.0) * 0.5, 0.0, 1.0);
    float head = pow(along, 1.6) * (1.0 - smoothstep(0.9, 1.0, along));
    float across = vUv.y * vUv.y;
    float core = exp(-across * 14.0) * head;
    float halo = exp(-across * 3.0) * head * 0.45;
    float alpha = vAlphaHeat.x;
    float light = (core + halo) * alpha;
    if (light < 0.002) discard;

    if (uEmission != 0) {
        float hot = (core * 3.2 + halo * 0.9) * alpha;
        fragColor = vec4(uColorLinear * hot, hot);
        return;
    }
    vec3 color = mix(uColor, vec3(1.0), clamp(core * vAlphaHeat.y, 0.0, 1.0) * 0.8);
    float shown = clamp(light, 0.0, 1.0);
    fragColor = vec4(color * shown, shown * 0.6);
}
