uniform float u_points;
uniform float u_size;
uniform float u_byTone;
uniform int u_from;                  // 0 photo colours, 1 one ink
uniform vec3 u_ink;
uniform vec3 u_paper;
uniform float u_seed;

vec4 style(vec2 p) {
    // One possible dot per square, so many squares that the requested number is about reached in a light photo.
    float step = max(sqrt(uSize.x * uSize.y / (u_points * 1000.0)), 1.0);
    int look = int(clamp(ceil(0.5 * u_size / step + 0.5), 1.0, 4.0));
    vec2 cell = floor(p / step);
    vec3 c = u_paper;
    float top = -1.0;
    int s = int(u_seed) * 7;
    for (int y = -look; y <= look; y++) for (int x = -look; x <= look; x++) {
        vec2 k = cell + vec2(x, y);
        vec2 middle = (k + vec2(rnd(k, s), rnd(k, s + 1))) * step;
        vec3 there = pic(middle, step);
        float light = luma(there);
        if (rnd(k, s + 2) > smoothstep(0.02, 0.75, light)) continue;
        float r = 0.5 * u_size * mix(1.0, 0.35 + 0.9 * sqrt(light), u_byTone / 100.0);
        float cover = inside(length(p - middle) - r);
        float order = rnd(k, s + 3);
        if (cover <= 0.0 || order < top) continue;
        top = order;
        c = mix(u_paper, u_from == 1 ? u_ink : min(there * 1.15, 1.0), cover);
    }
    return vec4(c, 1.0);
}
