uniform float u_stroke;
uniform float u_density;
uniform float u_edge;
uniform vec3 u_pencil;
uniform vec3 u_paper;

vec4 style(vec2 p) {
    float near = luma(soft(p, 0.12 * u_stroke));
    float around = luma(soft(p, 1.3 * u_stroke));
    float v = 0.58 + (near - around) * (1.0 + 7.0 * u_edge / 100.0);
    // Threads of the paper, level and upright.
    float weave = hills(p * vec2(0.09, 0.75), 1) + hills(p * vec2(0.75, 0.09), 2) - 1.0;
    v += 0.42 * u_density / 100.0 * weave;
    return vec4(mix(u_pencil, u_paper, clamp(v, 0.0, 1.0)), 1.0);
}
