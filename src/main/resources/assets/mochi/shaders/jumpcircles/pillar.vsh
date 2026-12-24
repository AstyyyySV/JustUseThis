#version 330 core

// An open cylinder standing on the ground: uSegments quads around, generated from gl_VertexID alone.

uniform mat4 uViewProj;
uniform vec3 uCenter;
uniform float uRadius;
uniform float uHeight;
uniform int uSegments;

out float vHeight;
out float vAngle;
out vec3 vNormal;
out vec3 vPosition;

const int CORNER_X[6] = int[6](0, 1, 1, 0, 1, 0);
const int CORNER_Y[6] = int[6](0, 0, 1, 0, 1, 1);

void main() {
    int segment = gl_VertexID / 6;
    int corner = gl_VertexID - segment * 6;
    float angle = float(segment + CORNER_X[corner]) / float(uSegments) * 6.28318530718;
    float h = float(CORNER_Y[corner]);
    vec3 normal = vec3(cos(angle), 0.0, sin(angle));
    // Slightly flared at the top, so the column reads as a rising plume rather than a tube.
    float radius = uRadius * (1.0 + 0.18 * h);
    vec3 position = uCenter + normal * radius + vec3(0.0, h * uHeight, 0.0);
    vHeight = h;
    vAngle = angle;
    vNormal = normal;
    vPosition = position;
    gl_Position = uViewProj * vec4(position, 1.0);
}
