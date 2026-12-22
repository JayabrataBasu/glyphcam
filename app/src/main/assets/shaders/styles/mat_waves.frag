uniform float u_amplitude;
uniform float u_wavelength;
uniform float u_angle;
uniform float u_chop;
uniform float u_highlight;
uniform float u_seed;

float water(vec2 p) {
    vec2 q = turn(p, u_angle) / u_wavelength;
    int use = int(u_seed) * 7;
    float bend = (hills(q * vec2(0.6, 0.22), use) - 0.5) * 2.4 * u_chop / 100.0;
    float a = 0.5 + 0.5 * sin(2.0 * PI * (q.x + bend));
    // Choppy water has narrow crests and wide hollows.
    return pow(a, 1.0 + 1.6 * u_chop / 100.0) + 0.25 * u_chop / 100.0 * hills(q * vec2(2.3, 0.8), use + 1);
}

vec4 style(vec2 p) {
    float e = 1.5;
    vec2 slope = vec2(water(p + vec2(e, 0)) - water(p - vec2(e, 0)), water(p + vec2(0, e)) - water(p - vec2(0, e))) / (2.0 * e) * u_wavelength / 6.0;
    vec3 c = movedPic(p + slope * u_amplitude * 0.7);
    float light = water(p) - 0.45;
    c *= 1.0 + 0.9 * light * u_highlight / 100.0;
    c += 0.10 * u_highlight / 100.0 * pow(max(light, 0.0) * 1.6, 3.0);
    return vec4(c, 1.0);
}
