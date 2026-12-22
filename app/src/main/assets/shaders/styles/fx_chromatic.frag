uniform float u_offset;
uniform float u_angle;
uniform float u_radial;
uniform float u_x;
uniform float u_y;

vec4 style(vec2 p) {
    vec2 way = u_offset * vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    vec2 out_ = (p - vec2(u_x, u_y) / 100.0 * uSize) / (0.5 * length(uSize)) * u_offset * 2.0;
    way = mix(way, out_, u_radial / 100.0);
    seen = max(alphaAt(p, 0.0), max(alphaAt(p - way, 0.0), alphaAt(p + way, 0.0)));
    return vec4(pic(p - way, 0.0).r, pic(p, 0.0).g, pic(p + way, 0.0).b, 1.0);
}
