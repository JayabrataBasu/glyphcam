uniform float u_offset;
uniform float u_copies;

vec4 style(vec2 p) {
    vec3 sum = vec3(0.0);
    float there = 0.0;
    for (int i = 0; i < int(u_copies); i++) {
        float a = (float(i) + 0.5) * 2.0 * PI / u_copies;
        vec2 at = p + u_offset * vec2(cos(a), sin(a));
        sum += pic(at, 0.0);
        there += alphaAt(at, 0.0);
    }
    seen = there / u_copies;
    return vec4(sum / u_copies, 1.0);
}
