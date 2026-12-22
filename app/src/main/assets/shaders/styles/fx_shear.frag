uniform float u_amount;
uniform float u_period;

vec4 style(vec2 p) {
    float bend = sin(p.y / u_period * PI) * u_amount / 100.0 * u_period * 0.5;
    return vec4(movedPic(vec2(p.x + bend, p.y)), 1.0);
}
