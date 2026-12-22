uniform float u_amount;
uniform float u_size;
uniform float u_colour;

vec4 style(vec2 p) {
    vec2 cell = floor(p / u_size);
    vec3 each = vec3(rnd(cell, 1), rnd(cell, 2), rnd(cell, 3)) - 0.5;
    return vec4(pic(p, 0.0) + mix(vec3(each.r), each, u_colour / 100.0) * u_amount / 100.0, 1.0);
}
