uniform float u_shift;
uniform float u_stops;
uniform vec3 u_stop1;
uniform vec3 u_stop2;
uniform vec3 u_stop3;
uniform vec3 u_stop4;
uniform vec3 u_stop5;
uniform vec3 u_stop6;
uniform int u_gradient;              // only fills in the colours

vec4 style(vec2 p) {
    vec3 stops[6] = vec3[6](u_stop1, u_stop2, u_stop3, u_stop4, u_stop5, u_stop6);
    float t = clamp(luma(pic(p, 0.0)) + u_shift / 100.0, 0.0, 1.0) * (u_stops - 1.0);
    int i = int(min(t, u_stops - 2.0));
    return vec4(mix(stops[i], stops[i + 1], t - float(i)), 1.0);
}
