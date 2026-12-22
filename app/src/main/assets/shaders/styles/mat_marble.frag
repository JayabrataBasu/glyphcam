uniform float u_size;
uniform float u_turbulence;
uniform float u_vein;
uniform float u_lines;
uniform vec3 u_tint;
uniform float u_seed;

vec2 stir(vec2 q, int use) { return vec2(hills(q, use) + 0.5 * hills(2.1 * q, use + 1), hills(q, use + 2) + 0.5 * hills(2.1 * q, use + 3)) / 1.5 - 0.5; }

vec4 style(vec2 p) {
    int use = int(u_seed) * 17;
    float much = u_turbulence / 100.0;
    // Colours stirred in water: the place is moved, and the moved place moved again.
    vec2 q = p / u_size;
    vec2 a = stir(q, use), b = stir(q + 2.6 * much * a, use + 4);
    vec3 c = movedPic(p + b * much * u_size * 0.8);
    float along = hills(0.8 * q + 2.4 * much * b, use + 8) + 0.35 * b.x;
    float line = 0.5 + 0.5 * sin(2.0 * PI * u_lines * along);
    float l = luma(c), show = u_vein / 100.0 * smoothstep(0.02, 0.25, l);
    c *= 1.0 + 0.9 * show * (line - 0.5);
    return vec4(c + (u_tint - c) * pow(line, 6.0) * show * 0.3, 1.0);
}
