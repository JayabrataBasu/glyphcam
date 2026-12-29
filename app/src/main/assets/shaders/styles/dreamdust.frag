uniform float u_amount;
uniform float u_size;
uniform float u_glow;
uniform float u_drift;
uniform float u_angle;
uniform int u_from;                  // 0 one tint, 1 the photo's colours
uniform vec3 u_tint;
uniform float u_photo;
uniform float u_seed;

// Glitter: more and brighter specks where the photo is light.
vec4 style(vec2 p) {
    vec2 way = vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    vec3 c = photoAt(p, 0.0) * u_photo / 100.0;
    for (int layer = 0; layer < 3; layer++) {
        float grain = u_size * (0.7 + 0.45 * float(layer)), cellSize = grain * 2.6;
        // Whole layers are blown a little way along, the larger specks further.
        vec2 q = (p - way * u_drift * 0.12 * float(layer)) / cellSize, home = floor(q);
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
            vec2 cell = home + vec2(x, y);
            int use = int(u_seed) * 40 + layer * 8;
            vec2 at = cell + 0.1 + 0.8 * vec2(rnd(cell, use), rnd(cell, use + 1));
            // Some specks have come loose from where they belong.
            float loose = rnd(cell, use + 2);
            vec2 from = at * cellSize - way * u_drift * 3.0 * loose * loose * loose * loose;
            vec3 there = pic(from, cellSize);
            float light = luma(there);
            if (rnd(cell, use + 3) > pow(light, 1.3) * 1.5 * u_amount / 100.0) continue;
            float r = length(q - at) * cellSize, big = 0.5 * grain * (0.5 + rnd(cell, use + 4));
            float shine = 0.35 + 0.65 * rnd(cell, use + 5) * rnd(cell, use + 6) * 2.0;
            float speck = inside(r - big) + u_glow / 100.0 * 0.6 * exp(-r * r / (big * big * 5.0));
            vec3 tint = u_from == 0 ? mix(u_tint, vec3(1.0, 0.9, 0.6), 0.6 * rnd(cell, use + 6)) : there / max(max(there.r, max(there.g, there.b)), 0.1);
            c += tint * speck * shine * (0.35 + 0.65 * light);
        }
    }
    return vec4(c, 1.0);
}
