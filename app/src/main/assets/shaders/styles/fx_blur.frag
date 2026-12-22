uniform int u_type;                  // 0 even, 1 zoom, 2 progressive
uniform float u_amount;
uniform float u_focus;
uniform float u_near;
uniform float u_far;
uniform float u_angle;

vec4 style(vec2 p) {
    float much = u_amount / 100.0;
    if (u_type == 0) {
        float wide = 90.0 * much * much + 6.0 * much;
        seen = softAlpha(p, wide);
        return vec4(soft(p, wide), 1.0);
    }
    if (u_type == 1) {
        vec2 d = p - 0.5 * uSize;
        // The larger the focus, the more of the middle stays sharp.
        float from = smoothstep(u_focus / 100.0 * 0.8, 1.0, length(d) / (0.5 * length(uSize)));
        float pull = 0.7 * much * mix(1.0, from, step(0.5, u_focus));
        vec3 sum = vec3(0.0);
        float stepLength = length(d) * pull / 24.0;
        seen = 0.0;
        for (int i = 0; i < 24; i++) {
            vec2 at = p - d * pull * (float(i) + 0.5) / 24.0;
            sum += pic(at, stepLength);
            seen += alphaAt(at, stepLength) / 24.0;
        }
        return vec4(sum / 24.0, 1.0);
    }
    vec2 way = vec2(sin(radians(u_angle)), cos(radians(u_angle)));
    float along = dot(p / uSize - 0.5, way) / (abs(way.x) + abs(way.y)) + 0.5;
    float here = mix(u_near, u_far, clamp(along, 0.0, 1.0)) / 100.0 * much * 1.6;
    seen = softAlpha(p, 90.0 * here * here + 6.0 * here);
    return vec4(soft(p, 90.0 * here * here + 6.0 * here), 1.0);
}
