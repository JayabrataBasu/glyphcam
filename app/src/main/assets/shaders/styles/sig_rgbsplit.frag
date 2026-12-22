uniform float u_offset;
uniform float u_angle;
uniform float u_lines;

vec4 style(vec2 p) {
    vec2 way = u_offset * vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    vec3 c = vec3(pic(p - way, 0.0).r, pic(p, 0.0).g, pic(p + way, 0.0).b);
    return vec4(c * (1.0 - 0.5 * u_lines / 100.0 * (0.5 + 0.5 * cos(2.0 * PI * p.y / 6.0))), 1.0);
}
