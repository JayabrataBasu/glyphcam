uniform float u_cell;
uniform float u_node;
uniform int u_lines;                 // 0 web, 1 wiring
uniform float u_soft;
uniform float u_links;
uniform float u_width;
uniform int u_labels;
uniform float u_ownColor;
uniform vec3 u_inkColor;
uniform float u_dim;
uniform float u_seed;

const int DIGITS[10] = int[](0x7B6F, 0x2C97, 0x73E7, 0x73CF, 0x5BC9, 0x79CF, 0x79EF, 0x7249, 0x7BEF, 0x7BCF);

float digit(int k, vec2 q) {
    if (q.x < 0.0 || q.y < 0.0 || q.x >= 3.0 || q.y >= 5.0) return 0.0;
    return float((DIGITS[k] >> (14 - 3 * int(q.y) - int(q.x))) & 1);
}
float line(vec2 p, vec2 a, vec2 b) { vec2 d = b - a; return length(p - a - d * clamp(dot(p - a, d) / max(dot(d, d), 1e-3), 0.0, 1.0)); }

// The strongest of five places in the cell; there is a part only where the photo has something to mark.
vec3 part(vec2 id, int use) {
    vec3 best = vec3(0.0);
    for (int k = 0; k < 5; k++) {
        vec2 at = (id + 0.15 + 0.7 * vec2(rnd(id * 8.0 + float(k), use), rnd(id * 8.0 + float(k), use + 1))) * u_cell;
        float e = u_lines == 0 ? luma(pic(at, 8.0)) + 0.01 : edge(at, 10.0) + 0.01;
        if (e > best.z) best = vec3(at, e);
    }
    return best;
}

// Small lights where the photo is bright, joined by fine straight threads.
vec4 web(vec2 p, int use) {
    vec3 c = soft(p, 0.5 * u_soft);
    c = mix(c, vec3(luma(c)) * vec3(0.10, 0.16, 0.24), u_dim / 100.0);
    vec3 ink = mix(u_inkColor, min(pic(p, 20.0) * 1.3 + 0.35, 1.0), u_ownColor / 100.0);
    vec2 home = floor(p / u_cell);
    vec3 parts[25];
    for (int i = 0; i < 25; i++) parts[i] = part(home + vec2(i % 5 - 2, i / 5 - 2), use);
    float light = 0.0;
    for (int i = 0; i < 25; i++) {
        vec2 id = home + vec2(i % 5 - 2, i / 5 - 2);
        float own = smoothstep(0.5, 0.75, parts[i].z), r = length(p - parts[i].xy) / u_node;
        light += own * (inside((r - 0.7 - 0.6 * rnd(id, use + 6)) * u_node) + 0.5 * exp(-r * r / 6.0));
        for (int k = i + 1; k < 25; k++) {
            float reach = distance(parts[i].xy, parts[k].xy) / u_cell;
            if (reach > 1.7 || rnd(id * 31.0 + float(k), use + 3) > u_links / 100.0) continue;
            light += 0.45 * own * smoothstep(0.5, 0.75, parts[k].z) * (1.0 - reach / 1.7) * inside(line(p, parts[i].xy, parts[k].xy) - 0.5 * u_width);
        }
    }
    return vec4(mix(c, ink, min(light, 1.0)), 1.0);
}

// Parts at the photo's outlines, joined by lines with square corners as in a wiring diagram.
vec4 style(vec2 p) {
    int use = int(u_seed) * 7;
    if (u_lines == 0) return web(p, use);
    vec3 c = soft(p, 0.5 * u_soft);
    c = mix(c, vec3(luma(c)) * vec3(0.10, 0.16, 0.24), u_dim / 100.0);
    vec2 home = floor(p / u_cell);
    vec3 parts[9];
    for (int i = 0; i < 9; i++) parts[i] = part(home + vec2(i % 3 - 1, i / 3 - 1), use);
    float d = 1e9;
    for (int i = 0; i < 9; i++) {
        vec2 id = home + vec2(i % 3 - 1, i / 3 - 1), a = parts[i].xy;
        for (int k = 0; k < 2; k++) {
            if (k == 0 ? i % 3 == 2 : i > 5) continue;
            vec3 to = parts[i + (k == 0 ? 1 : 3)];
            if (rnd(id, use + 3 + k) > u_links / 100.0) continue;
            vec2 corner = k == 0 ? vec2(to.x, a.y) : vec2(a.x, to.y);
            d = min(d, min(line(p, a, corner), line(p, corner, to.xy)));
        }
    }
    c = mix(c, u_inkColor, 0.75 * inside(d - 0.5 * u_width));
    for (int i = 0; i < 9; i++) {
        vec2 id = home + vec2(i % 3 - 1, i / 3 - 1), q = p - parts[i].xy;
        float kind = rnd(id, use + 6), away = kind < 0.5 ? length(q) - u_node : max(abs(q.x), abs(q.y)) - u_node;
        c = mix(c, kind < 0.25 ? u_inkColor : vec3(0.02, 0.04, 0.07), inside(away));
        c = mix(c, u_inkColor, inside(abs(away) - 0.5 * u_width - 0.3));
        if (u_labels == 1) {
            vec2 t = (q - vec2(u_node + 5.0, -u_node - 12.0)) / 2.5;
            int value = int(rnd(id, use + 7) * 100.0);
            c = mix(c, u_inkColor, digit(value / 10, t) + digit(value % 10, t - vec2(4, 0)));
        }
    }
    return vec4(c, 1.0);
}
