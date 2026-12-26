#version 150

in vec2 a_position;

uniform float uAlpha;

out vec4 vertexColor;

void main() {
    vertexColor = vec4(1.0, 1.0, 1.0, uAlpha);
    gl_Position = vec4(a_position, 0.0, 1.0);
}
