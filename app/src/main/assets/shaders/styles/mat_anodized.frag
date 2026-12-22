uniform int u_colours;               // 0 blue, 1 all temper colours
uniform float u_shift;
uniform float u_brush;
uniform float u_angle;
uniform float u_rings;
uniform float u_seed;

vec3 along(float t, vec3 a, vec3 b, vec3 c, vec3 d, vec3 e) {
    t = clamp(t, 0.0, 1.0) * 4.0;
    return t < 1.0 ? mix(a, b, t) : t < 2.0 ? mix(b, c, t - 1.0) : t < 3.0 ? mix(c, d, t - 2.0) : mix(d, e, t - 3.0);
}

// Steel coloured by heat, its surface brushed in one direction.
vec4 style(vec2 p) {
    int use = int(u_seed) * 11;
    float l = luma(pic(p, 0.0)), t = l + u_shift / 100.0;
    vec2 q = turn(p, u_angle);
    float hair = hills(vec2(q.x / 160.0, q.y / 1.6), use) + hills(vec2(q.x / 60.0, q.y / 3.1), use + 1) - 1.0;
    t += hair * 0.22 * u_brush / 100.0;
    // Where a torch was held the colours run in rings.
    for (int i = 0; i < int(u_rings); i++) {
        vec2 at = vec2(rnd(vec2(i, 0), use + 2), rnd(vec2(i, 1), use + 3)) * uSize;
        float r = length(p - at) / (130.0 + 190.0 * rnd(vec2(i, 2), use + 4));
        t += 0.42 * exp(-r * r) * cos(5.0 * r);
    }
    vec3 c = u_colours == 0
        ? along(t, vec3(0.20, 0.07, 0.24), vec3(0.16, 0.13, 0.50), vec3(0.12, 0.38, 0.86), vec3(0.46, 0.74, 0.98), vec3(0.95, 0.98, 1.0))
        : along(t, vec3(0.30, 0.17, 0.08), vec3(0.50, 0.12, 0.40), vec3(0.13, 0.28, 0.80), vec3(0.42, 0.75, 0.85), vec3(0.98, 0.84, 0.45));
    return vec4(c * (1.0 + 0.25 * hair * u_brush / 100.0), 1.0);
}
