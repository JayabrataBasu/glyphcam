uniform float u_cell;
uniform float u_height;
uniform float u_base;
uniform int u_up;                    // 0 bright parts are high, 1 dark parts
uniform float u_angle;
uniform float u_tilt;
uniform float u_zoom;
uniform float u_shade;
uniform float u_gap;
uniform vec3 u_paper;

float high(vec3 c) { float l = luma(c); return u_base + 2.6 * u_height * (u_up == 0 ? l : 1.0 - l); }

// The photo as a board of square columns, seen from above at a slant. Follows the line of sight from column to column.
vec3 look(vec2 p) {
    float rise = sin(radians(u_tilt)), flat_ = cos(radians(u_tilt)), top = u_base + 2.6 * u_height;
    vec2 q = (p - 0.5 * uSize) / (u_zoom / 100.0);
    q.y -= 0.35 * top * flat_;
    // Where the line of sight passes the height `top`, and its way over the board while it sinks.
    vec2 at = turn(vec2(q.x, (q.y + top * flat_) / rise), u_angle) + 0.5 * uSize;
    vec2 way = turn(vec2(0.0, -1.0), u_angle);
    way = mix(way, vec2(1e-4), lessThan(abs(way), vec2(1e-4)));
    float sink = rise / flat_;       // per unit along the board
    vec2 id = floor(at / u_cell), dir = sign(way), last = floor((uSize - 0.5) / u_cell);
    vec2 next = ((id + max(dir, 0.0)) * u_cell - at) / way, each = u_cell / abs(way);
    float gone = 0.0;
    int face = 0;
    for (int i = 0; i < 160; i++) {
        float z = top - gone * sink, leave = min(next.x, next.y);
        if (z < 0.0) break;
        if (all(greaterThanEqual(id, vec2(0.0))) && all(lessThanEqual(id, last))) {
            vec3 c = pic((id + 0.5) * u_cell, u_cell);
            float h = high(c);
            if (z <= h && face > 0) {
                // A side: darker, and darker still towards the foot.
                float dark = (face == 1 ? 0.55 : 0.85) * u_shade / 100.0;
                return c * (1.0 - dark) * (0.75 + 0.25 * z / max(h, 1.0));
            }
            if (top - leave * sink <= h) {
                vec2 on = abs(fract((at + way * (top - h) / sink) / u_cell) - 0.5) * u_cell;
                float line = 0.5 * u_cell - max(on.x, on.y) - 0.5 * u_gap;
                return mix(c, c * 0.35, clamp(0.5 - line * uUnit * u_zoom / 100.0, 0.0, 1.0) * step(0.5, u_gap));
            }
        }
        gone = leave;
        if (next.x < next.y) { next.x += each.x; id.x += dir.x; face = 1; } else { next.y += each.y; id.y += dir.y; face = 2; }
    }
    return u_paper;
}

vec4 style(vec2 p) {
    float o = 0.25 / uUnit;
    return vec4(0.5 * (look(p + vec2(o, 0.5 * o)) + look(p - vec2(o, 0.5 * o))), 1.0);
}
