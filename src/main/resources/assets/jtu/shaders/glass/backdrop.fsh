#version 330 core

in vec2 textureCoord;
out vec4 fragColor;

uniform sampler2D u_input;
uniform vec2 u_texel;
uniform float u_radius;
uniform int u_samplePairs;

const vec2 GOLDEN_ROT = vec2(-0.737368878, 0.675490294);
const int MAX_SAMPLE_PAIRS = 32;
const float SOURCE_DETAIL_MIX = 0.055;
const float MATERIAL_SATURATION = 1.075;
const float MATERIAL_LIFT = 0.010;
const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

void main() {
    float radius = max(u_radius, 1.0) * 3.0;
    int samplePairs = clamp(u_samplePairs, 1, MAX_SAMPLE_PAIRS);
    float invN = 1.0 / float(samplePairs);
    float sigma = radius * 0.5;
    float twoSig2 = 2.0 * sigma * sigma;

    vec2 dir = vec2(1.0, 0.0);
    vec3 source = texture(u_input, textureCoord).rgb;
    vec3 acc = source;
    float total = 1.0;
    for (int i = 0; i < MAX_SAMPLE_PAIRS; i++) {
        if (i >= samplePairs) break;
        float r = sqrt((float(i) + 0.5) * invN) * radius;
        float w = exp(-(r * r) / twoSig2);
        vec2 offset = u_texel * dir * r;
        vec2 uvA = clamp(textureCoord + offset, vec2(0.0), vec2(1.0));
        vec2 uvB = clamp(textureCoord - offset, vec2(0.0), vec2(1.0));
        acc += (texture(u_input, uvA).rgb + texture(u_input, uvB).rgb) * w;
        total += 2.0 * w;
        dir = vec2(dir.x * GOLDEN_ROT.x - dir.y * GOLDEN_ROT.y,
                   dir.x * GOLDEN_ROT.y + dir.y * GOLDEN_ROT.x);
    }

    vec3 blurred = acc / total;
    vec3 clean = mix(blurred, source, SOURCE_DETAIL_MIX);
    float luma = dot(clean, LUMA);
    clean = mix(vec3(luma), clean, MATERIAL_SATURATION);
    clean = mix(clean, vec3(1.0), MATERIAL_LIFT);
    fragColor = vec4(clamp(clean, vec3(0.0), vec3(1.0)), 1.0);
}
