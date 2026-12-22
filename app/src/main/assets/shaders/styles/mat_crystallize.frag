uniform float u_size;
uniform float u_jitter;
uniform float u_edge;
uniform float u_facet;
uniform float u_seed;

vec4 style(vec2 p) {
    Cell cell = cellAt(p / u_size, u_jitter / 100.0, int(u_seed) * 7 + 1);
    vec3 c = pic(cell.at * u_size, 0.6 * u_size);
    // Each crystal leans a little and so catches more or less light across it.
    vec2 lean = vec2(rnd(cell.id, 3), rnd(cell.id, 4)) - 0.5;
    c *= 1.0 + u_facet / 100.0 * 1.6 * dot(p / u_size - cell.at, lean) + u_facet / 100.0 * 0.5 * (rnd(cell.id, 5) - 0.5);
    return vec4(mix(c, c * 0.25, inside(cell.edge * u_size - 0.5 * u_edge) * step(0.5, u_edge)), 1.0);
}
