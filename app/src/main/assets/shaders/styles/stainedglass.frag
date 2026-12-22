uniform float u_size;
uniform float u_lead;
uniform float u_tint;
uniform float u_light;
uniform float u_seed;

vec4 style(vec2 p) {
    Cell cell = cellAt(p / u_size, 0.75, int(u_seed) * 7 + 1);
    vec3 c = pic(cell.at * u_size, 0.7 * u_size);
    float l = luma(c);
    // The colour that is there, made stronger and turned a little from pane to pane.
    vec3 axis = vec3(0.57735027);
    float a = (rnd(cell.id, 3) - 0.5) * 1.6 * u_tint / 100.0;
    vec3 strong = mix(vec3(l), c, 1.0 + 1.8 * u_tint / 100.0);
    strong = strong * cos(a) + cross(axis, strong) * sin(a) + axis * dot(axis, strong) * (1.0 - cos(a));
    c = clamp(strong * (0.88 + 0.24 * rnd(cell.id, 4)), 0.0, 1.0);
    float edge_ = cell.edge * u_size - 0.5 * u_lead;
    c *= 1.0 + 0.35 * u_light / 100.0 * (smoothstep(0.0, 0.4 * u_size, edge_) - 0.5);
    return vec4(mix(c, vec3(0.02), inside(edge_) * step(0.5, u_lead)), 1.0);
}
