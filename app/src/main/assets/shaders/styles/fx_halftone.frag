uniform float u_size;
uniform int u_shape;                 // 0 dots, 1 lines, 2 squares
uniform int u_colour;                // 0 from the picture, 1 one colour

vec4 style(vec2 p) {
    vec2 q = turn(p, 45.0) / u_size;
    vec2 middle = floor(q) + 0.5;
    vec2 f = q - middle;
    vec3 c = pic(turn((u_shape == 1 ? vec2(q.x, middle.y) : middle) * u_size, -45.0), u_size);
    float light = luma(c);
    float d = u_shape == 0 ? length(f) - 0.7071 * sqrt(light) : u_shape == 1 ? abs(f.y) - 0.5 * light : max(abs(f.x), abs(f.y)) - 0.5 * sqrt(light);
    vec3 ink = u_colour == 1 ? vec3(1.0) : c / max(max(c.r, max(c.g, c.b)), 0.02);
    return vec4(ink * inside(d * u_size) * smoothstep(0.0, 0.02, light), 1.0);
}
