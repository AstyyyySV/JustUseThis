#version 330 core

// A torus lying on the ground around the jump: uMajor x uMinor quads, generated from gl_VertexID.

uniform mat4 uViewProj;
uniform vec3 uCenter;
uniform float uRadius;
uniform float uTube;
uniform int uMajor;
uniform int uMinor;

out vec3 vNormal;
out vec3 vPosition;
out float vAngle;

const int CORNER_X[6] = int[6](0, 1, 1, 0, 1, 0);
const int CORNER_Y[6] = int[6](0, 0, 1, 0, 1, 1);
const float TAU = 6.28318530718;

void main() {
    int quad = gl_VertexID / 6;
    int corner = gl_VertexID - quad * 6;
    int i = quad / uMinor;
    int j = quad - i * uMinor;
    float theta = float(i + CORNER_X[corner]) / float(uMajor) * TAU;
    float phi = float(j + CORNER_Y[corner]) / float(uMinor) * TAU;
    vec3 around = vec3(cos(theta), 0.0, sin(theta));
    vec3 normal = around * cos(phi) + vec3(0.0, sin(phi), 0.0);
    vec3 position = uCenter + around * uRadius + normal * uTube;
    vNormal = normal;
    vPosition = position;
    vAngle = theta;
    gl_Position = uViewProj * vec4(position, 1.0);
}
