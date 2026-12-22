uniform float u_offset;

// Red and blue move apart around each mark; larger areas of one colour stay as they are.
vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0), wide = soft(p, 3.0 * u_offset + 4.0);
    float mark = smoothstep(0.04, 0.2, length(c - wide));
    float red = pic(p - vec2(u_offset, 0), 0.0).r, blue = pic(p + vec2(u_offset, 0), 0.0).b;
    float near = max(mark, max(smoothstep(0.04, 0.2, abs(red - wide.r)), smoothstep(0.04, 0.2, abs(blue - wide.b))));
    seen = lightAlpha(p, mix(c, vec3(red, c.g, blue), near));
    return vec4(mix(c, vec3(red, c.g, blue), near), 1.0);
}
