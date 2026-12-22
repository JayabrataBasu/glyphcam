uniform float u_intensity;

// A tight glow, the size of a character.
vec4 style(vec2 p) {
    vec3 light = 0.6 * soft(p, 7.0) + 0.4 * soft(p, 18.0);
    vec3 c = pic(p, 0.0);
    light *= 1.3 * u_intensity / 100.0;
    c += light - c * min(light, 1.0);
    seen = lightAlpha(p, c);
    return vec4(c, 1.0);
}
