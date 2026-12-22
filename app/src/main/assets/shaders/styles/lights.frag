uniform int u_on1;
uniform float u_x1;
uniform float u_y1;
uniform float u_radius1;
uniform float u_intensity1;
uniform int u_on2;
uniform float u_x2;
uniform float u_y2;
uniform float u_radius2;
uniform float u_intensity2;
uniform int u_on3;
uniform float u_x3;
uniform float u_y3;
uniform float u_radius3;
uniform float u_intensity3;
uniform int u_on4;
uniform float u_x4;
uniform float u_y4;
uniform float u_radius4;
uniform float u_intensity4;

float lamp(vec2 p, int on, float x, float y, float radius, float intensity) {
    if (on == 0) return 0.0;
    float r = length(p - vec2(x, y) / 1000.0 * uSize) / (radius / 100.0 * 0.5 * length(uSize));
    float fall = max(1.0 - r * r, 0.0);
    return fall * fall * intensity / 100.0;
}

vec4 style(vec2 p) {
    float light = lamp(p, u_on1, u_x1, u_y1, u_radius1, u_intensity1) + lamp(p, u_on2, u_x2, u_y2, u_radius2, u_intensity2)
        + lamp(p, u_on3, u_x3, u_y3, u_radius3, u_intensity3) + lamp(p, u_on4, u_x4, u_y4, u_radius4, u_intensity4);
    vec3 c = pic(p, 0.0);
    // Brightens what is there and adds a little haze, so that a light also shows on black.
    c = 1.0 - (1.0 - c) * exp(-1.6 * light * c) * (1.0 - min(0.16 * light, 0.5));
    seen = max(alphaAt(p, 0.0), min(0.16 * light, 0.5));
    return vec4(c, 1.0);
}
