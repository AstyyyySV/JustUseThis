#version 330

// Mochi 2D renderer: one uber-program for every UI primitive, run through a Blaze3D RenderPipeline.
// Positions arrive in the frame's logical space (already transformed on the CPU); everything else is
// shape-local data that the fragment stage turns into coverage. Position.z carries the emissive
// strength, which only the bloom variant (MOCHI_EMISSIVE) reads.

layout(std140) uniform MochiUi {
    vec4 Viewport; // logical width, logical height, 1 / width, 1 / height
    vec4 Params;   // seconds, dither amplitude, unused, unused
};

in vec3 Position;
in vec4 Color;
in vec4 Shape;    // local offset (xy) and half size (zw) of the evaluated box
in vec4 Radii;    // corner radii: top-left, top-right, bottom-right, bottom-left
in vec4 Style;    // mode, stroke, feather, aux
in vec4 TexCoord; // uv (xy) and mode payload (zw)

out vec2 v_local;
flat out vec2 v_half;
flat out vec4 v_radii;
flat out vec4 v_style;
out vec4 v_uv;
flat out vec4 v_payload;
out vec4 v_color;
flat out float v_emissive;

void main() {
    vec2 ndc = vec2(Position.x * Viewport.z * 2.0 - 1.0, 1.0 - Position.y * Viewport.w * 2.0);
    gl_Position = vec4(ndc, 0.0, 1.0);
    v_local = Shape.xy;
    v_half = Shape.zw;
    v_radii = Radii;
    v_style = Style;
    v_uv = TexCoord;
    v_payload = TexCoord;
    v_color = Color;
    v_emissive = Position.z;
}
