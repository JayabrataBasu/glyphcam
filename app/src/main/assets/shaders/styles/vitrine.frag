uniform float u_size;
uniform float u_bevel;
uniform float u_refraction;
uniform float u_line;
uniform float u_shine;

// Square panes: flat in the middle, bent and bright at the edges.
vec4 style(vec2 p) {
    vec2 q = p / u_size, f = fract(q) - 0.5;
    float wide = 0.02 + 0.22 * u_bevel / 100.0;
    vec2 near = smoothstep(0.5 - wide, 0.5, abs(f)) * sign(f);
    vec2 pane = vec2(rnd(floor(q), 1), rnd(floor(q), 2)) - 0.5;
    vec2 bend = near * u_size * 0.9 + pane * u_size * 0.16;
    vec3 c = spectrum(p - bend * u_refraction / 100.0, near * 0.06 * u_size * u_refraction / 100.0);
    float light = 0.3 * dot(near, vec2(-0.6, -0.8)) + 0.14 * (length(near) + (f.x + f.y) * -0.5);
    c = clamp(c * (1.0 + light * u_shine / 50.0), 0.0, 1.0);
    float edge_ = (0.5 - max(abs(f.x), abs(f.y))) * u_size - 0.5 * u_line;
    vec3 line = mix(c, vec3(1.0), 0.55 * u_shine / 50.0 * 0.9);
    return vec4(mix(c, min(line, 1.0), inside(edge_) * step(0.5, u_line)), 1.0);
}
