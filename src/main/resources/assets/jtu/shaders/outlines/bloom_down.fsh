#version 330 core

uniform sampler2D uSource;
uniform vec2 uSourceTexel;
uniform vec2 uTargetSize;

out vec4 fragColor;

vec4 tap(vec2 uv, float x, float y) {
    return texture(uSource, uv + vec2(x, y) * uSourceTexel);
}

// 13-tap dual-filter downsample on the full vec4, so the glow strength in alpha is carried too.
void main() {
    vec2 uv = gl_FragCoord.xy / uTargetSize;
    vec4 color = tap(uv, 0.0, 0.0) * 0.125;
    color += (tap(uv, -2.0, -2.0) + tap(uv, 2.0, -2.0) + tap(uv, -2.0, 2.0) + tap(uv, 2.0, 2.0)) * 0.03125;
    color += (tap(uv, 0.0, -2.0) + tap(uv, 0.0, 2.0) + tap(uv, -2.0, 0.0) + tap(uv, 2.0, 0.0)) * 0.0625;
    color += (tap(uv, -1.0, -1.0) + tap(uv, 1.0, -1.0) + tap(uv, -1.0, 1.0) + tap(uv, 1.0, 1.0)) * 0.125;
    fragColor = color;
}
