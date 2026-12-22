uniform float u_wash;
uniform float u_bleed;
uniform float u_edge;
uniform float u_grain;
uniform float u_paper;
uniform float u_seed;

// Wet colour runs along the paper, gathers at the rim of every wash and settles in the paper's hollows.
vec4 style(vec2 p) {
    int use = int(u_seed) * 13;
    vec2 run = (vec2(rough(p / 70.0, use), rough(p / 70.0, use + 5)) - 0.5) * 1.1 * u_bleed
             + (vec2(hills(p / 9.0, use + 9), hills(p / 9.0, use + 10)) - 0.5) * 0.12 * u_bleed;
    float r = 1.0 + 0.22 * u_wash;
    vec3 c = soft(p + run, r), wide = soft(p + run, 2.2 * r + 5.0);
    // Darker just inside the rim of a dark wash.
    float rim = luma(wide) - luma(c);
    c *= 1.0 - clamp(2.2 * rim, 0.0, 0.5) * u_edge / 100.0;
    // Thicker and thinner paint.
    c = pow(c, vec3(1.0 + 0.6 * (rough(p / 130.0, use + 14) - 0.5) * u_wash / 100.0));
    float grain = 0.6 * hills(p / 2.2, use + 20) + 0.4 * rnd(p / 1.4, use + 21) - 0.5;
    c *= 1.0 + 0.8 * grain * u_grain / 100.0;
    // White paper shows through thin paint.
    c = mix(c, 1.0 - (1.0 - c) * (0.55 + 0.25 * grain), u_paper / 100.0);
    return vec4(c, 1.0);
}
