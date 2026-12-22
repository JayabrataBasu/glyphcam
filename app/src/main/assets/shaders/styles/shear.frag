uniform float u_amount;
uniform float u_period;
uniform int u_axis;                  // 0 rows slide sideways, 1 columns slide up and down

vec4 style(vec2 p) {
    float along = u_axis == 0 ? p.y : p.x;
    float bend = sin(along / u_period * PI) * u_amount / 100.0 * u_period * 0.5;
    return vec4(movedPic(u_axis == 0 ? vec2(p.x + bend, p.y) : vec2(p.x, p.y + bend)), 1.0);
}
