uniform float u_hard;
uniform float u_strips;
uniform float u_width;
uniform vec3 u_colour;
uniform float u_grain;
uniform int u_marks;
uniform float u_seed;

// A hard black-and-white photo with upright strips in one false colour.
vec4 style(vec2 p) {
    int use = int(u_seed) * 13;
    float l = luma(pic(p, 0.0));
    l = clamp((l - 0.42) * (1.0 + 2.2 * u_hard / 100.0) + 0.5, 0.0, 1.0);
    l += (rnd(p / 1.5, use + 1) - 0.5) * 0.35 * u_grain / 100.0;
    vec3 c = vec3(l);
    for (int i = 0; i < int(u_strips); i++) {
        vec2 id = vec2(i, 0);
        // One strip somewhere in each equal part of the width.
        float part = uSize.x / u_strips, wide = min(u_width / 100.0 * uSize.x, 0.9 * part);
        float left = part * float(i) + (part - wide) * rnd(id, use + 2);
        float top = uSize.y * 0.45 * rnd(id, use + 3), bottom = uSize.y * (0.65 + 0.33 * rnd(id, use + 4));
        vec2 d = abs(p - vec2(left + 0.5 * wide, 0.5 * (top + bottom))) - 0.5 * vec2(wide, bottom - top);
        vec3 heat = mix(vec3(0.05, 0.02, 0.02), u_colour, smoothstep(0.0, 0.75, l)) + 0.35 * smoothstep(0.75, 1.0, l);
        c = mix(c, heat, inside(max(d.x, d.y)));
        if (u_marks == 1) {
            // Short white ticks at the upper and lower ends of the strip.
            float tick = min(abs(p.x - left), abs(p.x - left - wide)) - 2.0;
            float end = min(abs(p.y - top + 14.0), abs(p.y - bottom - 14.0)) - 12.0;
            c = mix(c, vec3(0.9), inside(max(tick, end)));
        }
    }
    return vec4(c, 1.0);
}
