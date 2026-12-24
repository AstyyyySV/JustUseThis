#version 330 core

uniform sampler2D uField;
uniform int uStep;

out vec4 fragSeed;

void main() {
    ivec2 size = textureSize(uField, 0);
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec2 best = vec2(-1.0);
    float bestDistance = 1e20;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            ivec2 q = p + ivec2(x, y) * uStep;
            if (any(lessThan(q, ivec2(0))) || any(greaterThanEqual(q, size))) continue;
            vec2 seed = texelFetch(uField, q, 0).xy;
            if (seed.x < 0.0) continue;
            vec2 delta = seed - gl_FragCoord.xy;
            float distance2 = dot(delta, delta);
            if (distance2 < bestDistance) {
                bestDistance = distance2;
                best = seed;
            }
        }
    }
    fragSeed = vec4(best, 0.0, 0.0);
}
