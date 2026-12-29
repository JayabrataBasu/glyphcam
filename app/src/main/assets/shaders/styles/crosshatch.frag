uniform float u_size;
uniform float u_layers;
uniform float u_width;
uniform float u_angle;
uniform vec3 u_ink;
uniform vec3 u_paper;

vec4 style(vec2 p) {
    // Whole patches change from one pattern to the next.
    float dark = 1.0 - luma(pic((floor(p / u_size) + 0.5) * u_size, u_size));
    float ink = 0.0;
    for (int i = 0; i < int(u_layers); i++) {
        // Across first, then the two directions between.
        float angle = u_angle + (i == 0 ? 0.0 : i == 1 ? 90.0 : i == 2 ? 45.0 : 135.0);
        float away = abs(fract(turn(p, angle).y / u_size) - 0.5) * u_size;
        float from = i == 0 ? 0.06 : mix(0.5, 1.0, float(i - 1) / max(u_layers - 1.0, 1.0) * 0.6);
        float wide = 0.5 * u_width * step(from, dark) * (i == 0 ? 0.75 : 1.0);
        ink = max(ink, inside(away - wide) * min(wide * 2.0 * uUnit, 1.0));
    }
    return vec4(mix(u_paper, u_ink, ink), 1.0);
}
