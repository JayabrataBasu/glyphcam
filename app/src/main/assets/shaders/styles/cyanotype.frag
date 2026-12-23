uniform float u_sun;
uniform float u_yellowing;
uniform float u_streaks;
uniform float u_ragged;
uniform float u_seed;

vec4 style(vec2 p) {
    int s = int(u_seed) * 7;
    float l = luma(pic(p, 0.0));
    // More sun turns more of the sheet blue.
    float middle = mix(0.12, 0.72, u_sun / 100.0);
    float light = smoothstep(middle - 0.26, middle + 0.26, l);
    vec3 paper = mix(vec3(0.97, 0.97, 0.95), vec3(0.93, 0.86, 0.66), u_yellowing / 100.0);
    vec3 blue = mix(vec3(0.10, 0.25, 0.47), vec3(0.01, 0.11, 0.29), u_sun / 100.0);
    float cloth = hills(p * vec2(0.12, 0.8), s) + hills(p * vec2(0.8, 0.12), s + 1) - 1.0;
    light += 0.05 * cloth;
    // Water runs downwards and takes some blue with it.
    float run = hills(vec2(p.x / 9.0, p.y / 420.0), s + 2) * 0.6 + hills(vec2(p.x / 34.0, p.y / 700.0), s + 3) * 0.4;
    light += u_streaks / 100.0 * 0.9 * smoothstep(0.5, 0.95, run);
    vec3 c = mix(blue, paper, clamp(light, 0.0, 1.0));
    if (u_ragged > 0.0) {
        float border = min(min(p.x, uSize.x - p.x), min(p.y, uSize.y - p.y));
        float brush = hills(p / 60.0, s + 4) * 0.5 + hills(p / 16.0, s + 5) * 0.3 + hills(p / 4.0, s + 6) * 0.2;
        c = mix(paper * (1.0 + 0.04 * cloth), c, smoothstep(-2.0, 3.0, border - 150.0 * u_ragged / 100.0 * brush));
    }
    return vec4(c, 1.0);
}
