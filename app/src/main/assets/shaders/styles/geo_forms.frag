uniform float u_cell;
uniform int u_form;                  // 0 star, 1 flower, 2 ring, 3 triangle, 4 square, 5 cross, 6 mixed
uniform float u_size;
uniform float u_byTone;
uniform float u_turn;
uniform vec3 u_paper;
uniform float u_photo;
uniform float u_seed;

float bar(vec2 q, float half_) { return max(abs(q.x) - half_, abs(q.y) - 1.0); }

// Distance outside a form that reaches from -1 to 1.
float form(int k, vec2 q) {
    float r = length(q);
    if (k == 0) return min(bar(q, 0.17), min(bar(turn(q, 60.0), 0.17), bar(turn(q, 120.0), 0.17)));
    if (k == 1) return min(r - 0.3, 0.8 * (r - 0.55 - 0.45 * cos(5.0 * atan(q.x, q.y))));
    if (k == 2) return abs(r - 0.72) - 0.26;
    if (k == 3) return max(abs(q.x) * 0.866 - q.y * 0.5, q.y) - 0.5;
    if (k == 4) return max(abs(q.x), abs(q.y)) - 0.8;
    return min(bar(q, 0.3), bar(q.yx, 0.3));
}

// One small form per cell in the colour of the photo there; bright places get large ones.
vec4 style(vec2 p) {
    int use = int(u_seed) * 5;
    vec3 back = mix(u_paper, pic(p, 0.0), u_photo / 100.0), c = back;
    // Large forms reach into the cells next to theirs.
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 id = floor(p / u_cell) + vec2(x, y);
        vec3 own = pic((id + 0.5) * u_cell, u_cell);
        float l = luma(own), size = 0.5 * u_cell * u_size / 100.0 * mix(1.0, 0.22 + 1.25 * l * sqrt(l), u_byTone / 100.0);
        int k = u_form < 6 ? u_form : int(6.0 * rnd(id, use + 1));
        vec2 q = turn(p - (id + 0.5) * u_cell, (rnd(id, use + 2) - 0.5) * 3.6 * u_turn) / size;
        c = mix(c, min(own * mix(1.35, 0.3 + 1.5 * l, u_byTone / 100.0) + 0.03, 1.0), inside(form(k, q) * size));
    }
    return vec4(c, 1.0);
}
