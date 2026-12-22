uniform int u_type;                  // as in StyleBlur.kt; 0 is off
uniform float u_amount;
uniform float u_focus;
uniform float u_angle;
uniform float u_near;
uniform float u_far;

vec4 disc(vec2 p, float much) {
    float wide = 50.0 * much * (much + 1.0);
    seen = softAlpha(p, wide);
    return vec4(soft(p, wide), 1.0);
}

// Averages along a curve through p: a straight line, or around or away from the middle.
vec4 along(vec2 p, int kind, float reach) {
    vec2 d = p - 0.5 * uSize, way = vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    float wide = kind == 0 ? reach / 24.0 : length(d) * reach / 24.0;
    vec3 sum = vec3(0.0);
    seen = 0.0;
    for (int i = 0; i < 24; i++) {
        float t = ((float(i) + 0.5) / 24.0 - 0.5) * reach;
        vec2 at = kind == 0 ? p + way * t : kind == 1 ? 0.5 * uSize + turn(d, degrees(t)) : p + d * t;
        sum += pic(at, wide);
        seen += alphaAt(at, wide) / 24.0;
    }
    return vec4(sum / 24.0, 1.0);
}

vec4 style(vec2 p) {
    float much = u_amount / 100.0;
    vec2 q = p / uSize - 0.5;
    float out_ = length(p - 0.5 * uSize) / (0.5 * length(uSize));
    // The larger the focus, the larger the part in the middle that stays sharp.
    float round_ = smoothstep(0.7 * u_focus / 100.0, 0.7 * u_focus / 100.0 + 0.35, out_);
    vec2 way = vec2(-sin(radians(u_angle)), cos(radians(u_angle)));
    float side = dot(q, way) / (abs(way.x) + abs(way.y)) + 0.5;       // 0 to 1 across the picture
    if (u_type == 1) return disc(p, much);
    if (u_type == 2) {
        // A lens: bright points grow into discs.
        float wide = 90.0 * much * round_;
        vec3 sum = vec3(0.0);
        float all = 0.0;
        for (int i = 0; i < 32; i++) {
            float r = sqrt((float(i) + 0.5) / 32.0), a = float(i) * 2.39996323;
            vec3 c = pic(p + wide * r * vec2(cos(a), sin(a)), wide * 0.25);
            float w = 0.15 + pow(max(c.r, max(c.g, c.b)), 4.0) * 3.0;
            sum += w * c;
            all += w;
        }
        seen = softAlpha(p, wide);
        return vec4(sum / all, 1.0);
    }
    if (u_type == 3) return disc(p, much * smoothstep(0.4 * u_focus / 100.0, 0.4 * u_focus / 100.0 + 0.25, abs(side - 0.5)));
    if (u_type == 4) return along(p, 0, 260.0 * much);
    if (u_type == 5) return along(p, 1, 0.7 * much * round_);
    if (u_type == 6) return along(p, 2, 0.8 * much * round_);
    if (u_type == 7) {
        // Pebbled glass: small lenses that each show a slightly different place.
        vec2 cell = p / 34.0;
        vec2 shift = vec2(hills(cell, 1) + hills(cell * 2.3, 2), hills(cell, 3) + hills(cell * 2.3, 4)) - 1.0;
        return disc(p + shift * 110.0 * much, 0.12 * much);
    }
    if (u_type == 8) return disc(p, much * smoothstep(0.0, 1.0, max(side - u_focus / 100.0, 0.0) / max(1.0 - u_focus / 100.0, 0.05)));
    return disc(p, much * 1.6 * mix(u_near, u_far, clamp(side, 0.0, 1.0)) / 100.0);
}
