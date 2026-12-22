uniform float u_intensity;
uniform float u_colour;

vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0);
    float one = hills(p / 1.4, 1) + hills(p / 2.6, 2) - 1.0;
    vec3 each = vec3(hills(p / 1.4, 3) + hills(p / 2.6, 4), hills(p / 1.4, 5) + hills(p / 2.6, 6), hills(p / 1.4, 7) + hills(p / 2.6, 8)) - 1.0;
    // Film shows its grain most in the middle tones.
    float l = luma(c);
    return vec4(c + mix(vec3(one), each, u_colour / 100.0) * 0.55 * u_intensity / 100.0 * (0.35 + 2.6 * l * (1.0 - l)), 1.0);
}
