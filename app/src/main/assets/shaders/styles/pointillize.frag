uniform float u_size;
uniform float u_jitter;
uniform float u_boost;
uniform vec3 u_paper;
uniform float u_seed;

vec4 style(vec2 p) {
    float step = u_size * 1.08;
    vec2 cell = floor(p / step);
    int s = int(u_seed) * 7;
    vec3 c = u_paper;
    float nearest = 1e6;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 k = cell + vec2(x, y);
        vec2 middle = (k + 0.5 + 0.9 * u_jitter / 100.0 * (vec2(rnd(k, s), rnd(k, s + 1)) - 0.5)) * step;
        float away = length(p - middle);
        if (away > nearest) continue;
        nearest = away;
        vec3 there = pic(middle, u_size);
        there = clamp(mix(vec3(luma(there)), there, u_boost / 100.0), 0.0, 1.0);
        c = mix(u_paper, there, inside(away - 0.48 * u_size));
    }
    return vec4(c, 1.0);
}
