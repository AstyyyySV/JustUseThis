#version 330 core

uniform sampler2D uSilhouette;

out vec4 fragSeed;

bool inside(ivec2 p, ivec2 size) {
    // Off screen counts as more of the same pixel, so the screen border never seeds.
    return texelFetch(uSilhouette, clamp(p, ivec2(0), size - 1), 0).a > 0.5;
}

void main() {
    ivec2 size = textureSize(uSilhouette, 0);
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec2 seed = vec2(-1.0);
    if (inside(p, size)
            && (!inside(p + ivec2(1, 0), size) || !inside(p - ivec2(1, 0), size)
                || !inside(p + ivec2(0, 1), size) || !inside(p - ivec2(0, 1), size))) {
        seed = gl_FragCoord.xy;
    }
    fragSeed = vec4(seed, 0.0, 0.0);
}
