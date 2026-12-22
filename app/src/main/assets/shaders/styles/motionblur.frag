uniform float u_distance;
uniform float u_angle;

vec4 style(vec2 p) {
    vec2 way = u_distance * 4.0 * vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 32; i++) sum += pic(p + way * ((float(i) + 0.5) / 32.0 - 0.5), u_distance / 8.0);
    return vec4(sum / 32.0, 1.0);
}
