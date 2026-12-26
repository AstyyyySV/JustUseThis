#version 330 core

layout (location = 0) in vec2 a_position;

uniform vec2 u_resolution;
uniform vec2 u_position;
uniform vec2 u_size;
uniform float u_angle;

out vec2 v_uv;

void main() {
    v_uv = (a_position + 1.0) * 0.5;
    vec2 local = v_uv * u_size - u_size * 0.5;
    float sine = sin(u_angle);
    float cosine = cos(u_angle);
    vec2 rotated = vec2(local.x * cosine - local.y * sine,
                        local.x * sine + local.y * cosine);
    vec2 pixel = u_position + u_size * 0.5 + rotated;
    vec2 clip = vec2(pixel.x / u_resolution.x * 2.0 - 1.0,
                     1.0 - pixel.y / u_resolution.y * 2.0);
    gl_Position = vec4(clip, 0.0, 1.0);
}
