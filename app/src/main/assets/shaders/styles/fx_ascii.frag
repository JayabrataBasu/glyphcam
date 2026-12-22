uniform int u_ramp;                  // 0 classic, 1 digits, 2 simple
uniform float u_size;
uniform int u_colour;                // 0 from the picture, 1 white
uniform int u_invert;

// Our own characters of 5 x 5 points, one bit each, from empty to dense.
const int CLASSIC[10] = int[10](0, 4194304, 131200, 14336, 145536, 459200, 27070835, 14743470, 11512810, 22511061);
const int DIGITS[10] = int[10](0, 14815428, 2167071, 15767815, 8682793, 15997199, 15235630, 15252526, 15252014, 16268351);
const int SIMPLE[10] = int[10](0, 4194304, 131200, 14336, 145536, 459200, 206016, 15255086, 14743470, 11512810);

vec4 style(vec2 p) {
    vec2 cell = floor(p / u_size);
    vec3 c = pic((cell + 0.5) * u_size, u_size);
    float l = luma(c);
    if (u_invert == 1) l = 1.0 - l;
    int i = int(min(l * 10.0, 9.0));
    int bits = u_ramp == 0 ? CLASSIC[i] : u_ramp == 1 ? DIGITS[i] : SIMPLE[i];
    // One empty point around each character. Averaged over the pixel, as a point can be smaller than one.
    float ink = 0.0;
    for (int k = 0; k < 16; k++) {
        vec2 q = p + (vec2(k % 4, k / 4) - 1.5) / 4.0 / uUnit;
        ivec2 at = ivec2(clamp(floor((q / u_size - cell) * 6.0), 0.0, 5.0));
        if (at.x < 5 && at.y < 5 && ((bits >> (at.y * 5 + at.x)) & 1) == 1) ink += 1.0 / 16.0;
    }
    vec3 tint = u_colour == 1 ? vec3(1.0) : c / max(max(c.r, max(c.g, c.b)), 0.05);
    return vec4(ink * tint, 1.0);
}
