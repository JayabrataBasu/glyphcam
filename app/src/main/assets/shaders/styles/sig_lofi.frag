uniform float u_saturation;
uniform float u_grain;
uniform float u_glow;
uniform float u_wobble;
uniform float u_bleed;
uniform float u_faded;

vec4 style(vec2 p) {
    vec2 q = p + vec2((hills(vec2(p.y / 9.0, 0.5), 1) - 0.5) * 0.24 * u_wobble + sin(p.y / 70.0) * 0.06 * u_wobble, 0.0);
    vec3 c = pic(q, 2.0);
    // Colour is recorded less sharply than brightness and lags to the right.
    vec3 smeared = (pic(q, 2.0 + u_bleed) + pic(q - vec2(u_bleed, 0), 2.0 + u_bleed) + pic(q - vec2(2.0 * u_bleed, 0), 2.0 + u_bleed)) / 3.0;
    c = clamp(smeared + luma(c) - luma(smeared), 0.0, 1.0);
    vec3 light = soft(q, 26.0);
    c = mix(c, soft(q, 14.0), 0.85 * u_glow / 100.0);
    light = light * light * 0.6 * u_glow / 100.0;
    c = c + light - c * light;
    c = mix(vec3(luma(c)), c, u_saturation / 100.0);
    c = mix(c, c * 0.75 + vec3(0.17, 0.15, 0.2), u_faded / 100.0);
    float grain = hills(p / 2.2, 3) + hills(p / 4.0, 4) - 1.0;
    float specks = smoothstep(0.8, 0.95, hills(p / 3.2, 5)) - smoothstep(0.8, 0.95, hills(p / 3.2, 6));
    return vec4(c + (0.35 * grain + 0.45 * specks) * u_grain / 100.0, 1.0);
}
