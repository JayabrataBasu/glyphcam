uniform int u_mask;                  // 0 dots, 1 stripes, 2 shadow mask, 3 none
uniform float u_size;
uniform float u_curvature;
uniform float u_scanline;
uniform float u_glow;
uniform float u_vignette;

// One coloured point: its channel's light, where it is on the glass.
vec3 phosphors(vec2 p) {
    if (u_mask == 3) return pic(p, 0.0);
    vec2 q = p / u_size;
    float column = floor(q.x);
    int channel = int(mod(column, 3.0));
    q.y += u_mask == 1 ? 0.0 : 0.5 * mod(column, 2.0);
    vec2 middle = vec2(column + 0.5, floor(q.y) + 0.5), f = q - middle;
    vec2 at = vec2(middle.x, middle.y - (u_mask == 1 ? 0.0 : 0.5 * mod(column, 2.0))) * u_size;
    vec3 there = pic(u_mask == 1 ? vec2(at.x, p.y) : at, 2.0 * u_size);
    float value = there[channel];
    float shape = u_mask == 0 ? inside((length(f) - 0.45 * clamp(sqrt(value), 0.3, 1.0)) * u_size)
        : u_mask == 1 ? inside((abs(f.x) - 0.38) * u_size) : inside((max(abs(f.x) - 0.36, abs(f.y) - 0.42)) * u_size);
    vec3 c = vec3(0.12);
    c[channel] = 1.0;
    // The brightest points turn white.
    c = mix(c, vec3(1.0), 0.7 * smoothstep(0.75, 1.0, min(there.r, min(there.g, there.b))));
    return max(c * shape * min(pow(value, 0.8) * 2.2 + 0.1, 1.0), 0.16 * vec3(luma(pic(p, 0.0))));
}

vec4 style(vec2 p) {
    vec2 q = p / uSize * 2.0 - 1.0;
    q *= 1.0 + 0.32 * u_curvature / 100.0 * q.yx * q.yx;
    vec2 past = (abs(q) - 1.0) * 0.5 * uSize, at = (q * 0.5 + 0.5) * uSize;
    vec3 c = phosphors(at);
    vec3 halo = soft(at, 16.0) * 0.9 * u_glow / 100.0;
    c = c + halo - c * halo;
    float rows = u_mask == 3 ? 6.0 : u_size * 1.5;
    c *= 1.0 - u_scanline / 100.0 * (0.5 + 0.5 * cos(2.0 * PI * at.y / rows)) * 0.8;
    c *= 1.0 - u_vignette / 100.0 * smoothstep(0.5, 1.5, length(q));
    return vec4(c * inside(max(past.x, past.y)), 1.0);
}
