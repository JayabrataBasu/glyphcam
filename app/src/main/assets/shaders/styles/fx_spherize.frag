uniform float u_amount;
uniform float u_radius;
uniform float u_x;
uniform float u_y;

vec4 style(vec2 p) {
    vec2 middle = vec2(u_x, u_y) / 100.0 * uSize;
    float reach = u_radius / 100.0 * 0.5 * min(uSize.x, uSize.y);
    vec2 d = p - middle;
    float r = length(d) / reach;
    vec2 from = p;
    if (r < 1.0) {
        float ball = r < 1e-3 ? 1.0 : (u_amount > 0.0 ? asin(r) / r * 2.0 / PI : sin(0.5 * PI * r) / r);
        if (r < 1e-3) ball = u_amount > 0.0 ? 2.0 / PI : 0.5 * PI;
        from = middle + d * mix(1.0, ball, u_amount > 0.0 ? u_amount / 100.0 : -u_amount / 150.0);   // more would fold it over
    }
    return vec4(movedPic(from), 1.0);
}
