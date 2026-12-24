#version 330

// Pyramid bloom, composite: tent-upsamples the accumulated pyramid, adds a little of the sharp
// emissive core, tone maps the HDR sum with a soft shoulder (1 - e^-x) so stacked glows saturate
// instead of clipping, dithers, and is added onto the frame by the pipeline's additive blend.

layout(std140) uniform MochiBloom {
    vec4 Texel;     // 1 / pyramid width, 1 / pyramid height, radius, unused
    vec4 Threshold;
    vec4 Composite; // intensity, core weight, level count, dither amplitude
};

uniform sampler2D Source;
uniform sampler2D Core;

in vec2 texCoord;
out vec4 fragColor;

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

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
    vec3 bloom = s / 16.0 / max(Composite.z, 1.0);
    bloom += texture(Core, texCoord).rgb * Composite.y;
    vec3 hdr = bloom * Composite.x;
    vec3 mapped = vec3(1.0) - exp(-hdr);
    float n = ign(gl_FragCoord.xy) + ign(gl_FragCoord.xy + vec2(29.0, 71.0)) - 1.0;
    mapped = max(mapped + n * Composite.w, vec3(0.0));
    fragColor = vec4(mapped, 0.0);
}
