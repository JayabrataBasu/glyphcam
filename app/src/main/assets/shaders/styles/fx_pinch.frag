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
        // Below 0 it swells instead.
        float power = -u_amount / 100.0 * 0.45;
        from = middle + d * pow(max(sin(0.5 * PI * r), 1e-3), power);
    }
    return vec4(movedPic(from), 1.0);
}
