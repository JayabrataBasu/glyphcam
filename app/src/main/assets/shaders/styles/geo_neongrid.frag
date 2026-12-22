uniform float u_spacing;
uniform float u_move;
uniform float u_gap;
uniform float u_glow;
uniform float u_from;
uniform int u_ink;                   // 0 one colour, 1 the photo's colours
uniform vec3 u_inkColor;
uniform vec3 u_paper;

// Rows of glowing tiles whose grid bulges where the photo is bright.
vec4 style(vec2 p) {
    float e = 0.5 * u_spacing;
    vec2 slope = vec2(luma(soft(p + vec2(e, 0), e)) - luma(soft(p - vec2(e, 0), e)), luma(soft(p + vec2(0, e), e)) - luma(soft(p - vec2(0, e), e)));
    vec2 q = (p + slope * u_move / 100.0 * 1.6 * u_spacing) / u_spacing;
    vec3 sum = vec3(0.0);
    float body = 0.0;
    // Neighbouring tiles shine across the gap.
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 id = floor(q) + vec2(x, y);
        vec3 c = pic((id + 0.5) * u_spacing, u_spacing);
        float l = luma(c), on = smoothstep(u_from / 100.0 - 0.08, u_from / 100.0 + 0.12, l);
        vec2 d = abs(q - id - 0.5) - (0.5 - 0.5 * u_gap / 100.0) * (0.7 + 0.3 * on) + 0.10;
        float away = (length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - 0.10) * u_spacing;
        vec3 light = (u_ink == 0 ? u_inkColor : withLuma(c, max(l, 0.5))) * on * (0.45 + 0.75 * l);
        // White-hot in the middle of the tile.
        float core = smoothstep(0.0, -0.32 * u_spacing, away) * on * l;
        sum += inside(away) * (light + 0.75 * core) + light * 0.45 * u_glow / 100.0 * exp(-max(away, 0.0) / (0.28 * u_spacing)) * (1.0 - inside(away));
    }
    // A wide haze around bright areas.
    vec3 far = soft(p, 2.6 * u_spacing);
    float haze = 0.35 * u_glow / 100.0 * smoothstep(u_from / 100.0, 1.0, luma(far));
    sum += haze * (u_ink == 0 ? u_inkColor : far);
    return vec4(u_paper + sum * (1.0 - u_paper), 1.0);
}
