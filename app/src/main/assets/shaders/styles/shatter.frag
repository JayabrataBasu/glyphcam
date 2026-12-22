uniform float u_shards;
uniform float u_displacement;
uniform float u_edge;
uniform float u_cracks;
uniform float u_x;
uniform float u_y;
uniform float u_seed;

// Rings of bent pieces around the place that was hit, each ring starting somewhere else.
vec4 style(vec2 p) {
    int use = int(u_seed) * 9;
    vec2 middle = vec2(u_x, u_y) / 100.0 * uSize, d = p - middle;
    float r = length(d), size = 900.0 / sqrt(u_shards);
    float a = atan(d.y, d.x) / (2.0 * PI) + 0.5;
    r += (hills(vec2(a * 14.0, 0.5), use + 1) - 0.5) * size * 0.18 * smoothstep(0.0, 0.05, min(a, 1.0 - a));
    float ring = floor(r / size + 0.35);
    float count = max(floor(2.0 * PI * max(ring, 0.6) * 0.8), 5.0);
    float at = a * count + rnd(vec2(ring, 0), use + 2);
    float piece = mod(floor(at), count);
    vec2 id = vec2(ring, piece);
    float acrossEdge = min(fract(at), 1.0 - fract(at)) * 2.0 * PI * r / count;
    float ringAt = fract(r / size + 0.35);
    float edge_ = min(acrossEdge, ring < 0.5 ? size : min(ringAt, 1.0 - ringAt) * size);
    vec2 tilt = vec2(rnd(id, use + 3), rnd(id, use + 4)) - 0.5;
    vec3 c = pic(p + tilt * u_displacement * 1.8, 0.0);
    // Every piece catches the light a little differently.
    c *= 1.0 + (rnd(id, use + 5) - 0.5) * 0.007 * u_displacement;
    c = mix(c, c * 0.35 + 0.42, 0.75 * inside(edge_ - 0.5 * u_edge) * step(0.5, u_edge));
    // Straight cracks out of the middle.
    float rays = a * 46.0, ray = floor(rays);
    float long_ = size * (0.35 + 1.5 * rnd(vec2(ray, 0), use + 6)) * u_cracks / 50.0;
    float off = abs(fract(rays) - 0.2 - 0.6 * rnd(vec2(ray, 1), use + 7)) * 2.0 * PI * r / 46.0;
    c = mix(c, vec3(0.92), 0.7 * inside(off - 0.8) * (1.0 - smoothstep(0.5 * long_, long_, r)) * step(1.0, u_cracks));
    return vec4(c, 1.0);
}
