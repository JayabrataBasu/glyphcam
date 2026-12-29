uniform int u_theme;                 // 0 draft, 1 line drawing
uniform float u_line;
uniform float u_grain;
uniform int u_grid;
uniform vec3 u_paper;

vec4 style(vec2 p) {
    float power = u_line / 100.0;
    float lines = smoothstep(0.03, 0.12, edge(p, 1.6)) * power;
    vec3 pale = mix(u_paper, vec3(0.62, 0.74, 1.0), 0.94);
    vec3 c;
    if (u_theme == 0) {
        float l = smoothstep(0.02, 0.95, luma(pic(p, 0.0)));
        c = mix(u_paper * 0.75, pale, l);
        c = mix(c, u_paper * 0.45, 0.85 * lines);
    } else c = mix(u_paper, vec3(0.92, 0.96, 1.0), min(lines * 1.6, 1.0));
    if (u_grid == 1) {
        vec2 fine = abs(fract(p / 27.0 + 0.5) - 0.5) * 27.0, wide = abs(fract(p / 135.0 + 0.5) - 0.5) * 135.0;
        c = mix(c, pale, 0.18 * inside(min(fine.x, fine.y) - 0.5) + 0.3 * inside(min(wide.x, wide.y) - 0.8));
    }
    float speck = hills(p / 1.7, 1) * 0.6 + hills(p / 4.0, 2) * 0.4 - 0.5;
    return vec4(c * (1.0 + 0.9 * u_grain / 100.0 * speck), 1.0);
}
