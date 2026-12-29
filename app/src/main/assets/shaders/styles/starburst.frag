uniform int u_pattern;               // 0 petals, 1 mirrors
uniform float u_segments;
uniform float u_rotation;
uniform float u_zoom;
uniform float u_x;
uniform float u_y;

vec4 style(vec2 p) {
    vec2 d = p - 0.5 * uSize;
    float slice = 2.0 * PI / u_segments;
    float a = atan(d.y, d.x) + radians(u_rotation);
    a = abs(mod(a, slice) - 0.5 * slice);
    if (u_pattern == 0) {
        // Every ray is a strip of small photos, laid sideways and mirrored along its middle; nothing lies beside it.
        float small = 0.13 * u_zoom / 100.0;
        vec2 strip = vec2(cos(a), sin(a)) * length(d) / small + vec2(u_x, u_y - 50.0) / 100.0 * uSize;
        if (strip.y > uSize.y || strip.y < 0.0) return vec4(0.0, 0.0, 0.0, 1.0);
        strip.x = uSize.x - abs(mod(strip.x, 2.0 * uSize.x) - uSize.x);
        return vec4(pic(strip, 1.0 / small), 1.0);
    }
    vec2 from = vec2(u_x, u_y) / 100.0 * uSize + length(d) * 100.0 / u_zoom * vec2(sin(a), -cos(a));
    // Past the photo's edge it is mirrored back.
    from = uSize - abs(mod(from, 2.0 * uSize) - uSize);
    return vec4(pic(from, min(100.0 / u_zoom, 4.0)), 1.0);
}
