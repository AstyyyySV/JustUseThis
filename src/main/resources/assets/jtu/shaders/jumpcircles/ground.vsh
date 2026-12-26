#version 330 core

// A square on the ground plane around the jump; everything on it is drawn analytically by ground.fsh.
// Positions are camera-relative, as the world pass draws them.

uniform mat4 uViewProj;
uniform vec3 uCenter;
uniform float uExtent;

out vec2 vLocal;

const vec2 CORNERS[6] = vec2[6](vec2(-1.0, -1.0), vec2(1.0, -1.0), vec2(1.0, 1.0),
                                vec2(-1.0, -1.0), vec2(1.0, 1.0), vec2(-1.0, 1.0));

void main() {
    vec2 corner = CORNERS[gl_VertexID] * uExtent;
    vLocal = corner;
    gl_Position = uViewProj * vec4(uCenter + vec3(corner.x, 0.0, corner.y), 1.0);
}
