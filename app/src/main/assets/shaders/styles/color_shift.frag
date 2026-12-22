uniform float u_saturation;
uniform float u_vibrance;
uniform float u_hue;

vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0);
    // Vibrance leaves strong colours alone.
    float wide = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    c = mix(vec3(luma(c)), c, u_saturation / 100.0 * (1.0 + u_vibrance / 100.0 * (1.0 - wide)));
    // Turn around the grey axis.
    float a = radians(u_hue);
    vec3 axis = vec3(0.57735027);
    c = c * cos(a) + cross(axis, c) * sin(a) + axis * dot(axis, c) * (1.0 - cos(a));
    return vec4(c, 1.0);
}
