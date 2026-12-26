#version 330 core

uniform sampler2D uLevel;
uniform sampler2D uCoarse;
uniform vec2 uCoarseTexel;
uniform vec2 uTargetSize;
uniform float uGrowth;

out vec4 fragColor;

vec4 tap(vec2 uv, float x, float y) {
    return texture(uCoarse, uv + vec2(x, y) * uCoarseTexel);
}

void main() {
    vec2 uv = gl_FragCoord.xy / uTargetSize;
    // 3x3 tent at one coarse texel: 1 2 1 / 2 4 2 / 1 2 1.
    vec4 tent = tap(uv, 0.0, 0.0) * 4.0;
    tent += (tap(uv, -1.0, 0.0) + tap(uv, 1.0, 0.0) + tap(uv, 0.0, -1.0) + tap(uv, 0.0, 1.0)) * 2.0;
    tent += tap(uv, -1.0, -1.0) + tap(uv, 1.0, -1.0) + tap(uv, -1.0, 1.0) + tap(uv, 1.0, 1.0);
    fragColor = texture(uLevel, uv) + uGrowth / 16.0 * tent;
}
