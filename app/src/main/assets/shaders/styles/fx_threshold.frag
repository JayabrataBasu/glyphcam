uniform float u_cutoff;
uniform float u_smoothness;

vec4 style(vec2 p) {
    float cut = u_cutoff / 100.0, wide = 0.004 + 0.5 * u_smoothness / 100.0;
    return vec4(vec3(smoothstep(cut - wide, cut + wide, luma(pic(p, 0.0)))), 1.0);
}
