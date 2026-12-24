#version 330

// Pyramid bloom, up pass: a 3x3 tent filter over the smaller level, added onto the next larger level
// by the pipeline's additive blend. Level weights shape the falloff: wide levels contribute less so
// the halo reads as light rather than fog.

layout(std140) uniform MochiBloom {
    vec4 Texel;     // 1 / source width, 1 / source height, radius, level weight
    vec4 Threshold;
    vec4 Composite;
};

uniform sampler2D Source;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 t = Texel.xy * Texel.z;
    vec3 s = texture(Source, texCoord).rgb * 4.0;
    s += (texture(Source, texCoord + vec2(-t.x, 0.0)).rgb
            + texture(Source, texCoord + vec2(t.x, 0.0)).rgb
            + texture(Source, texCoord + vec2(0.0, -t.y)).rgb
            + texture(Source, texCoord + vec2(0.0, t.y)).rgb) * 2.0;
    s += texture(Source, texCoord + vec2(-t.x, -t.y)).rgb
            + texture(Source, texCoord + vec2(t.x, -t.y)).rgb
            + texture(Source, texCoord + vec2(-t.x, t.y)).rgb
            + texture(Source, texCoord + vec2(t.x, t.y)).rgb;
    fragColor = vec4(s * (Texel.w / 16.0), 1.0);
}
