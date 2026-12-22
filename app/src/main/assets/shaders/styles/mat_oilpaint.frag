uniform float u_brush;
uniform float u_sharp;
uniform float u_relief;
uniform float u_colour;

// Eight wedges around the place; the evenest ones decide the colour, so daubs stay flat and outlines firm.
vec3 daub(vec2 p) {
    float reach = 2.0 * u_brush, wide = reach / 3.5;
    // Turn the wedges along the outline here.
    vec2 slope = vec2(luma(pic(p + vec2(reach, 0) * 0.5, reach * 0.5)) - luma(pic(p - vec2(reach, 0) * 0.5, reach * 0.5)),
                      luma(pic(p + vec2(0, reach) * 0.5, reach * 0.5)) - luma(pic(p - vec2(0, reach) * 0.5, reach * 0.5)));
    float turn_ = length(slope) > 1e-4 ? atan(slope.y, slope.x) : 0.0;
    vec2 along = vec2(-sin(turn_), cos(turn_));
    float longer = 1.0 + 0.8 * clamp(4.0 * length(slope), 0.0, 1.0);
    vec3 sum = vec3(0.0);
    float all = 0.0;
    for (int k = 0; k < 8; k++) {
        vec3 mean = pic(p, wide), square = mean * mean;
        for (int i = 0; i < 6; i++) {
            float r = reach * (i < 2 ? 0.4 : 0.9), a = turn_ + (float(k) + (i < 2 ? (float(i) - 0.5) * 0.5 : (float(i) - 3.5) * 0.28)) * PI / 4.0;
            vec2 d = r * vec2(cos(a), sin(a));
            d += along * dot(d, along) * (longer - 1.0);
            vec3 c = pic(p + d, wide);
            mean += c; square += c * c;
        }
        mean /= 7.0; square = abs(square / 7.0 - mean * mean);
        float w = pow(1.0 / (1e-3 + square.r + square.g + square.b), 1.0 + 5.0 * u_sharp / 100.0) * 1e-9;
        sum += w * mean; all += w;
    }
    return sum / max(all, 1e-30);
}

vec4 style(vec2 p) {
    vec3 c = daub(p);
    if (u_relief > 0.0) {
        // Paint has thickness: hairs of the brush along the outline, lit from the upper left.
        float reach = 2.0 * u_brush;
        vec2 slope = vec2(luma(soft(p + vec2(reach, 0), reach)) - luma(soft(p - vec2(reach, 0), reach)), luma(soft(p + vec2(0, reach), reach)) - luma(soft(p - vec2(0, reach), reach)));
        vec2 way = normalize(vec2(-slope.y, slope.x) + vec2(0.03, 0.012));
        // Hairs are found by smearing dots along the brush's way.
        float hair = 0.0;
        for (int i = -5; i <= 5; i++) hair += hills((p + way * float(i) * 0.35 * reach) / 2.6, 3) / 11.0;
        c *= 1.0 + (hair - 0.5) * 2.2 * u_relief / 100.0;
    }
    return vec4(clamp(luma(c) + (c - luma(c)) * (1.0 + u_colour / 100.0), 0.0, 1.0), 1.0);
}
