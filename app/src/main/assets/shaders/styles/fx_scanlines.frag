uniform float u_intensity;
uniform float u_spacing;
uniform float u_thickness;
uniform vec3 u_colour;

vec4 style(vec2 p) {
    float whole = u_spacing + u_thickness;
    float line = inside(abs(fract(p.y / whole) - 0.5) * whole - 0.5 * u_thickness);
    return vec4(mix(pic(p, 0.0), u_colour, line * u_intensity / 100.0), 1.0);
}
