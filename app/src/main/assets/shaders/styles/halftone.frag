uniform float u_size;
uniform float u_angle;
uniform int u_shape;                 // 0 square, 1 dot, 2 line
uniform vec3 u_ink;
uniform vec3 u_paper;

vec4 style(vec2 p) {
    vec2 q = turn(p, u_angle) / u_size;
    vec2 middle = floor(q) + 0.5;
    vec2 f = q - middle;
    // Lines follow the photo along their length; dots and squares take one tone each.
    vec2 from = u_shape == 2 ? vec2(q.x, middle.y) : middle;
    float dark = min(1.15 * (1.0 - luma(pic(turn(from * u_size, -u_angle), u_size))), 1.0);
    float d;
    if (u_shape == 0) d = max(abs(f.x), abs(f.y)) - 0.5 * sqrt(dark);
    else if (u_shape == 1) d = length(f) - 0.7071 * sqrt(dark);
    else d = abs(f.y) - 0.5 * dark;
    return vec4(mix(u_paper, u_ink, inside(d * u_size) * smoothstep(0.0, 0.02, dark)), 1.0);
}
