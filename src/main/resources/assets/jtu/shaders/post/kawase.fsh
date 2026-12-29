#version 330 core

in vec2 textureCoord;
out vec4 fragColor;

uniform sampler2D u_input;
uniform vec2 u_sourceResolution;
uniform vec2 u_outputResolution;
uniform float u_offset;
uniform float u_darkness;
uniform float u_strength;
uniform vec4 u_maskRect;
uniform float u_maskRadius;

float roundedRectCoverage(vec2 point, vec2 halfSize, float radius) {
    vec2 delta = abs(point) - halfSize + vec2(radius);
    float distance = length(max(delta, 0.0)) + min(max(delta.x, delta.y), 0.0) - radius;
    float antialias = max(fwidth(distance), 1.0);
    return 1.0 - smoothstep(-antialias, antialias, distance);
}

void main() {
    vec2 texel = 1.0 / u_sourceResolution;
    vec2 offset = texel * u_offset * u_strength;
    vec4 color = texture(u_input, textureCoord);
    color += texture(u_input, textureCoord + offset * vec2(-1.0, -1.0));
    color += texture(u_input, textureCoord + offset * vec2( 1.0, -1.0));
    color += texture(u_input, textureCoord + offset * vec2(-1.0,  1.0));
    color += texture(u_input, textureCoord + offset * vec2( 1.0,  1.0));
    color += texture(u_input, textureCoord + offset * vec2(-1.0,  0.0));
    color += texture(u_input, textureCoord + offset * vec2( 1.0,  0.0));
    color += texture(u_input, textureCoord + offset * vec2( 0.0, -1.0));
    color += texture(u_input, textureCoord + offset * vec2( 0.0,  1.0));
    color *= 1.0 / 9.0;

    float alpha = 1.0;
    if (u_maskRect.z > 0.0 && u_maskRect.w > 0.0) {
        vec2 outputCoord = textureCoord * u_outputResolution;
        vec2 center = u_maskRect.xy + u_maskRect.zw * 0.5;
        alpha = roundedRectCoverage(outputCoord - center, u_maskRect.zw * 0.5, u_maskRadius);
        if (alpha <= 0.001) discard;
    }
    fragColor = vec4(mix(color.rgb, vec3(0.0), u_darkness), alpha);
}
