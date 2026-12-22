uniform float u_scale;
uniform float u_refraction;
uniform float u_dispersion;
uniform float u_frost;
uniform float u_highlight;
uniform float u_angle;
uniform float u_seed;

float dome(float t) { t = abs(fract(t) - 0.5) * 2.0; return sqrt(max(1.0 - t * t, 0.0)); }

// Distance from the middle of a hexagon one unit across to its edge, 0.5 at the edge.
float hexagon(vec2 q) {
    vec2 size = vec2(1.0, 1.7320508);
    vec2 a = mod(q, size) - 0.5 * size, b = mod(q + 0.5 * size, size) - 0.5 * size;
    vec2 g = abs(dot(a, a) < dot(b, b) ? a : b);
    return max(g.x, dot(g, vec2(0.5, 0.8660254)));
}

// How thick the glass is at q, in cells. The order is that of RELIEFS in Glasses.kt.
float thickness(vec2 q) {
    int use = int(u_seed) * 11;
    if (uKind == 0) return 0.5 * dome(q.x);
    if (uKind == 1) return 0.3 * (dome(q.x) + dome(q.y));
    if (uKind == 2) {
        // Hammer blows: round hollows that meet in ridges.
        vec2 home = floor(q);
        float near = 9.0;
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) near = min(near, distance(cellPoint(home + vec2(x, y), 0.8, use), q));
        return 0.8 * near * near;
    }
    if (uKind == 3) {
        vec2 f = abs(fract(turn(q, 45.0)) - 0.5);
        return 0.5 - max(f.x, f.y);
    }
    if (uKind == 4) return 0.28 * (1.0 - smoothstep(0.22, 0.5, hexagon(q)));
    if (uKind == 5) {
        // A drop's rings, pressed into every cell.
        float r = length(fract(q) - 0.5);
        return 0.10 * cos(2.0 * PI * 3.0 * r) * (1.0 - smoothstep(0.35, 0.5, r));
    }
    if (uKind == 6) {
        Cell c = cellAt(q, 0.95, use);
        vec2 lean = vec2(rnd(c.id, use + 3), rnd(c.id, use + 4)) - 0.5;
        return 0.10 * dot(q - c.at, lean) + 0.12 * smoothstep(0.0, 0.07, c.edge);
    }
    if (uKind == 7) return 0.5 * abs(fract(q.y + 0.5 * abs(fract(q.x * 0.5) - 0.5) * 2.0) - 0.5) * 2.0;
    if (uKind == 8) {
        // A few small bubbles of different sizes in nearly flat glass.
        float h = 0.05 * hills(q * 0.7, use + 1);
        vec2 home = floor(q);
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
            vec2 id = home + vec2(x, y);
            if (rnd(id, use + 2) > 0.5) continue;
            vec2 d = turn(q - cellPoint(id, 0.8, use + 3), 40.0 * rnd(id, use + 5));
            d.y *= 0.7;
            float r = 0.05 + 0.13 * rnd(id, use + 6) * rnd(id, use + 7), t = dot(d, d) / (r * r);
            if (t < 1.0) h -= r * sqrt(1.0 - t) * 0.9;
        }
        return h;
    }
    if (uKind == 9) {
        vec2 f = abs(fract(q) - 0.5) * 2.0;
        return 0.3 * (1.0 - pow(max(f.x, f.y), 4.0));
    }
    // Soft round domes, every other row half a step along.
    vec2 f = vec2(fract(q.x + 0.5 * mod(floor(q.y), 2.0)), fract(q.y)) - 0.5;
    return 0.55 * sqrt(max(1.0 - 3.6 * dot(f, f), 0.0));
}

vec4 style(vec2 p) {
    vec2 q = turn(p, u_angle) / u_scale;
    float e = max(0.02, 0.5 / (uUnit * u_scale));
    vec2 slope = vec2(thickness(q + vec2(e, 0)) - thickness(q - vec2(e, 0)), thickness(q + vec2(0, e)) - thickness(q - vec2(0, e))) / (2.0 * e);
    slope = turn(clamp(slope, -3.0, 3.0), -u_angle);
    vec2 bend = slope * u_scale * 0.55 * u_refraction / 100.0;
    vec2 grain = (vec2(rnd(p * uUnit, 1), rnd(p * uUnit, 2)) - 0.5) * 0.3 * u_frost;
    // Colours are bent by different amounts: that is where the rainbow at steep places comes from.
    vec3 c = spectrum(p + bend + grain, bend * 0.6 * u_dispersion / 100.0);
    if (uKind == 9) {
        // Each block has taken on one colour.
        c = mix(c, pic(turn((floor(q) + 0.5) * u_scale, -u_angle), u_scale), 0.6);
    }
    float light = dot(slope, vec2(0.6, 0.8)) * u_highlight / 100.0;
    c = light > 0.0 ? c + light * 0.45 * (1.0 - c) * (0.25 + luma(c)) : c * (1.0 + 0.5 * max(light, -1.2));
    // The brightest glints, only where the glass faces the light.
    c += 0.5 * u_highlight / 100.0 * pow(clamp(dot(normalize(vec3(slope, 1.0)), normalize(vec3(0.6, 0.8, 1.1))), 0.0, 1.0), 24.0) * smoothstep(0.1, 0.6, length(slope));
    return vec4(c, 1.0);
}
