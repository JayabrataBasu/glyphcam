uniform float u_curvature;

vec4 style(vec2 p) {
    vec2 q = p / uSize * 2.0 - 1.0;
    float bend = 0.32 * u_curvature / 100.0;
    q *= 1.0 + bend * q.yx * q.yx;
    vec2 past = (abs(q) - 1.0) * 0.5 * uSize;      // beyond the glass it is black
    vec3 c = movedPic((q * 0.5 + 0.5) * uSize);
    float glass = inside(max(past.x, past.y));
    seen = mix(1.0, seen, glass);
    return vec4(c * glass, 1.0);
}
