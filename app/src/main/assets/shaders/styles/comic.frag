uniform float u_levels;
uniform float u_outline;
uniform float u_threshold;
uniform float u_dots;
uniform float u_size;

vec4 style(vec2 p) {
    vec3 c = soft(p, 3.0);
    vec3 flat_ = floor(min(c * u_levels, u_levels - 0.001)) / (u_levels - 1.0);
    if (u_dots > 0.0) {
        vec2 q = turn(p, 45.0) / u_size;
        float dark = 1.0 - luma(c);
        float r = 0.7 * sqrt(dark * u_dots / 100.0);
        flat_ *= 1.0 - 0.45 * inside((length(fract(q) - 0.5) - r) * u_size);
    }
    if (u_outline > 0.0) {
        float limit = 0.04 + 0.5 * u_threshold / 100.0;
        flat_ *= 1.0 - smoothstep(limit, limit * 1.25, edge(p, 0.5 * u_outline + 0.5));
    }
    return vec4(flat_, 1.0);
}
