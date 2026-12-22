uniform float u_spacing;
uniform float u_from;
uniform float u_width;
uniform float u_glow;
uniform float u_dim;
uniform float u_smear;
uniform vec3 u_inkColor;
uniform float u_ownColor;

float on(vec2 node) {
    vec2 at = node * u_spacing;
    return at.x < 0.0 || at.y < 0.0 || at.x > uSize.x || at.y > uSize.y ? 0.0 : step(u_from / 100.0, luma(pic(at, u_spacing)));
}
float line(vec2 p, vec2 a, vec2 b) { vec2 d = b - a; return length(p - a - d * clamp(dot(p - a, d) / dot(d, d), 0.0, 1.0)); }

// Points on a grid light up where the photo is bright; lit neighbours are joined by beams.
vec4 style(vec2 p) {
    vec2 q = p / u_spacing, home = floor(q);
    float lit[16];
    for (int i = 0; i < 16; i++) lit[i] = on(home + vec2(i % 4 - 1, i / 4 - 1));
    float d = 1e9, point = 1e9;
    for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
        int i = 4 * y + x;
        if (lit[i] < 0.5) continue;
        vec2 a = home + vec2(x - 1, y - 1);
        point = min(point, length(q - a));
        if (x < 3 && lit[i + 1] > 0.5) d = min(d, line(q, a, a + vec2(1, 0)));
        if (y < 3 && lit[i + 4] > 0.5) d = min(d, line(q, a, a + vec2(0, 1)));
        if (x < 3 && y < 3 && lit[i + 5] > 0.5) d = min(d, line(q, a, a + vec2(1, 1)));
        if (x > 0 && y < 3 && lit[i + 3] > 0.5) d = min(d, line(q, a, a + vec2(-1, 1)));
    }
    d *= u_spacing; point *= u_spacing;
    // The photo behind, dark and drawn out sideways.
    vec3 c = vec3(0.0);
    float reach = 2.2 * u_smear;
    for (int i = 0; i < 12; i++) c += pic(p + vec2(reach * ((float(i) + 0.5) / 12.0 - 0.5), 0.0), reach / 12.0) / 12.0;
    c *= 1.0 - u_dim / 100.0;
    vec3 own = withLuma(pic(p, u_spacing), 0.75), ink = mix(u_inkColor, own, u_ownColor / 100.0);
    float glow = u_glow / 100.0 * (0.55 * exp(-d / (0.12 * u_spacing)) + 0.5 * exp(-point / (0.10 * u_spacing)));
    float beam = max(inside(d - 0.5 * u_width), inside(point - 1.4 * u_width));
    return vec4(mix(c + ink * glow, ink, beam), 1.0);
}
