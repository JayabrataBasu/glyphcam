uniform int u_dot;                   // 0 ink that runs together, 1 soft dots, 2 sharp dots
uniform float u_size;
uniform float u_gridNoise;
uniform float u_softness;
uniform float u_minDot;
uniform float u_gainC;
uniform float u_gainM;
uniform float u_gainY;
uniform float u_gainK;
uniform vec3 u_cyan;
uniform vec3 u_magenta;
uniform vec3 u_yellow;
uniform vec3 u_black;
uniform vec3 u_paper;

float amount(vec3 c, int ink) {
    float k = 1.0 - max(c.r, max(c.g, c.b));
    float t = ink == 3 ? k * k * u_gainK : (1.0 - c[ink] - 0.5 * k) * (ink == 0 ? u_gainC : ink == 1 ? u_gainM : u_gainY);
    return clamp(max(t / 100.0, u_minDot / 100.0 * 0.4), 0.0, 1.0);
}

float inkAt(vec2 p, int ink) {
    float angle = ink == 0 ? 15.0 : ink == 1 ? 75.0 : ink == 2 ? 0.0 : 45.0;
    vec2 q = turn(p, angle) / u_size;
    vec2 cell = floor(q);
    float field = 0.0;                                     // drops pull towards each other
    float d = 1e3;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 c = cell + vec2(x, y);
        vec2 shift = vec2(rnd(c, 40 + ink), rnd(c, 50 + ink)) - 0.5;
        vec2 middle = c + 0.5 + shift * 0.9 * u_gridNoise / 100.0;
        float t = amount(pic(turn(middle * u_size, -angle), u_size), ink);
        if (t < 0.004) continue;
        float r = 0.72 * sqrt(t) * (1.0 + 0.3 * u_gridNoise / 100.0 * (rnd(c, 60 + ink) - 0.5));
        float away = length(q - middle);
        d = min(d, away - r);
        float pull = max(1.0 - away * away / (4.0 * r * r), 0.0);
        field += pull * pull;
    }
    // One drop alone has its edge where the field is 9/16.
    if (u_dot == 0) d = (0.5625 - field) * 0.42;
    float blur = u_dot == 2 ? 0.0 : u_softness / 100.0 * 0.35;
    float hard = inside(d * u_size);
    return blur > 0.0 ? mix(hard, smoothstep(blur, -blur, d), min(blur * u_size * uUnit, 1.0)) : hard;
}

vec4 style(vec2 p) {
    float speck = hills(p / 1.5, 70) - 0.5;
    vec3 c = u_paper * (1.0 + 0.08 * speck);
    c *= mix(vec3(1.0), u_yellow, inkAt(p, 2)) * mix(vec3(1.0), u_magenta, inkAt(p, 1));
    c *= mix(vec3(1.0), u_cyan, inkAt(p, 0));
    c = mix(c, u_black * (1.0 + 0.3 * speck), 0.93 * inkAt(p, 3));
    return vec4(c, 1.0);
}
