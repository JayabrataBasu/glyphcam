uniform float u_levels;
uniform float u_smooth;
uniform float u_width;
uniform float u_fifth;
uniform int u_ink;                   // 0 one colour, 1 the photo's colours
uniform vec3 u_inkColor;
uniform vec3 u_paper;
uniform float u_photo;
uniform float u_glow;

float land(vec2 p) { return luma(soft(p, 1.5 + 0.35 * u_smooth)) * u_levels; }

// Brightness as height, with a line at every level, like the contour lines of a map.
vec4 style(vec2 p) {
    float h = land(p), e = 1.0;
    vec2 slope = vec2(land(p + vec2(e, 0)) - land(p - vec2(e, 0)), land(p + vec2(0, e)) - land(p - vec2(0, e))) / (2.0 * e);
    float steep = length(slope), level = floor(h + 0.5);
    // Distance to the nearest line in units; on level ground there is none.
    // On steep ground the lines grow thin and faint, so that only gentle slopes shine.
    float d = abs(h - level) / max(steep, 1e-4), faint = min(0.12 / max(steep, 1e-4), 1.0) * (0.25 + 1.5 * smoothstep(0.55, 0.85, hills(p / 9.0, 5)));
    float half_ = 0.5 * u_width * (u_fifth > 0.5 && mod(level, u_fifth) < 0.5 ? 2.0 : 1.0);
    float there = step(0.5, level) * smoothstep(0.002, 0.008, steep);
    vec3 c = pic(p, 0.0);
    vec3 ink = u_ink == 0 ? u_inkColor * (0.45 + 0.55 * clamp(level / u_levels, 0.0, 1.0)) : withLuma(c, max(luma(c), 0.45));
    vec3 ground = mix(u_paper, c, u_photo / 100.0);
    ground += ink * there * faint * 0.5 * u_glow / 100.0 * exp(-d / 5.0);
    return vec4(mix(ground, ink, inside(d - half_) * there * faint), 1.0);
}
