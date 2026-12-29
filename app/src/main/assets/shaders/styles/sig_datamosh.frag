uniform int u_colours;               // 0 heat, 1 the photo's own
uniform float u_size;
uniform float u_affected;
uniform float u_smear;
uniform float u_direction;
uniform int u_flat;
uniform float u_grain;
uniform float u_seed;

vec4 style(vec2 p) {
    int use = int(u_seed) * 20;
    vec2 way = vec2(cos(radians(u_direction)), sin(radians(u_direction)));
    // Blocks of three sizes: a large one that is stuck hides the small ones in it.
    vec2 from = p;
    float size = u_size;
    for (int level = 2; level >= 0; level--) {
        float s = u_size * exp2(float(level) * 0.999999);
        vec2 cell = floor(p / s);
        float limit = u_affected / 100.0 * (level == 0 ? 0.7 : level == 1 ? 0.35 : 0.14);
        if (rnd(cell, use + level) < limit) {
            // Stuck on what was there a few steps back.
            from = p - way * s * ceil(rnd(cell, use + 4 + level) * 6.0 * u_smear / 100.0);
            size = level == 0 ? u_size : s;
            break;
        }
    }
    vec3 c = u_flat == 1 ? pic((floor(from / size) + 0.5) * size, size) : pic(from, 0.0);
    if (u_colours == 0) {
        float t = clamp(luma(c) * 1.25, 0.0, 1.0) * 4.0;
        vec3 a = vec3(0.04, 0.02, 0.10), b = vec3(0.35, 0.12, 0.55), d = vec3(0.80, 0.27, 0.35), e = vec3(1.0, 0.60, 0.33), f = vec3(1.0, 0.86, 0.66);
        c = t < 1.0 ? mix(a, b, t) : t < 2.0 ? mix(b, d, t - 1.0) : t < 3.0 ? mix(d, e, t - 2.0) : mix(e, f, t - 3.0);
    }
    c += (rnd(floor(p / 1.5), use + 9) - 0.5) * 0.45 * u_grain / 100.0;
    return vec4(c, 1.0);
}
