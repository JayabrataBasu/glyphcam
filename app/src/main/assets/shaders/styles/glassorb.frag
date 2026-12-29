uniform float u_radius;
uniform float u_refraction;
uniform float u_rim;
uniform float u_dispersion;
uniform float u_background;
uniform float u_x;
uniform float u_y;

vec4 style(vec2 p) {
    float reach = u_radius / 100.0 * min(uSize.x, uSize.y);
    vec2 middle = vec2(u_x, u_y) / 100.0 * uSize, d = (p - middle) / reach;
    float r = length(d);
    vec3 behind = soft(p, 0.25 * u_background) * (1.0 - 0.004 * u_background);
    if (r > 1.05) return vec4(behind, 1.0);
    // A solid ball: the middle stays, and ever more is squeezed in towards the rim.
    float z = sqrt(max(1.0 - r * r, 0.0));
    float bend = mix(1.0, 0.95 + 1.1 * r * r * r / (0.25 + z), u_refraction / 100.0);
    vec2 from = middle + d * reach * bend;
    from = uSize - abs(mod(from, 2.0 * uSize) - uSize);
    vec3 c = spectrum(from, d * r * r * r * 0.5 * u_dispersion);
    c = (c - 0.45) * (1.0 + 0.5 * u_refraction / 100.0) + 0.5;
    // Rim light, darkening before it, and the reflection of a window.
    float rim = pow(clamp(r, 0.0, 1.0), 9.0);
    c *= 1.0 - 0.2 * smoothstep(0.65, 0.95, r);
    c += rim * u_rim / 100.0 * (0.35 + 0.65 * max(dot(d, vec2(-0.6, -0.8)), 0.0) + 0.35 * max(dot(d, vec2(0.6, 0.8)), 0.0));
    vec2 w = turn(d - vec2(-0.36, -0.46), 38.0) / vec2(0.30, 0.13);
    c += 0.75 * u_rim / 100.0 * (1.0 - smoothstep(0.2, 1.0, length(w)));
    return vec4(mix(behind, clamp(c, 0.0, 1.0), inside((r - 1.0) * reach)), 1.0);
}
