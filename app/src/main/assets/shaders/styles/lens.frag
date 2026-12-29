uniform float u_amount;
uniform float u_smear;
uniform float u_bulge;
uniform float u_x;
uniform float u_y;

// A poor lens: colours are magnified differently, more so away from the middle.
vec4 style(vec2 p) {
    vec2 middle = vec2(u_x, u_y) / 100.0 * uSize, d = p - middle;
    float r = length(d) / (0.5 * length(uSize));
    d *= 1.0 - 0.35 * u_bulge / 100.0 * (1.0 - r * r);
    // The whole lens also sits a little askew.
    vec2 askew = vec2(0.45, 0.12) * u_amount;
    vec3 c = vec3(0.0), all = vec3(0.0);
    float wide = 0.012 * u_amount * (0.35 + r);
    for (int i = 0; i < 24; i++) {
        float t = (float(i) + 0.5) / 24.0;
        // Each colour has its own stretch of the smear; the more smear, the more they overlap.
        float over = 1.6 - 1.1 * u_smear / 100.0;
        vec3 w = max(1.0 - over * 2.0 * abs(t - vec3(0.12, 0.5, 0.88)), 0.0);
        c += w * pic(middle + askew * (t - 0.5) * 2.0 + d * (1.0 + (t - 0.5) * wide), length(d) * wide / 24.0);
        all += w;
    }
    return vec4(c / all, 1.0);
}
