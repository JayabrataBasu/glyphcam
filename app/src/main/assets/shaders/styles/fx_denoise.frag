uniform float u_amount;
uniform float u_radius;

// Averages only with neighbours of a like colour, so edges stay.
vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0), sum = c;
    float all = 1.0, near = 0.03 + 0.22 * u_amount / 100.0;
    for (int i = 0; i < 20; i++) {
        float a = float(i) * 2.39996323;
        vec3 other = pic(p + 3.0 * u_radius * sqrt((float(i) + 0.5) / 20.0) * vec2(cos(a), sin(a)), 0.0);
        vec3 d = other - c;
        float w = exp(-dot(d, d) / (near * near));
        sum += w * other;
        all += w;
    }
    return vec4(mix(c, sum / all, min(u_amount / 30.0, 1.0)), 1.0);
}
