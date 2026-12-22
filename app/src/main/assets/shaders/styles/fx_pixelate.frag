uniform float u_size;

vec4 style(vec2 p) {
    vec2 middle = (floor(p / u_size) + 0.5) * u_size;
    seen = alphaAt(middle, u_size);
    return vec4(pic(middle, u_size), 1.0);
}
