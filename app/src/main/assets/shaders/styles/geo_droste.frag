uniform float u_x;
uniform float u_y;
uniform int u_way;                   // 0 rings, 1 one spiral
uniform float u_radius;
uniform float u_zoom;
uniform float u_twist;
uniform float u_swirl;

// The picture inside itself, again and again: every ring holds the whole ring around it, made smaller.
vec4 style(vec2 p) {
    vec2 at = vec2(u_x, u_y) / 100.0 * uSize, d = p - at;
    float outer = u_radius / 100.0 * uSize.x, step_ = log(u_zoom);
    float r = max(length(d), 0.01), level = log(outer / r) / step_;
    if (u_way == 1) level += atan(d.y, d.x) / (2.0 * PI);
    // Ring 0 shows the photo in its own size; what lies around it is enlarged.
    float n = floor(level);
    float angle = n * u_twist - u_swirl * fract(level);
    vec2 from = at + turn(d, angle) * pow(u_zoom, n);
    // Past the border the photo is mirrored.
    from = uSize - abs(uSize - mod(from, 2.0 * uSize));
    return vec4(pic(from, pow(u_zoom, n) / uUnit), 1.0);
}
