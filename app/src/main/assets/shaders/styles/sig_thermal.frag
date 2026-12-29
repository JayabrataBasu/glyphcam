uniform int u_palette;               // 0 rainbow, 1 ironbow, 2 white hot, 3 black hot
uniform float u_low;
uniform float u_high;
uniform float u_smoothing;
uniform float u_grain;

vec3 along(float t, vec3 a, vec3 b, vec3 c, vec3 d, vec3 e, vec3 f) {
    t *= 5.0;
    return t < 1.0 ? mix(a, b, t) : t < 2.0 ? mix(b, c, t - 1.0) : t < 3.0 ? mix(c, d, t - 2.0) : t < 4.0 ? mix(d, e, t - 3.0) : mix(e, f, t - 4.0);
}

vec4 style(vec2 p) {
    float t = luma(soft(p, u_smoothing));
    t += (hills(p / 2.5, 1) - 0.5) * 0.25 * u_grain / 100.0;
    float low = u_low / 100.0;
    t = clamp((t - low) / max(u_high / 100.0 - low, 0.01), 0.0, 1.0);
    if (u_palette == 2) return vec4(vec3(t), 1.0);
    if (u_palette == 3) return vec4(vec3(1.0 - t), 1.0);
    if (u_palette == 1) return vec4(along(t, vec3(0.0, 0.0, 0.04), vec3(0.20, 0.0, 0.52), vec3(0.68, 0.05, 0.55), vec3(0.95, 0.38, 0.12), vec3(1.0, 0.76, 0.1), vec3(1.0, 1.0, 0.92)), 1.0);
    return vec4(along(t, vec3(0.03, 0.09, 0.42), vec3(0.02, 0.35, 0.62), vec3(0.04, 0.68, 0.64), vec3(0.93, 0.86, 0.05), vec3(1.0, 0.36, 0.08), vec3(1.0, 0.88, 0.84)), 1.0);
}
