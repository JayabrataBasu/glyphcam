uniform float u_size;
uniform float u_dispersion;
uniform float u_angle;
uniform float u_refraction;
uniform float u_joint;
uniform float u_seed;

// Pieces of glass: each shows the photo a little moved and split into colours in its own direction.
vec4 style(vec2 p) {
    Cell cell = cellAt(p / u_size, 0.76, int(u_seed) * 7 + 1);
    float edge_ = cell.edge * u_size - 0.5 * u_joint;
    float turned = (rnd(cell.id, 3) - 0.5) * 2.4 + radians(u_angle);
    vec2 from = p + (vec2(rnd(cell.id, 4), rnd(cell.id, 5)) - 0.5) * u_refraction * 1.6;
    vec3 c = spectrum(from, vec2(cos(turned), sin(turned)) * u_dispersion * (0.35 + 0.65 * rnd(cell.id, 6)));
    c *= 0.9 + 0.2 * rnd(cell.id, 7);
    // Light scattered in the glass lifts the darks.
    c = 0.13 + 0.95 * c;
    if (u_joint < 0.5) return vec4(c, 1.0);
    // A bright line along the edge of each piece, then the joint.
    c += 0.18 * (1.0 - smoothstep(0.0, 5.0, edge_));
    return vec4(mix(c, vec3(0.03), inside(edge_)), 1.0);
}
