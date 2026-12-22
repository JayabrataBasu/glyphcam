uniform float u_amount;
uniform int u_mode;                  // 0 normal, 1 only darker, 2 only lighter

vec4 style(vec2 p) {
    vec2 grain = floor(p);
    vec2 away = (vec2(rnd(grain, 1), rnd(grain, 2)) - 0.5) * 0.6 * u_amount;
    vec3 c = pic(p, 0.0), other = pic(p + away, 0.0);
    if (u_mode == 0) seen = alphaAt(p + away, 0.0);
    if (u_mode == 1) other = luma(other) < luma(c) ? other : c;
    if (u_mode == 2) other = luma(other) > luma(c) ? other : c;
    return vec4(other, 1.0);
}
