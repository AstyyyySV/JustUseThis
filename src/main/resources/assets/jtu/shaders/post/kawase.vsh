#version 330 core

layout (location = 0) in vec2 a_position;

out vec2 textureCoord;

void main() {
    // Minecraft 1.21.11 presents the color texture without a vertical texture flip.
    textureCoord = (a_position + 1.0) * 0.5;
    gl_Position = vec4(a_position, 0.0, 1.0);
}
