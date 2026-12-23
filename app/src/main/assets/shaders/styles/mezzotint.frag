uniform float u_size;
uniform float u_dash;
uniform float u_density;
uniform int u_from;                  // 0 photo, 1 paper
uniform vec3 u_ink;
uniform vec3 u_paper;
uniform float u_seed;

vec4 style(vec2 p) {
    int s = int(u_seed) * 7;
    float row = floor(p.y / u_size);
    float along = u_size * u_dash;
    float x = p.x / along + rnd(vec2(row, 0), s);
    vec2 cell = vec2(floor(x), row);
    vec2 middle = vec2((cell.x + 0.5 - rnd(vec2(row, 0), s)) * along, (row + 0.5) * u_size);
    float dark = 1.0 - luma(pic(middle, along * 0.6));
    float chance = clamp(dark * dark * (0.4 + dark) * u_density / 50.0, 0.0, 1.0);
    vec3 under = u_from == 0 ? pic(p, 0.0) : u_paper;
    return vec4(rnd(cell, s + 1) < chance ? u_ink : under, 1.0);
}
