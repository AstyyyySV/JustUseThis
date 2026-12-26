#version 330 core

// Spark streaks: each spark is a quad built on the CPU along its velocity (tail to head), facing the
// camera. aUv: x runs tail (-1) to head (1), y across (-1..1).

layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec2 aUv;
layout(location = 2) in vec2 aAlphaHeat;

uniform mat4 uViewProj;

out vec2 vUv;
out vec2 vAlphaHeat;

void main() {
    vUv = aUv;
    vAlphaHeat = aAlphaHeat;
    gl_Position = uViewProj * vec4(aPosition, 1.0);
}
