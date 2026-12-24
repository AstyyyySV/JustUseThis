#version 330 core

// Water mode: a liquid tube lying on the ground - a torus whose centre line is a slowly morphing blob
// (a few drifting low harmonics plus a fine ripple), whose thickness swells and thins along its length,
// and whose cross-section is flattened like a puddle of liquid. Generated from gl_VertexID; the normal
// comes from the deformed surface itself (finite differences), so the lighting follows every wobble.

uniform mat4 uViewProj;
uniform vec3 uCenter;
uniform float uRadius;
uniform float uWidth;
uniform float uTime;
uniform float uSeed;
uniform int uMajor;
uniform int uMinor;

out vec3 vPosition;
out vec3 vNormal;
out vec3 vAlong;
out vec2 vSurface;

const int CORNER_X[6] = int[6](0, 1, 1, 0, 1, 0);
const int CORNER_Y[6] = int[6](0, 0, 1, 0, 1, 1);
const float TAU = 6.28318530718;

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

// Value noise that tiles every `period` cells along x, so it wraps seamlessly around the ring.
float noise(vec2 p, float period) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float x0 = mod(i.x, period);
    float x1 = mod(i.x + 1.0, period);
    float a = hash(vec2(x0, i.y));
    float b = hash(vec2(x1, i.y));
    float c = hash(vec2(x0, i.y + 1.0));
    float d = hash(vec2(x1, i.y + 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

vec3 surface(float theta, float phi) {
    float seed = uSeed * 37.0;
    float u = theta / TAU;
    float blob = 0.075 * sin(2.0 * theta + seed * 1.3 + uTime * 1.1)
            + 0.055 * sin(3.0 * theta + seed * 2.7 - uTime * 1.4)
            + 0.035 * sin(4.0 * theta + seed * 0.7 + uTime * 1.9);
    float ripple = (noise(vec2(u * 9.0 + seed, uTime * 1.5), 9.0) - 0.5) * 0.05;
    float radius = uRadius * (1.0 + blob + ripple);
    float width = uWidth * (0.85 + 0.3 * noise(vec2(u * 5.0 + seed * 3.0, uTime * 1.1 + 3.0), 5.0));
    float height = width * 0.78;
    vec3 around = vec3(cos(theta), 0.0, sin(theta));
    // The body sits on the ground: its lowest point a little under it, hidden by the ground.
    return uCenter + around * (radius + cos(phi) * width) + vec3(0.0, height * (0.5 + sin(phi)), 0.0);
}

void main() {
    int quad = gl_VertexID / 6;
    int corner = gl_VertexID - quad * 6;
    int i = quad / uMinor;
    int j = quad - i * uMinor;
    float theta = float(i + CORNER_X[corner]) / float(uMajor) * TAU;
    float phi = float(j + CORNER_Y[corner]) / float(uMinor) * TAU;

    vec3 position = surface(theta, phi);
    float e = 0.002;
    vec3 along = surface(theta + e, phi) - surface(theta - e, phi);
    vec3 across = surface(theta, phi + e * 4.0) - surface(theta, phi - e * 4.0);
    vec3 normal = normalize(cross(across, along));
    // Keep it pointing out of the tube.
    vec3 centre = surface(theta, phi + 3.14159265) * 0.5 + position * 0.5;
    if (dot(normal, position - centre) < 0.0) normal = -normal;

    vPosition = position;
    vNormal = normal;
    vAlong = normalize(along);
    vSurface = vec2(theta / TAU, phi / TAU);
    gl_Position = uViewProj * vec4(position, 1.0);
}
