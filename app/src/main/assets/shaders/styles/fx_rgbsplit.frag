uniform float u_offset;

vec4 style(vec2 p) {
    vec2 way = vec2(u_offset, 0);
    seen = max(alphaAt(p, 0.0), max(alphaAt(p - way, 0.0), alphaAt(p + way, 0.0)));
    return vec4(pic(p - vec2(u_offset, 0), 0.0).r, pic(p, 0.0).g, pic(p + vec2(u_offset, 0), 0.0).b, 1.0);
}
