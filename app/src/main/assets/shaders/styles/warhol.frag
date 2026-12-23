uniform int u_grid;                  // 0 is 3 x 3, 1 is 2 x 2, 2 is one row of two
uniform float u_set;
uniform float u_tones;
uniform float u_gap;
uniform vec3 u_gapColour;
uniform float u_seed;

// Bright screen-print inks; each set starts at another place in the wheel.
vec3 bright(float i) {
    int k = int(mod(i, 10.0));
    if (k == 0) return vec3(0.93, 0.16, 0.45);
    if (k == 1) return vec3(0.16, 0.77, 0.86);
    if (k == 2) return vec3(1.00, 0.83, 0.20);
    if (k == 3) return vec3(0.47, 0.30, 0.95);
    if (k == 4) return vec3(0.55, 0.78, 0.26);
    if (k == 5) return vec3(1.00, 0.44, 0.24);
    if (k == 6) return vec3(0.08, 0.60, 0.96);
    if (k == 7) return vec3(0.98, 0.94, 0.88);
    if (k == 8) return vec3(0.90, 0.10, 0.16);
    return vec3(0.98, 0.62, 0.78);
}

vec4 style(vec2 p) {
    vec2 grid = u_grid == 0 ? vec2(3.0) : u_grid == 1 ? vec2(2.0) : vec2(2.0, 1.0);
    vec2 one = uSize / grid;
    vec2 cell = min(floor(p / one), grid - 1.0);
    vec2 q = p - cell * one;
    // Gaps only between the copies.
    vec2 low = step(0.5, cell) * 0.5 * u_gap, high = one - step(cell + 1.5, grid) * 0.5 * u_gap;
    float out_ = max(max(low.x - q.x, q.x - high.x), max(low.y - q.y, q.y - high.y));
    // Fill each copy with the middle of the photo rather than squeeze it.
    float fit = min(uSize.x / one.x, uSize.y / one.y);
    vec2 from = 0.5 * uSize + (q - 0.5 * one) * fit;
    float l = luma(soft(from, 2.0 * fit));
    float tone = floor(min(l * u_tones, u_tones - 0.001));
    float index = cell.y * grid.x + cell.x;
    int s = int(u_seed) * 7;
    // Neighbours start at different inks, so no two copies are alike.
    float start = index + floor(10.0 * rnd(vec2(77.0, u_set), s));
    float hop = rnd(vec2(index, u_set), s + 1) < 0.5 ? 3.0 : 7.0;      // never the same ink twice in a copy
    bool black = tone < 0.5 && rnd(vec2(index, u_set), s + 2) < 0.45;
    vec3 c = black ? vec3(0.06, 0.06, 0.08) : bright(start + hop * tone);
    return vec4(u_gap > 0.0 ? mix(c, u_gapColour, inside(-out_)) : c, 1.0);
}
