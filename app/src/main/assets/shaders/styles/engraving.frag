uniform float u_size;
uniform float u_depth;
uniform float u_angle;
uniform float u_wave;
uniform float u_waveLength;
uniform vec3 u_ink;
uniform vec3 u_paper;

vec4 style(vec2 p) {
    vec2 q = turn(p, u_angle);
    float x = q.x * 2.0 * PI / u_waveLength;
    float bend = 0.3 * u_wave / 100.0 * u_waveLength;
    // Two waves that do not repeat together look drawn by hand.
    float wave = bend * (0.65 * sin(x) + 0.35 * sin(x * 0.37 + 1.0 + 0.004 * q.y));
    float slope = bend * 2.0 * PI / u_waveLength * (0.65 * cos(x) + 0.13 * cos(x * 0.37 + 1.0 + 0.004 * q.y));
    float line = (q.y + wave) / u_size;
    float away = abs(fract(line) - 0.5) * u_size / sqrt(1.0 + slope * slope);
    float dark = 1.0 - luma(pic(p, 3.0));
    float share = mix(0.3, clamp(0.04 + 0.5 * dark * dark + smoothstep(0.42, 0.72, dark), 0.0, 1.0), u_depth / 100.0);
    float ink = share >= 0.97 ? 1.0 : inside(away - 0.5 * u_size * share);
    return vec4(mix(u_paper, u_ink, ink), 1.0);
}
