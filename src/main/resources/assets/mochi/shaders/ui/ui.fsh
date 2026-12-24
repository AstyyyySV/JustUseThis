#version 330

// Mochi 2D renderer fragment stage.
//
// Style.x selects the primitive:
//   0 shape   - rounded box, filled (stroke == 0) or stroked centred on the edge (stroke > 0).
//               feather > 0 turns the edge into a soft falloff (shadows, glows); aux >= 0 cuts a hole of
//               the same box inset by aux and offset by uv.zw (box-gradient shadow).
//   1 text    - single-channel signed distance glyph; aux shifts the edge for weight.
//   2 image   - premultiplied texture, masked by the rounded box.
//   3 image   - straight-alpha texture (render targets), masked by the rounded box.
//   4 arc     - ring segment of radius half.x and thickness stroke from uv.z sweeping uv.w radians.
//   5 text    - coverage glyph rasterised at its exact pixel size (small text); aux thickens it.
//   6 radial  - rounded box filled with an elliptical gradient from Color (centre) to the colour packed
//               in the payload (edge); feather is the falloff exponent.
// Output is premultiplied alpha; the pipeline blends ONE, ONE_MINUS_SRC_ALPHA. The MOCHI_EMISSIVE
// variant renders the same geometry into the bloom source scaled by the emissive strength.

layout(std140) uniform MochiUi {
    vec4 Viewport;
    vec4 Params;
};

uniform sampler2D Sampler0;

in vec2 v_local;
flat in vec2 v_half;
flat in vec4 v_radii;
flat in vec4 v_style;
in vec4 v_uv;
flat in vec4 v_payload;
in vec4 v_color;
flat in float v_emissive;

out vec4 fragColor;

const float TAU = 6.28318530718;

float roundedBox(vec2 p, vec2 halfSize, vec4 radii) {
    // radii: top-left, top-right, bottom-right, bottom-left; +y points down the screen.
    float r = p.x > 0.0 ? (p.y > 0.0 ? radii.z : radii.y) : (p.y > 0.0 ? radii.w : radii.x);
    r = min(r, min(halfSize.x, halfSize.y));
    vec2 q = abs(p) - halfSize + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float arcDistance(vec2 p, float radius, float thickness, float start, float sweep) {
    float angle = atan(p.y, p.x) - start;
    angle = angle - TAU * floor(angle / TAU);
    if (angle <= sweep) {
        return abs(length(p) - radius) - thickness * 0.5;
    }
    vec2 a = vec2(cos(start), sin(start)) * radius;
    vec2 b = vec2(cos(start + sweep), sin(start + sweep)) * radius;
    return min(length(p - a), length(p - b)) - thickness * 0.5;
}

// Interleaved gradient noise (Jimenez 2014): cheap, stable per pixel, no texture needed.
float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

vec4 unpackColor(vec2 pk) {
    // Two exact integers carry RGBA8: (r * 256 + g, b * 256 + a).
    float r = floor(pk.x / 256.0);
    float g = pk.x - r * 256.0;
    float b = floor(pk.y / 256.0);
    float a = pk.y - b * 256.0;
    return vec4(r, g, b, a) / 255.0;
}

void main() {
    // Derivatives are taken in uniform control flow, before any branch on the primitive type.
    vec4 texel = texture(Sampler0, v_uv.xy);
    float texelWidth = max(fwidth(texel.r), 1e-4);
    float px = max(length(fwidth(v_local)) * 0.70710678, 1e-4);

    int mode = int(v_style.x + 0.5);
    float stroke = v_style.y;
    float feather = v_style.z;
    float aux = v_style.w;

    vec4 straight = v_color;
    float alpha;
    vec4 premultiplied;

    if (mode == 1) {
        float threshold = 0.5 - aux;
        float w = texelWidth * 0.75;
        alpha = smoothstep(threshold - w, threshold + w, texel.r);
        premultiplied = vec4(straight.rgb * straight.a, straight.a) * alpha;
    } else if (mode == 5) {
        alpha = clamp(texel.r * (1.0 + aux * 6.0), 0.0, 1.0);
        premultiplied = vec4(straight.rgb * straight.a, straight.a) * alpha;
    } else if (mode == 2 || mode == 3) {
        float d = roundedBox(v_local, v_half, v_radii);
        float mask = clamp(0.5 - d / px, 0.0, 1.0);
        vec4 color = mode == 2 ? texel : vec4(texel.rgb * texel.a, texel.a);
        premultiplied = vec4(color.rgb * straight.rgb, color.a) * straight.a * mask;
    } else if (mode == 4) {
        float d = arcDistance(v_local, v_half.x, stroke, v_uv.z, v_uv.w);
        alpha = clamp(0.5 - d / px, 0.0, 1.0);
        premultiplied = vec4(straight.rgb * straight.a, straight.a) * alpha;
    } else if (mode == 6) {
        float d = roundedBox(v_local, v_half, v_radii);
        float mask = clamp(0.5 - d / px, 0.0, 1.0);
        float t = clamp(length(v_local / max(v_half, vec2(1e-3))), 0.0, 1.0);
        t = pow(t, feather > 0.0 ? feather : 1.0);
        vec4 outer = unpackColor(v_payload.xy);
        vec4 inner = straight;
        vec4 a = vec4(inner.rgb * inner.a, inner.a);
        vec4 b = vec4(outer.rgb * outer.a, outer.a);
        premultiplied = mix(a, b, t) * mask;
    } else {
        float d = roundedBox(v_local, v_half, v_radii);
        if (feather > 0.0) {
            alpha = 1.0 - clamp((d + feather * 0.5) / feather, 0.0, 1.0);
            // Smootherstep reads closer to a gaussian than the linear ramp does.
            alpha = alpha * alpha * (3.0 - 2.0 * alpha);
        } else if (stroke > 0.0) {
            float width = max(stroke, px);
            alpha = clamp(0.5 - (abs(d) - width * 0.5) / px, 0.0, 1.0) * min(1.0, stroke / px);
        } else {
            alpha = clamp(0.5 - d / px, 0.0, 1.0);
        }
        if (aux >= 0.0) {
            float hole = roundedBox(v_local + v_uv.zw, max(v_half - aux, vec2(0.0)), max(v_radii - aux, vec4(0.0)));
            alpha *= clamp(0.5 + hole / px, 0.0, 1.0);
        }
        premultiplied = vec4(straight.rgb * straight.a, straight.a) * alpha;
    }

    if (premultiplied.a <= 0.0) {
        discard;
    }
#ifdef MOCHI_EMISSIVE
    fragColor = premultiplied * v_emissive;
#else
    // Triangular dither of +-1 LSB keeps large gradients and translucent glass free of banding.
    float n = ign(gl_FragCoord.xy) + ign(gl_FragCoord.xy + vec2(47.0, 17.0)) - 1.0;
    premultiplied.rgb = clamp(premultiplied.rgb + n * Params.y * premultiplied.a, 0.0, premultiplied.a);
    fragColor = premultiplied;
#endif
}
