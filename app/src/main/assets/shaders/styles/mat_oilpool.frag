uniform float u_scale;
uniform float u_strength_;
uniform float u_flat;
uniform float u_bright;
uniform float u_seed;

// Petrol on wet ground: soft rainbow bands that lie on the even parts of the photo.
vec4 style(vec2 p) {
    int use = int(u_seed) * 9;
    vec3 c = pic(p, 0.0);
    float l = luma(c), size = 620.0 - 5.2 * u_scale;
    vec2 q = p / size;
    float flow = rough(q + 1.3 * vec2(hills(1.4 * q, use + 5), hills(1.4 * q, use + 6)), use);
    float thick = 3.2 * flow + 0.9 * luma(pic(p, 24.0));
    vec3 film = 0.5 - 0.5 * cos(2.0 * PI * thick * vec3(0.83, 1.0, 1.2));
    float even = 1.0 - smoothstep(0.02, 0.35, edge(p, 6.0));
    float where_ = mix(1.0, even, u_flat / 100.0) * mix(1.0, smoothstep(0.05, 0.6, l), u_bright / 100.0);
    // The sheen changes the colour and adds a little light, but keeps the photo's drawing.
    vec3 sheen = withLuma(mix(c, film, 0.6), clamp(l + 0.10 * (luma(film) - 0.3), 0.0, 1.0));
    return vec4(mix(c, sheen, u_strength_ / 100.0 * where_), 1.0);
}
