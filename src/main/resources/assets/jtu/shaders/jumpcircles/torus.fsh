#version 330 core

// The shockwave tube: a lit neon torus. The core is brightest where the surface faces the camera,
// the rim catches a fresnel glow, a specular highlight from above gives it a real 3D surface, and a
// pulse travels around it.

in vec3 vNormal;
in vec3 vPosition;
in float vAngle;

uniform vec3 uColor;
uniform vec3 uColorLinear;
uniform float uAlpha;
uniform float uTime;
uniform float uSeed;
uniform int uEmission;

out vec4 fragColor;

void main() {
    vec3 normal = normalize(vNormal);
    vec3 toCamera = normalize(-vPosition);
    float facing = abs(dot(normal, toCamera));
    float core = pow(facing, 0.8);
    float rim = pow(1.0 - facing, 3.0) * 0.7;
    vec3 lightDir = normalize(vec3(0.35, 1.0, 0.25));
    vec3 halfway = normalize(lightDir + toCamera);
    float specular = pow(max(dot(normal, halfway), 0.0), 56.0) * 1.4;
    float pulse = 0.8 + 0.2 * sin(vAngle * 10.0 - uTime * 9.0 + uSeed * 6.0);

    float light = (core * 0.85 + rim + specular) * pulse * uAlpha;
    if (light < 0.002) discard;

    if (uEmission != 0) {
        float hot = (core * 1.9 + specular * 1.6 + rim * 0.6) * pulse * uAlpha;
        fragColor = vec4(uColorLinear * hot, hot);
        return;
    }
    vec3 color = mix(uColor, vec3(1.0), clamp(core * 0.55 + specular, 0.0, 1.0));
    float shown = clamp(light, 0.0, 1.0);
    fragColor = vec4(color * shown, shown * 0.85);
}
