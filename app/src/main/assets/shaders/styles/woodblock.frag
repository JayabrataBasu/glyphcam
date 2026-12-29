uniform float u_levels;
uniform int u_palette;               // 0 warm, 1 sea, 2 photo
uniform float u_outline;
uniform float u_grain;
uniform vec3 u_paper;

vec3 ramp(float t) {
    vec3 a = u_palette == 0 ? vec3(0.36, 0.13, 0.16) : vec3(0.07, 0.13, 0.27);
    vec3 b = u_palette == 0 ? vec3(0.74, 0.23, 0.17) : vec3(0.12, 0.33, 0.51);
    vec3 c = u_palette == 0 ? vec3(0.91, 0.60, 0.27) : vec3(0.44, 0.66, 0.69);
    t *= 3.0;
    return t < 1.0 ? mix(a, b, t) : t < 2.0 ? mix(b, c, t - 1.0) : mix(c, u_paper, t - 2.0);
}

vec4 style(vec2 p) {
    // The knife wanders a little.
    vec2 q = p + 3.0 * (vec2(hills(p / 14.0, 1), hills(p / 14.0, 2)) - 0.5);
    vec3 c = soft(q, 14.0);
    float l = luma(c);
    l = pow(l, 0.32);
    float band = floor(min(l * u_levels, u_levels - 0.001)) / (u_levels - 1.0);
    vec3 flat_ = u_palette == 2 ? mix(withLuma(c, band), u_paper, 0.15 + 0.5 * band * band) : ramp(0.25 + 0.75 * band);
    // Long fibres that bend slowly.
    float bend = 40.0 * hills(p / 260.0, 3);
    float fibre = hills(vec2(p.x / 90.0, (p.y + bend) / 2.6), 4) * 0.6 + hills(vec2(p.x / 160.0, (p.y + bend) / 9.0), 5) * 0.4;
    flat_ = mix(flat_, mix(flat_ * 0.72, mix(flat_, u_paper, 0.4), fibre), u_grain / 100.0);
    if (u_outline > 0.0) {
        // The key block: broad where the photo is darker than what is around it.
        float local = luma(pic(q, 2.0)), around = luma(soft(q, 8.0 * u_outline));
        float line = smoothstep(0.03, 0.09, (around - local) / (0.25 + around));
        flat_ = mix(flat_, vec3(0.25, 0.20, 0.29), 0.95 * line);
    }
    return vec4(flat_, 1.0);
}
