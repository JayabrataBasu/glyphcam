uniform float u_boxes;
uniform float u_size;
uniform float u_width;
uniform float u_round;
uniform int u_labels;
uniform int u_joined;
uniform vec3 u_inkColor;
uniform float u_warm;
uniform float u_seed;

// Digits, x, y and a colon as 3 x 5 dots, the top row in the highest bits.
const int SIGNS[13] = int[](0x7B6F, 0x2C97, 0x73E7, 0x73CF, 0x5BC9, 0x79CF, 0x79EF, 0x7249, 0x7BEF, 0x7BCF, 0x0A95, 0x0BCE, 0x0410);

float sign_(int k, vec2 q) {
    if (q.x < 0.0 || q.y < 0.0 || q.x >= 3.0 || q.y >= 5.0) return 0.0;
    return float((SIGNS[k] >> (14 - 3 * int(q.y) - int(q.x))) & 1);
}
// Draws `value` as three digits from q on, four dots per sign.
float number(int value, vec2 q) {
    int at = int(floor(q.x / 4.0));
    if (at < 0 || at > 2) return 0.0;
    int digit = at == 0 ? value / 100 : at == 1 ? value / 10 : value;
    return sign_(digit % 10, q - vec2(4 * at, 0));
}

vec2 middle(int i, int use) {
    // The more striking of two places, so that the frames stay spread out.
    vec2 best = vec2(0.0);
    float most = -1.0;
    for (int k = 0; k < 2; k++) {
        // Each frame has its own strip of the width, so they seldom overlap.
        vec2 at = (0.1 + 0.8 * vec2((float(i) + rnd(vec2(i, k), use)) / u_boxes, rnd(vec2(i, k), use + 1))) * uSize;
        float e = edge(at, 24.0) + 0.05;
        if (e > most) { most = e; best = at; }
    }
    return best;
}

// Frames around details of the photo, each labelled with its place.
vec4 style(vec2 p) {
    int use = int(u_seed) * 7;
    vec3 c = pic(p, 0.0);
    c = mix(c, clamp(c * vec3(1.12, 0.95, 0.62), 0.0, 1.0), u_warm / 100.0);
    vec2 before = vec2(0.0);
    for (int i = 0; i < int(u_boxes); i++) {
        vec2 at = middle(i, use);
        float half_ = 0.005 * u_size * uSize.x * (0.75 + 0.5 * rnd(vec2(i, 9), use + 2)), corner = u_round / 100.0 * half_;
        vec2 d = abs(p - at) - half_ + corner;
        float away = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - corner;
        if (u_joined == 1 && i > 0) {
            // A dotted line from the frame before.
            vec2 way = at - before;
            float t = clamp(dot(p - before, way) / dot(way, way), 0.0, 1.0);
            c = mix(c, u_inkColor, 0.6 * inside(length(p - before - way * t) - 1.0) * step(0.5, fract(t * length(way) / 14.0)) * step(0.0, away));
        }
        c = mix(c, u_inkColor, inside(abs(away) - 0.5 * u_width));
        if (u_labels == 1) {
            vec2 q = (p - at + vec2(half_, half_ + 24.0)) / 3.0;
            float ink = sign_(10, q) + sign_(12, q - vec2(3, 0)) + number(int(0.4 * at.x), q - vec2(8, 0))
                + sign_(11, q - vec2(23, 0)) + sign_(12, q - vec2(26, 0)) + number(int(0.4 * at.y), q - vec2(31, 0));
            c = mix(c, u_inkColor, ink);
        }
        before = at;
    }
    return vec4(c, 1.0);
}
