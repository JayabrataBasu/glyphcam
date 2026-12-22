uniform float u_spacing;
uniform float u_darkness;
uniform float u_shift;
uniform float u_glow;

vec4 style(vec2 p) {
    float row = floor(p.y / u_spacing);
    // Every other row is late.
    vec2 q = p + vec2(mod(row, 2.0) < 0.5 ? 0.5 * u_shift : -0.5 * u_shift, 0.0);
    vec3 c = pic(q, 0.0), light = soft(p, 18.0) * 0.6 * u_glow / 100.0;
    c = c + light - c * light;
    float line = smoothstep(0.15, 0.5, abs(fract(p.y / u_spacing) - 0.5));
    return vec4(c * (1.0 - line * u_darkness / 100.0), 1.0);
}
