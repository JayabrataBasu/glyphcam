uniform float u_thickness;
uniform float u_bands;
uniform float u_flow;
uniform float u_glow;
uniform float u_smooth;
uniform float u_seed;

// Light mirrored from both sides of a thin skin: each colour is strong or weak depending on its thickness.
vec4 style(vec2 p) {
    int use = int(u_seed) * 9;
    float l = luma(soft(p, 0.3 * u_smooth));
    float flow = rough(p / 330.0 + 0.8 * vec2(hills(p / 260.0, use + 5), hills(p / 260.0, use + 6)), use) - 0.5;
    float thick = 0.25 + u_thickness / 100.0 + 0.62 * u_bands * l + 2.2 * u_flow / 100.0 * flow;
    // Red, green and blue have wavelengths of about 650, 540 and 450.
    vec3 film = 0.5 - 0.5 * cos(2.0 * PI * thick * vec3(0.83, 1.0, 1.2));
    float bright = mix(u_glow / 100.0, 1.0, smoothstep(0.0, 0.8, l));
    return vec4(film * bright, 1.0);
}
