uniform float u_size;
uniform float u_dispersion;
uniform float u_angle;
uniform float u_refraction;
uniform float u_joint;
uniform float u_seed;

vec2 seedAt(vec2 cell) { return cell + 0.12 + 0.76 * vec2(rnd(cell, int(u_seed) * 7 + 1), rnd(cell, int(u_seed) * 7 + 2)); }

// Pieces of glass: each shows the photo a little moved and split into colours in its own direction.
vec4 style(vec2 p) {
    vec2 q = p / u_size, home = floor(q), best = vec2(0.0), mine = vec2(0.0);
    float near = 1e9;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 s = seedAt(home + vec2(x, y));
        float d = distance(s, q);
        if (d < near) { near = d; best = s; mine = home + vec2(x, y); }
    }
    float edge_ = 1e9;
    for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
        vec2 s = seedAt(floor(best) + vec2(x, y));
        if (distance(s, best) > 1e-4) edge_ = min(edge_, dot(0.5 * (s + best) - q, normalize(s - best)));
    }
    edge_ *= u_size;
    float turned = (rnd(mine, 3) - 0.5) * 2.4 + radians(u_angle);
    vec2 way = vec2(cos(turned), sin(turned));
    vec2 from = p + (vec2(rnd(mine, 4), rnd(mine, 5)) - 0.5) * u_refraction * 1.6;
    float apart = u_dispersion * (0.35 + 0.65 * rnd(mine, 6));
    vec3 c = vec3(0.0), all = vec3(0.0);
    // Seven steps from red to blue, so that the split is a small rainbow and not three copies.
    for (int i = 0; i < 7; i++) {
        float t = float(i) / 6.0;
        vec3 w = max(vec3(1.0 - 2.2 * t, 1.0 - 2.6 * abs(t - 0.5), 2.2 * t - 1.2), 0.0);
        c += w * pic(from + way * apart * (t - 0.5) * 2.0, apart / 6.0);
        all += w;
    }
    c /= all;
    c *= 0.9 + 0.2 * rnd(mine, 7);
    // A bright line along the edge of each piece, then the joint.
    c += 0.18 * (1.0 - smoothstep(0.0, 5.0, edge_ - 0.5 * u_joint)) * step(0.5, u_joint);
    return vec4(mix(c, vec3(0.03), inside(edge_ - 0.5 * u_joint) * step(0.5, u_joint)), 1.0);
}
