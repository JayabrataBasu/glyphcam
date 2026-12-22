uniform float u_depth;
uniform float u_reach;
uniform float u_angle;
uniform vec3 u_metal;
uniform float u_keep;

vec4 style(vec2 p) {
    vec2 way = u_reach * vec2(cos(radians(u_angle)), sin(radians(u_angle)));
    float rise = luma(pic(p + way, u_reach)) - luma(pic(p - way, u_reach));
    rise += 0.5 * (luma(pic(p + 2.5 * way, 2.5 * u_reach)) - luma(pic(p - 2.5 * way, 2.5 * u_reach)));
    float light = -rise * 5.0 * u_depth / 100.0;
    vec3 c = light > 0.0 ? mix(u_metal, vec3(1.0), 1.0 - exp(-1.6 * light)) : u_metal * exp(2.2 * light);
    vec3 own = pic(p, 0.0) * (1.0 + clamp(light, -0.8, 1.0));
    return vec4(mix(c, own, u_keep / 100.0), 1.0);
}
