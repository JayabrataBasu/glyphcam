uniform int u_type;                  // 0 zoom, 1 spin
uniform float u_amount;
uniform float u_x;
uniform float u_y;

vec4 style(vec2 p) {
    vec2 middle = vec2(u_x, u_y) / 100.0 * uSize, d = p - middle;
    float reach = u_amount / 100.0 * (u_type == 0 ? 0.9 : 0.8);
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 40; i++) {
        float t = (float(i) + 0.5) / 40.0 - 0.5;
        sum += pic(middle + (u_type == 0 ? d * (1.0 + t * reach) : turn(d, degrees(t * reach))), length(d) * reach / 40.0);
    }
    return vec4(sum / 40.0, 1.0);
}
