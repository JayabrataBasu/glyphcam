uniform float u_amount;

vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0);
    return vec4(c + (c - soft(p, 2.4)) * 3.0 * u_amount / 100.0, 1.0);
}
