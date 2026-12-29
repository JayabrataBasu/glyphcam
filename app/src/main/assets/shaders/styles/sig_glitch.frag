uniform float u_slices;
uniform float u_size;
uniform float u_split;
uniform float u_bands;
uniform float u_blocks;
uniform float u_washed;
uniform float u_noise;
uniform float u_scanlines;
uniform float u_seed;

vec3 rainbow(float t) { return 0.5 + 0.5 * cos(2.0 * PI * (t + vec3(0.0, 0.33, 0.67))); }

vec4 style(vec2 p) {
    int use = int(u_seed) * 20;
    float row = floor(p.y / u_size) + 61.0 * floor(p.y / (u_size * 3.3) + 0.3);
    float torn = step(rnd(vec2(row, 0), use + 1), 0.7 * u_slices / 100.0);
    float shift = torn * (rnd(vec2(row, 1), use + 2) - 0.5);
    vec2 q = vec2(p.x + shift * abs(shift) * 900.0 * u_slices / 100.0, p.y);
    float apart = u_split * (0.4 + 2.0 * abs(shift));
    vec3 c = vec3(pic(q - vec2(apart, 0), 0.0).r, pic(q, 0.0).g, pic(q + vec2(apart, 0), 0.0).b);
    c = mix(c, mix(vec3(luma(c)), c, 0.35) * 0.8 + 0.22, u_washed / 100.0);
    // Bands where the colour signal is lost and runs through the rainbow.
    float tall = u_size * 1.8, band = floor(p.y / tall);
    if (rnd(vec2(band, 2), use + 3) < 0.35 * u_bands / 100.0) {
        vec3 waves = rainbow(p.x / (120.0 + 260.0 * rnd(vec2(band, 3), use + 4)) + rnd(vec2(band, 4), use + 5));
        c = mix(c, (0.35 + 0.65 * waves) * (0.6 + 0.6 * luma(c)), 0.35 + 0.5 * rnd(vec2(band, 5), use + 6));
    }
    // Blocks painted over in one false colour, gathered in a few places.
    float wide = 145.0;
    vec2 cell = floor(p / wide);
    if (rnd(cell, use + 7) < 0.5 * u_blocks / 100.0 * smoothstep(0.35, 0.65, hills(cell / 2.5, use + 8)) * 1.8) {
        float kind = rnd(cell, use + 9);
        vec3 tint = kind < 0.4 ? vec3(0.1, 0.95, 0.15) : kind < 0.65 ? vec3(0.95, 0.1, 0.9) : kind < 0.85 ? vec3(0.9, 0.85, 0.2) : vec3(0.15);
        c = mix(c, tint * (0.3 + luma(c)), 0.35 + 0.5 * rnd(cell, use + 10));
    }
    c += (rnd(floor(p / 1.5), use + 11) - 0.5) * 0.7 * u_noise / 100.0;
    c *= 1.0 - 0.6 * u_scanlines / 100.0 * step(0.5, fract(p.y / 5.0));
    return vec4(c, 1.0);
}
