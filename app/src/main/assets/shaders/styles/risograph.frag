uniform int u_inks;                  // 0 three, 1 two
uniform vec3 u_ink1;
uniform vec3 u_ink2;
uniform vec3 u_ink3;
uniform float u_size;
uniform float u_misregister;
uniform float u_grain;
uniform vec3 u_paper;

float amount(vec3 c, int ink) {
    if (u_inks == 1) return ink == 0 ? 1.0 - c.r : 1.0 - 0.5 * (c.g + c.b);
    return 1.0 - c[ink];
}

float screenOf(vec2 p, int ink) {
    float angle = 15.0;
    float way = float(ink) * 2.1 + 0.6;
    vec2 at = p + u_misregister * (ink == 0 ? 0.0 : 1.0) * vec2(cos(way), sin(way));
    vec2 q = turn(at, angle) / u_size;
    vec2 middle = floor(q) + 0.5;
    float t = amount(pic(turn(middle * u_size, -angle), u_size), ink);
    // All inks lie on one screen, only misregistered, as in the look we follow. Spot inks print stronger than the photo.
    t = smoothstep(0.3, 1.1, t);
    float dot = inside((length(q - middle) - 0.74 * sqrt(t)) * u_size) * step(0.004, t);
    float speck = hills(p / 1.6, 20 + ink) * 0.65 + hills(p / 5.0, 30 + ink) * 0.35;
    return dot * (1.0 - u_grain / 100.0 * smoothstep(0.45, 0.8, speck));
}

vec4 style(vec2 p) {
    vec3 c = u_paper * mix(vec3(1.0), u_ink1, screenOf(p, 0)) * mix(vec3(1.0), u_ink2, screenOf(p, 1));
    if (u_inks == 0) c *= mix(vec3(1.0), u_ink3, screenOf(p, 2));
    return vec4(c, 1.0);
}
