uniform int u_alloy;                 // 0 lava, 1 gold, 2 copper, 3 steel
uniform float u_heat;
uniform float u_flow;
uniform float u_size;
uniform float u_glow;
uniform float u_grain;
uniform float u_seed;

vec3 along(float t, vec3 a, vec3 b, vec3 c, vec3 d, vec3 e) {
    t = clamp(t, 0.0, 1.0) * 4.0;
    return t < 1.0 ? mix(a, b, t) : t < 2.0 ? mix(b, c, t - 1.0) : t < 3.0 ? mix(c, d, t - 2.0) : mix(d, e, t - 3.0);
}

vec3 metal(float t) {
    if (u_alloy == 1) return along(t, vec3(0.16, 0.09, 0.02), vec3(0.50, 0.30, 0.05), vec3(0.86, 0.60, 0.13), vec3(1.0, 0.85, 0.36), vec3(1.0, 0.98, 0.82));
    if (u_alloy == 2) return along(t, vec3(0.13, 0.05, 0.03), vec3(0.43, 0.17, 0.09), vec3(0.78, 0.39, 0.21), vec3(0.96, 0.68, 0.48), vec3(1.0, 0.94, 0.86));
    if (u_alloy == 3) return along(t, vec3(0.05, 0.06, 0.08), vec3(0.23, 0.27, 0.33), vec3(0.51, 0.57, 0.65), vec3(0.80, 0.85, 0.90), vec3(1.0));
    return along(t, vec3(0.20, 0.08, 0.05), vec3(0.45, 0.16, 0.10), vec3(0.88, 0.33, 0.12), vec3(0.98, 0.68, 0.20), vec3(1.0, 0.97, 0.66));
}

vec4 style(vec2 p) {
    int use = int(u_seed) * 17;
    float much = u_flow / 100.0;
    vec2 q = p / u_size;
    vec2 a = vec2(rough(q, use), rough(q + 5.2, use + 4)) - 0.5;
    float stir = rough(q + 3.0 * a, use + 8);
    float l = luma(pic(p + a * much * u_size * 0.8, 2.0));
    // The hotter, the more it runs.
    float t = l + (u_heat - 50.0) / 125.0 + (stir - 0.5) * 0.9 * much * smoothstep(0.1, 0.7, l);
    t += (rnd(p / 5.0, use + 1) - 0.5) * 0.35 * u_grain / 100.0;
    float ridge = 1.0 - abs(fract(stir * 7.0) - 0.5) * 2.0;
    t -= 0.22 * much * pow(ridge, 6.0) * smoothstep(0.25, 0.8, l);
    vec3 c = metal(t), light = metal(luma(soft(p, 30.0))) * smoothstep(0.45, 1.0, luma(soft(p, 30.0))) * 0.7 * u_glow / 100.0;
    return vec4(c + light - c * light, 1.0);
}
