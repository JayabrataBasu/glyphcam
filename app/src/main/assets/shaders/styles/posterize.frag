uniform float u_levels;
uniform float u_smoothing;
uniform int u_mode;                  // 0 per channel, 1 brightness

vec3 bands(vec3 v) { return floor(min(v * u_levels, u_levels - 0.001)) / (u_levels - 1.0); }

vec4 style(vec2 p) {
    vec3 c = soft(p, 0.16 * u_smoothing);
    if (u_mode == 0) return vec4(bands(c), 1.0);
    return vec4(withLuma(c, bands(vec3(luma(c))).r), 1.0);
}
