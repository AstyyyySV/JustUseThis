#version 330

// Pyramid bloom, down pass: the 13-tap filter from Jimenez, "Next Generation Post Processing in Call
// of Duty: Advanced Warfare" (SIGGRAPH 2014). Five overlapping 2x2 boxes weighted 0.5 / 0.125 x 4
// keep the pyramid free of the pulsing and aliasing a plain bilinear chain shows while UI moves.
// The first pass (MOCHI_PREFILTER) applies a soft-knee threshold and a Karis average per box, so a
// single bright pixel (a glyph edge, a 1 px accent line) cannot turn into a flickering firefly.

layout(std140) uniform MochiBloom {
    vec4 Texel;     // 1 / source width, 1 / source height, radius, level weight
    vec4 Threshold; // threshold, knee, clamp, unused
    vec4 Composite; // intensity, core weight, level count, dither
};

uniform sampler2D Source;

in vec2 texCoord;
out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

#ifdef MOCHI_PREFILTER
vec3 karis(vec3 a, vec3 b, vec3 c, vec3 d) {
    float wa = 1.0 / (1.0 + luma(a));
    float wb = 1.0 / (1.0 + luma(b));
    float wc = 1.0 / (1.0 + luma(c));
    float wd = 1.0 / (1.0 + luma(d));
    return (a * wa + b * wb + c * wc + d * wd) / (wa + wb + wc + wd);
}

vec3 soften(vec3 color) {
    float brightness = max(color.r, max(color.g, color.b));
    float knee = max(Threshold.y, 1e-4);
    float soft = clamp(brightness - Threshold.x + knee, 0.0, 2.0 * knee);
    soft = soft * soft / (4.0 * knee);
    float contribution = max(soft, brightness - Threshold.x) / max(brightness, 1e-4);
    return min(color * contribution, vec3(Threshold.z));
}
#endif

void main() {
    vec2 t = Texel.xy;
    vec3 a = texture(Source, texCoord + t * vec2(-2.0, -2.0)).rgb;
    vec3 b = texture(Source, texCoord + t * vec2( 0.0, -2.0)).rgb;
    vec3 c = texture(Source, texCoord + t * vec2( 2.0, -2.0)).rgb;
    vec3 d = texture(Source, texCoord + t * vec2(-2.0,  0.0)).rgb;
    vec3 e = texture(Source, texCoord).rgb;
    vec3 f = texture(Source, texCoord + t * vec2( 2.0,  0.0)).rgb;
    vec3 g = texture(Source, texCoord + t * vec2(-2.0,  2.0)).rgb;
    vec3 h = texture(Source, texCoord + t * vec2( 0.0,  2.0)).rgb;
    vec3 i = texture(Source, texCoord + t * vec2( 2.0,  2.0)).rgb;
    vec3 j = texture(Source, texCoord + t * vec2(-1.0, -1.0)).rgb;
    vec3 k = texture(Source, texCoord + t * vec2( 1.0, -1.0)).rgb;
    vec3 l = texture(Source, texCoord + t * vec2(-1.0,  1.0)).rgb;
    vec3 m = texture(Source, texCoord + t * vec2( 1.0,  1.0)).rgb;

#ifdef MOCHI_PREFILTER
    vec3 result = karis(j, k, l, m) * 0.5
            + karis(a, b, d, e) * 0.125
            + karis(b, c, e, f) * 0.125
            + karis(d, e, g, h) * 0.125
            + karis(e, f, h, i) * 0.125;
    result = soften(result);
#else
    vec3 result = e * 0.125
            + (a + c + g + i) * 0.03125
            + (b + d + f + h) * 0.0625
            + (j + k + l + m) * 0.125;
#endif
    fragColor = vec4(max(result, vec3(0.0)), 1.0);
}
