uniform float u_amount;
uniform float u_wavelength;

float fold(float t) { return sin(2.0 * PI * t); }

vec4 style(vec2 p) {
    vec2 q = p / (u_wavelength * 2.0);
    return vec4(movedPic(p + u_amount / 100.0 * u_wavelength * 0.6 * vec2(fold(q.y), fold(q.x))), 1.0);
}
