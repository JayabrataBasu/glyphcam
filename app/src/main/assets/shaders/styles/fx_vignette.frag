uniform float u_amount;
uniform float u_size;
uniform float u_feather;
uniform float u_roundness;
uniform int u_shape;                 // 0 round, 1 rectangular
uniform vec3 u_colour;
uniform float u_x;
uniform float u_y;

vec4 style(vec2 p) {
    vec2 d = p - vec2(u_x, u_y) / 100.0 * uSize;
    // Roundness goes from the picture's own shape to a circle or square.
    vec2 halfSize = mix(0.5 * uSize, vec2(0.25 * (uSize.x + uSize.y)), u_roundness / 100.0);
    vec2 q = abs(d) / halfSize;
    float r = u_shape == 0 ? length(q) * 0.7071 : max(q.x, q.y);
    float clear = mix(0.1, 1.1, u_size / 100.0);
    float soft_ = mix(0.01, 0.9, u_feather / 100.0);
    float dark = smoothstep(clear - 0.5 * soft_, clear + 0.5 * soft_, r) * u_amount / 100.0;
    return vec4(mix(pic(p, 0.0), u_colour, dark), 1.0);
}
