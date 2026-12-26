#version 330 core

in vec2 vUv;

uniform sampler2D uTexture;
uniform int uTextured;
// This entity's screen-space bounding box in window pixels: min.xy, max.xy.
uniform vec4 uBounds;

out vec4 fragColor;

void main() {
    // Cut out hair, capes and armour gaps exactly where the entity texture does.
    if (uTextured != 0 && texture(uTexture, vUv).a < 0.1) discard;
    vec2 size = max(uBounds.zw - uBounds.xy, vec2(1.0));
    vec2 local = clamp((gl_FragCoord.xy - uBounds.xy) / size, 0.0, 1.0);
    fragColor = vec4(local, 0.0, 1.0);
}
