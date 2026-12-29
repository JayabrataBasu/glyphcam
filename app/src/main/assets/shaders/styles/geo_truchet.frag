uniform float u_tile;
uniform float u_width;
uniform float u_byTone;
uniform int u_ink;                   // 0 the photo's colours, 1 one colour
uniform vec3 u_inkColor;
uniform vec3 u_paper;
uniform float u_photo;
uniform float u_seed;

// Every tile has two quarter circles, turned one way or the other, so that they join into loops.
vec4 style(vec2 p) {
    vec2 id = floor(p / u_tile), f = p - id * u_tile;
    if (rnd(id, int(u_seed) * 3 + 1) < 0.5) f.x = u_tile - f.x;
    float d = min(abs(length(f) - 0.5 * u_tile), abs(length(f - u_tile) - 0.5 * u_tile));
    // The tone is read at the place itself, not per tile, so a line swells smoothly along its way.
    vec3 c = pic(p, 0.7 * u_tile);
    float l = luma(c);
    float half_ = 0.5 * u_tile * u_width / 100.0 * mix(1.0, 0.15 + 1.1 * l, u_byTone / 100.0);
    vec3 paper = mix(u_paper, c * 0.6, u_photo / 100.0);
    vec3 ink = u_ink == 0 ? withLuma(c, clamp(0.03 + 0.95 * l, 0.0, 1.0)) : u_inkColor;
    return vec4(mix(paper, ink, inside(d - half_)), 1.0);
}
