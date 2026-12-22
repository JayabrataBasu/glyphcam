uniform float u_threshold;
uniform float u_thickness;
uniform float u_glow;
uniform int u_from;                  // 0 one colour, 1 the photo's
uniform vec3 u_colour;
uniform float u_dim;

float line(vec2 p, float reach) {
    float limit = 0.02 + 0.4 * u_threshold / 100.0;
    return smoothstep(limit, limit + 0.12, edge(p, reach));
}

vec4 style(vec2 p) {
    float hard = line(p, u_thickness), halo = 0.0;
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 2.39996323;
        halo += line(p + 24.0 * sqrt((float(i) + 0.5) / 12.0) * vec2(cos(a), sin(a)), u_thickness + 3.0) / 12.0;
    }
    vec3 near = pic(p, 6.0);
    vec3 tint = u_from == 0 ? u_colour : near / max(max(near.r, max(near.g, near.b)), 0.15);
    vec3 light = tint * (hard + u_glow / 100.0 * halo);
    vec3 c = pic(p, 0.0) * (1.0 - u_dim / 100.0);
    return vec4(c + light - c * min(light, 1.0), 1.0);
}
