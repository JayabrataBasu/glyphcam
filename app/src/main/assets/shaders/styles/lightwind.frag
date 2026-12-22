uniform float u_threshold;
uniform float u_length;
uniform float u_angle;
uniform float u_intensity;
uniform float u_strands;
uniform float u_seed;

// Light is blown along in strands: each place looks back against the wind for something bright.
vec4 style(vec2 p) {
    vec2 way = vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    float row = dot(p, vec2(-way.y, way.x));
    float strand = 0.6 * hills(vec2(row / 5.0, 0.5), int(u_seed) * 3 + 1) + 0.4 * hills(vec2(row / 19.0, 0.5), int(u_seed) * 3 + 2);
    float reach = u_length * 9.0 * mix(1.0, 0.25 + 1.5 * strand * strand, u_strands / 100.0);
    vec3 c = pic(p, 0.0), wind = vec3(0.0);
    float limit = u_threshold / 100.0, all = 0.0;
    for (int i = 0; i < 48; i++) {
        float t = (float(i) + 0.5) / 48.0;
        vec3 there = pic(p - way * reach * t, reach / 48.0);
        float w = (1.0 - t) * (1.0 - t) * smoothstep(0.0, 0.12, t);
        wind += w * there * smoothstep(limit - 0.1, limit + 0.25, luma(there));
        all += w;
    }
    wind = wind / all * 2.2 * u_intensity / 100.0 * mix(1.0, 0.5 + strand, u_strands / 100.0);
    // What is already bright stays as it is; the wind shows beyond it.
    return vec4(max(c, min(wind, 1.0)), 1.0);
}
