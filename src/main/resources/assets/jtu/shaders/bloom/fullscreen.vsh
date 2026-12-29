#version 330

// Fullscreen triangle generated from gl_VertexID (no vertex buffer), shared by every bloom and
// backdrop pass. texCoord covers 0..1 over the visible area.

out vec2 texCoord;

void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv;
}
