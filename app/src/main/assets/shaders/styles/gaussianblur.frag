uniform float u_radius;

// Two rings of soft averages, so that a wide blur stays smooth.
vec4 style(vec2 p) {
    float r = u_radius * 1.6;
    if (r <= 0.0) return vec4(pic(p, 0.0), 1.0);
    vec3 sum = vec3(0.0);
    float all = 0.0;
    for (int i = 0; i < 40; i++) {
        float q = (float(i) + 0.5) / 40.0, a = float(i) * 2.39996323, w = exp(-3.0 * q);
        sum += w * pic(p + r * 1.5 * sqrt(q) * vec2(cos(a), sin(a)), r * 0.4);
        all += w;
    }
    return vec4(sum / all, 1.0);
}
