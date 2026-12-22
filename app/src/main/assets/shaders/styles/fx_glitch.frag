uniform float u_intensity;
uniform float u_slice;
uniform float u_split;

vec4 style(vec2 p) {
    float much = u_intensity / 100.0;
    // Slices of uneven height: two rows of cuts over each other.
    float row = floor(p.y / u_slice) + 57.0 * floor(p.y / (u_slice * 2.7) + 0.4);
    float shift = rnd(vec2(row, 1), 1) < 0.15 + 0.6 * much ? (rnd(vec2(row, 2), 2) - 0.5) * 2.0 : 0.0;
    vec2 q = p + vec2(shift * abs(shift) * 420.0 * much, 0.0);
    q.x = mod(q.x, uSize.x);
    float apart = u_split / 100.0 * 40.0 * (0.4 + 0.6 * abs(shift));
    seen = max(alphaAt(q, 0.0), max(alphaAt(q - vec2(apart, 0), 0.0), alphaAt(q + vec2(apart, 0), 0.0)));
    return vec4(pic(q - vec2(apart, 0), 0.0).r, pic(q, 0.0).g, pic(q + vec2(apart, 0), 0.0).b, 1.0);
}
