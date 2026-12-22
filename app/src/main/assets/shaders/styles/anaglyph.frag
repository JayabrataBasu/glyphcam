uniform float u_offset;
uniform float u_angle;
uniform int u_mode;                  // 0 red and cyan, 1 green and magenta

vec4 style(vec2 p) {
    vec2 way = 0.5 * u_offset * vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    vec3 left = pic(p + way, 0.0), right = pic(p - way, 0.0);
    return vec4(u_mode == 0 ? vec3(left.r, right.gb) : vec3(right.r, left.g, right.b), 1.0);
}
