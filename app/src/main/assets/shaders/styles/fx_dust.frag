uniform float u_density;

vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0);
    float much = u_density / 100.0;
    // Specks, light and dark, one at most in each square.
    for (int layer = 0; layer < 2; layer++) {
        float size = layer == 0 ? 38.0 : 95.0;
        vec2 cell = floor(p / size);
        if (rnd(cell, 10 + layer) > much * 0.6) continue;
        vec2 middle = (cell + 0.25 + 0.5 * vec2(rnd(cell, 12 + layer), rnd(cell, 14 + layer))) * size;
        float r = (layer == 0 ? 1.8 : 3.2) * (0.4 + rnd(cell, 16 + layer));
        float speck = inside(length(p - middle) + 1.6 * (hills(p / 1.8, 18) - 0.5) - r);
        c = mix(c, vec3(rnd(cell, 20 + layer) < 0.7 ? 0.93 : 0.06), 0.8 * speck);
    }
    // Hairs: short bent lines.
    vec2 cell = floor(p / 270.0);
    if (rnd(cell, 30) < much * 0.7) {
        vec2 d = p - (cell + 0.3 + 0.4 * vec2(rnd(cell, 31), rnd(cell, 32))) * 270.0;
        d = turn(d, 360.0 * rnd(cell, 33));
        float bend = 0.012 * (rnd(cell, 34) - 0.5) * d.x * d.x;
        float hair = inside(max(abs(d.y - bend) - 0.7, abs(d.x) - 34.0));
        c = mix(c, vec3(0.9), 0.65 * hair);
    }
    // Upright scratches that fade in and out.
    float column = floor(p.x / 60.0);
    if (rnd(vec2(column, 0), 40) < much * 0.35) {
        float x = (column + rnd(vec2(column, 0), 41)) * 60.0 + 2.0 * hills(vec2(p.y / 160.0, column), 42);
        c = mix(c, vec3(0.92), 0.35 * inside(abs(p.x - x) - 0.45) * smoothstep(0.35, 0.8, hills(vec2(p.y / 210.0, column), 43)));
    }
    return vec4(c, 1.0);
}
