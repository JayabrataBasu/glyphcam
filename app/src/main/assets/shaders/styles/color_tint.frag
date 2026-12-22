uniform int u_filter;
uniform int u_gradient;
uniform int u_invert;
uniform float u_grayscale;
uniform vec3 u_tint;
uniform float u_tintOpacity;
uniform int u_tintBlend;

vec3 filterColor(int i) {
    if (i == 1) return vec3(0.93, 0.54, 0.0);
    if (i == 2) return vec3(0.92, 0.69, 0.07);
    if (i == 3) return vec3(0.0, 0.43, 1.0);
    if (i == 4) return vec3(0.0, 0.71, 1.0);
    if (i == 5) return vec3(0.92, 0.10, 0.10);
    if (i == 6) return vec3(0.96, 0.52, 0.09);
    if (i == 7) return vec3(0.98, 0.89, 0.11);
    if (i == 8) return vec3(0.10, 0.79, 0.10);
    if (i == 9) return vec3(0.11, 0.80, 0.92);
    if (i == 10) return vec3(0.11, 0.21, 0.92);
    if (i == 11) return vec3(0.61, 0.11, 0.92);
    if (i == 12) return vec3(0.89, 0.09, 0.89);
    if (i == 13) return vec3(0.67, 0.48, 0.20);
    if (i == 14) return vec3(0.62, 0.0, 0.0);
    if (i == 15) return vec3(0.0, 0.13, 0.55);
    if (i == 16) return vec3(0.0, 0.42, 0.28);
    if (i == 17) return vec3(0.80, 0.62, 0.0);
    return vec3(0.0, 0.76, 0.69);
}

vec3 stops(float t, vec3 a, vec3 b, vec3 c, vec3 d) {
    t *= 3.0;
    return t < 1.0 ? mix(a, b, t) : t < 2.0 ? mix(b, c, t - 1.0) : mix(c, d, t - 2.0);
}

vec3 gradient(float t) {
    if (u_gradient == 1) return vec3(t);
    if (u_gradient == 2) return stops(t, vec3(0.05, 0.0, 0.02), vec3(0.70, 0.08, 0.02), vec3(1.0, 0.58, 0.05), vec3(1.0, 0.97, 0.75));
    if (u_gradient == 3) return stops(t, vec3(0.01, 0.03, 0.14), vec3(0.05, 0.30, 0.60), vec3(0.45, 0.78, 0.92), vec3(0.96, 1.0, 1.0));
    if (u_gradient == 4) return stops(t, vec3(0.10, 0.06, 0.03), vec3(0.42, 0.27, 0.15), vec3(0.77, 0.61, 0.41), vec3(0.98, 0.92, 0.80));
    if (u_gradient == 5) return stops(t, vec3(0.267, 0.005, 0.329), vec3(0.191, 0.407, 0.556), vec3(0.208, 0.719, 0.473), vec3(0.993, 0.906, 0.144));
    if (u_gradient == 6) return stops(t, vec3(0.001, 0.0, 0.014), vec3(0.445, 0.122, 0.507), vec3(0.945, 0.377, 0.365), vec3(0.987, 0.991, 0.750));
    return stops(t, vec3(0.13, 0.05, 0.29), vec3(0.68, 0.15, 0.42), vec3(0.98, 0.49, 0.29), vec3(1.0, 0.88, 0.58));
}

float spreadOf(vec3 c) { return max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b)); }
vec3 withSpread(vec3 c, float s) {
    float low = min(c.r, min(c.g, c.b)), wide = spreadOf(c);
    return wide <= 0.0 ? vec3(0.0) : (c - low) / wide * s;
}

vec3 tinted(vec3 a, vec3 b) {
    vec3 multiply = a * b, screen = a + b - a * b;
    if (u_tintBlend == 0) return multiply;
    if (u_tintBlend == 1) return mix(2.0 * multiply, 2.0 * screen - 1.0, step(0.5, a));
    if (u_tintBlend == 2) return screen;
    if (u_tintBlend == 3) return withLuma(b, luma(a));
    if (u_tintBlend == 4) return withLuma(withSpread(b, spreadOf(a)), luma(a));
    if (u_tintBlend == 5) return withLuma(withSpread(a, spreadOf(b)), luma(a));
    if (u_tintBlend == 6) return withLuma(a, luma(b));
    if (u_tintBlend == 7) return mix(2.0 * multiply + a * a * (1.0 - 2.0 * b), 2.0 * a * (1.0 - b) + sqrt(a) * (2.0 * b - 1.0), step(0.5, b));
    if (u_tintBlend == 8) return mix(2.0 * multiply, 2.0 * screen - 1.0, step(0.5, b));
    if (u_tintBlend == 9) return vec3(burn(a.r, b.r), burn(a.g, b.g), burn(a.b, b.b));
    return vec3(dodge(a.r, b.r), dodge(a.g, b.g), dodge(a.b, b.b));
}

vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0);
    if (u_invert == 1) c = alphaAt(p, 0.0) - c;
    c = mix(c, vec3(luma(c)), u_grayscale / 100.0);
    if (u_gradient > 0) c = gradient(luma(c));
    if (u_filter > 0) {
        // Coloured glass in front of the lens; the brightness is kept.
        float l = luma(c);
        c = withLuma(mix(c, c * filterColor(u_filter), u_filter >= 14 ? 0.6 : 0.35), l);
    }
    return vec4(mix(c, clamp(tinted(c, u_tint), 0.0, 1.0), u_tintOpacity / 100.0), 1.0);
}
