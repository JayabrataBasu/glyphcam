uniform vec3 u_shadow;
uniform vec3 u_highlight;
uniform float u_balance;

vec4 style(vec2 p) {
    float t = pow(luma(pic(p, 0.0)), exp2(-u_balance / 50.0));
    return vec4(mix(u_shadow, u_highlight, smoothstep(0.05, 0.95, t)), 1.0);
}
