uniform float u_amount;
uniform float u_radius;
uniform float u_ridges;
uniform float u_x;
uniform float u_y;

vec4 style(vec2 p) {
    vec2 middle = vec2(u_x, u_y) / 100.0 * uSize;
    float reach = u_radius / 100.0 * 0.5 * min(uSize.x, uSize.y);
    vec2 d = p - middle;
    float r = length(d) / reach;
    vec2 from = p;
    if (r < 1.0) {
        float wave = sin(r * u_ridges * 2.0 * PI) * (1.0 - r * r);
        from = p + normalize(d + 1e-4) * wave * u_amount / 100.0 * 0.45 * reach / u_ridges;
    }
    return vec4(movedPic(from), 1.0);
}
