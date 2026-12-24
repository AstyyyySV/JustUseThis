#version 330

// Mochi aurora backdrop: four theme colours drift as soft light fields over a domain-warped flow,
// with slow ribbons of light, a vignette that pulls focus to the centred UI, and fine film grain.
// Output is premultiplied; Base.a is how much of the game stays visible underneath.

layout(std140) uniform MochiBackdrop {
    vec4 ColorA;  // rgb, weight
    vec4 ColorB;
    vec4 ColorC;
    vec4 ColorD;
    vec4 Base;    // rgb base tone, opacity
    vec4 Params;  // seconds, light strength, grain, vignette
    vec4 Screen;  // width, height, 1 / width, 1 / height
};

in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 4; i++) {
        value += amplitude * noise(p);
        p = p * 2.03 + vec2(17.1, 9.2);
        amplitude *= 0.5;
    }
    return value;
}

float field(vec2 p, vec2 center, float spread) {
    vec2 d = p - center;
    return exp(-dot(d, d) * spread);
}

void main() {
    float aspect = Screen.x * Screen.w;
    vec2 uv = texCoord;
    vec2 p = vec2((uv.x - 0.5) * aspect, uv.y - 0.5);
    float t = Params.x;

    vec2 warp = vec2(fbm(p * 1.6 + vec2(0.0, t * 0.035)), fbm(p * 1.6 + vec2(4.7, -t * 0.03))) - 0.5;
    vec2 q = p + warp * 0.45;

    vec2 c1 = vec2(-0.42 * aspect + 0.10 * sin(t * 0.11), -0.20 + 0.08 * cos(t * 0.13));
    vec2 c2 = vec2( 0.40 * aspect + 0.09 * cos(t * 0.09), -0.26 + 0.10 * sin(t * 0.12));
    vec2 c3 = vec2(-0.30 * aspect + 0.12 * cos(t * 0.07),  0.34 + 0.07 * sin(t * 0.10));
    vec2 c4 = vec2( 0.34 * aspect + 0.08 * sin(t * 0.08),  0.30 + 0.09 * cos(t * 0.11));

    float w1 = field(q, c1, 2.6) * ColorA.a;
    float w2 = field(q, c2, 2.4) * ColorB.a;
    float w3 = field(q, c3, 2.9) * ColorC.a;
    float w4 = field(q, c4, 3.1) * ColorD.a;
    vec3 light = ColorA.rgb * w1 + ColorB.rgb * w2 + ColorC.rgb * w3 + ColorD.rgb * w4;

    // Aurora ribbons: thin, slowly bending bands tinted between the first two colours.
    float bend = fbm(q * 2.2 + vec2(t * 0.05, 0.0));
    float ribbon = sin((q.y + bend * 0.55) * 9.0 + t * 0.25);
    ribbon = pow(max(ribbon, 0.0), 6.0) * smoothstep(0.65, 0.0, abs(q.y + 0.05));
    light += mix(ColorA.rgb, ColorB.rgb, uv.x) * ribbon * 0.35;

    vec3 color = Base.rgb + light * Params.y;

    float vignette = smoothstep(1.15, 0.25, length(vec2(p.x / aspect, p.y)) * 1.35);
    color *= mix(1.0, vignette, Params.w);

    color += (hash(gl_FragCoord.xy + fract(t) * 91.0) - 0.5) * Params.z;
    color = max(color, vec3(0.0));

    float alpha = Base.a;
    fragColor = vec4(color * alpha, alpha);
}
