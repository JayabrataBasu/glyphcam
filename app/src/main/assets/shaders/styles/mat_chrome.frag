uniform float u_bands;
uniform float u_smooth;
uniform float u_shine;
uniform vec3 u_dark;
uniform vec3 u_light;
uniform float u_keep;

// The brightness as a rounded surface that mirrors a striped room: bands follow its slopes like contour lines.
vec4 style(vec2 p) {
    vec3 c = soft(p, 2.0 + 0.3 * u_smooth);
    float h = luma(c);
    float band = 0.5 - 0.5 * cos(2.0 * PI * h * u_bands);
    band = mix(band, smoothstep(0.15, 0.85, band), u_shine / 100.0);
    // Deep shadow stays plain.
    band *= smoothstep(0.02, 0.12, h);
    vec3 metal = mix(u_dark, u_light, band);
    metal += 0.35 * u_shine / 100.0 * pow(band, 8.0) * smoothstep(0.4, 1.0, h);
    return vec4(mix(metal, withLuma(c, clamp(luma(metal), 0.0, 1.0)), u_keep / 100.0), 1.0);
}
