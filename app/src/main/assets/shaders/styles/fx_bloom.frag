uniform float u_threshold;
uniform float u_intensity;
uniform float u_softness;
uniform float u_spread;
uniform float u_glow;
uniform vec3 u_tint;
uniform float u_tintAmount;
uniform float u_spot;
uniform float u_x;
uniform float u_y;
uniform float u_vignette;
uniform float u_vignetteSoft;

vec3 bright(vec2 p, float wide) {
    vec3 c = pic(p, wide);
    float knee = 0.02 + 0.4 * u_softness / 100.0;
    float limit = u_threshold / 100.0;
    return c * smoothstep(limit - knee, limit + knee, max(c.r, max(c.g, c.b)));
}

vec4 style(vec2 p) {
    vec3 light = vec3(0.0);
    // Three rings of growing size: a tight glow, a wide one and a haze.
    for (int ring = 0; ring < 3; ring++) {
        float reach = (6.0 + 90.0 * u_spread / 100.0) * pow(2.2, float(ring));
        vec3 sum = vec3(0.0);
        for (int i = 0; i < 12; i++) {
            float a = float(i) * 2.39996323 + float(ring);
            sum += bright(p + reach * sqrt((float(i) + 0.5) / 12.0) * vec2(cos(a), sin(a)), reach * 0.6);
        }
        light += sum / 12.0 * (ring == 0 ? 0.5 : ring == 1 ? 0.3 : 0.2 + 0.6 * u_glow / 100.0);
    }
    light = mix(light, luma(light) * u_tint * 1.4, u_tintAmount / 100.0) * 2.0 * u_intensity / 100.0;
    vec2 d = (p - vec2(u_x, u_y) / 100.0 * uSize) / (0.5 * length(uSize));
    if (u_spot < 100.0) light *= 1.0 - smoothstep(0.6 * u_spot / 100.0, u_spot / 100.0 + 0.05, length(d));
    vec3 c = pic(p, 0.0);
    c = c + light - c * light;
    seen = lightAlpha(p, c);
    float edge_ = length(p / uSize - 0.5) * 1.4142;
    float soft_ = 0.05 + 0.7 * u_vignetteSoft / 100.0;
    return vec4(c * (1.0 - u_vignette / 100.0 * smoothstep(1.0 - soft_, 1.0, edge_)), 1.0);
}
