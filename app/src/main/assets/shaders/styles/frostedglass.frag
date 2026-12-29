uniform float u_scatter;
uniform float u_size;
uniform float u_softness;

vec4 style(vec2 p) {
    // Tiny grains, each bending the light its own way.
    vec2 grain = floor(p / u_size * 1.5);
    vec2 away = (vec2(rnd(grain, 1), rnd(grain, 2)) - 0.5) * 2.0 * u_scatter;
    vec3 c = soft(p + away, u_softness);
    // The matt surface scatters a little light over the darks.
    c = 0.07 + 0.92 * c;
    return vec4(c + (rnd(grain, 3) - 0.5) * 0.14 * min(u_scatter / 12.0, 1.5), 1.0);
}
