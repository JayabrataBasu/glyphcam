uniform float u_threshold;
uniform float u_bloom;
uniform float u_streak;
uniform float u_warp;
uniform float u_scale;
uniform float u_x;
uniform float u_y;
uniform float u_seed;

vec4 style(vec2 p) {
    vec2 middle = vec2(u_x, u_y) / 100.0 * uSize;
    float wide = 40.0 + 6.0 * u_scale;
    int use = int(u_seed) * 5;
    vec2 bend = vec2(hills(p / wide, use + 1), hills(p / wide, use + 2)) - 0.5;
    vec2 q = p + bend * u_warp * 1.6, d = q - middle;
    float limit = u_threshold / 100.0;
    // The photo smeared outwards, and its bright parts smeared further and added on top.
    vec3 smear = vec3(0.0), light = vec3(0.0);
    float start = rnd(p * uUnit, 9);
    for (int i = 0; i < 32; i++) {
        float t = (float(i) + start) / 32.0;
        smear += pic(middle + d * (1.0 - 0.8 * u_streak / 100.0 * t), length(d) * 0.012);
        vec3 there = pic(middle + d * (1.0 - 0.85 * t), 6.0 + length(d) * 0.03);
        light += there * smoothstep(limit - 0.05, limit + 0.25, luma(there)) * (1.0 - t);
    }
    smear /= 32.0;
    light = 1.0 - exp(-light / 16.0 * 1.1 * u_bloom / 100.0);
    return vec4(smear + light - smear * light, 1.0);
}
