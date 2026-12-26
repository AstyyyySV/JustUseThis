#version 330 core

in vec2 v_uv;
out vec4 fragColor;

uniform vec2 u_size;
uniform float u_radius;
uniform float u_border;
uniform float u_softness;
uniform vec4 u_top_color;
uniform vec4 u_bottom_color;
uniform vec4 u_border_color;

float roundedBoxSdf(vec2 point, vec2 halfSize, float radius) {
    vec2 distance = max(abs(point) - halfSize + radius, 0.0);
    return length(distance) - radius;
}

void main() {
    vec2 point = v_uv * u_size - u_size * 0.5;
    float outerDistance = roundedBoxSdf(point, u_size * 0.5, u_radius);
    float outerAlpha = 1.0 - smoothstep(-u_softness, u_softness, outerDistance);
    if (outerAlpha <= 0.0) discard;

    vec4 fill = mix(u_top_color, u_bottom_color, clamp(v_uv.y, 0.0, 1.0));
    if (u_border > 0.0) {
        float innerRadius = max(0.0, u_radius - u_border);
        vec2 innerSize = max(vec2(0.0), u_size - vec2(u_border * 2.0));
        float innerDistance = roundedBoxSdf(point, innerSize * 0.5, innerRadius);
        float innerAlpha = 1.0 - smoothstep(-u_softness, u_softness, innerDistance);
        float borderAlpha = clamp(outerAlpha - innerAlpha, 0.0, 1.0);
        fill = mix(fill, u_border_color, borderAlpha * u_border_color.a);
    }

    fragColor = vec4(fill.rgb, fill.a * outerAlpha);
}
