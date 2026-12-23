uniform float u_crease;
uniform float u_light;
uniform float u_grain;
uniform float u_sink;
uniform int u_torn;
uniform float u_seed;

// Height of the paper: flat facets that meet in folds.
float paper(vec2 p, int s) {
    float height = 0.0, size = 420.0, much = 1.0;
    for (int o = 0; o < 3; o++) {
        vec2 q = p / size, cell = floor(q);
        float first = 9.0, second = 9.0;
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
            vec2 k = cell + vec2(x, y);
            float d = length(q - k - vec2(rnd(k, s + 10 * o), rnd(k, s + 10 * o + 1)));
            if (d < first) { second = first; first = d; } else second = min(second, d);
        }
        // Rounded near the folds; paper has no knife edges.
        height += much * size * (1.0 - exp(-2.2 * (second - first))) * 0.45;
        size *= 0.45;
        much *= 0.75;
    }
    return height;
}

vec4 style(vec2 p) {
    int s = int(u_seed) * 7;
    float h = paper(p, s);
    vec2 slope = vec2(paper(p + vec2(2.5, 0), s) - h, paper(p + vec2(0, 2.5), s) - h) / 2.5;
    float a = radians(u_light);
    float shade = clamp(dot(slope, vec2(cos(a), -sin(a))), -1.5, 1.5) * 0.38 * u_crease / 100.0;
    // Folds push the picture a little out of place.
    vec2 q = p + slope * 5.0 * u_crease / 100.0;
    float sink = u_sink / 100.0;
    vec3 c = soft(q, 3.0 * sink);
    c = mix(c, vec3(luma(c)), 0.35 * sink) * (1.0 - 0.18 * sink) + 0.12 * sink * vec3(1.0, 0.97, 0.9);
    float fibre = (hills(p * vec2(0.1, 0.7), s + 40) + hills(p * vec2(0.7, 0.1), s + 41) - 1.0) * 0.6 + (hills(p / 1.6, s + 42) - 0.5) * 0.8;
    c *= 1.0 + 0.34 * u_grain / 100.0 * fibre;
    c = shade > 0.0 ? mix(c, vec3(1.0), shade) : c * (1.0 + shade);
    if (u_torn == 1) {
        float border = min(min(p.x, uSize.x - p.x), min(p.y, uSize.y - p.y));
        float rip = 14.0 + 26.0 * hills(p / 46.0, s + 50) + 9.0 * hills(p / 9.0, s + 51) + 3.0 * hills(p / 2.5, s + 52);
        // Bare fibres show along the tear, and nothing beyond it.
        c = mix(vec3(0.95, 0.93, 0.88) * (1.0 + 0.15 * fibre), c, inside(rip + 9.0 * hills(p / 12.0, s + 53) - border));
        c = mix(vec3(0.07), c, inside(rip - border));
    }
    return vec4(c, 1.0);
}
