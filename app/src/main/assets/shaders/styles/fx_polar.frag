uniform int u_mode;                  // 0 to polar, 1 from polar
uniform float u_rotation;

vec4 style(vec2 p) {
    vec2 q = p / uSize;
    vec2 from;
    if (u_mode == 0) {
        vec2 d = (q - 0.5) * 2.0;
        float around = atan(d.x, -d.y) / (2.0 * PI) + u_rotation / 100.0;
        from = vec2(fract(around), 1.0 - abs(1.0 - mod(length(d), 2.0)));
        // Where the turn starts again the neighbouring pixels are far apart in the photo; do not average across.
        seen = alphaAt(from * uSize, 1.0);
        return vec4(pic(from * uSize, 1.0), 1.0);
    }
    float a = (q.x + u_rotation / 100.0) * 2.0 * PI;
    from = 0.5 + 0.5 * q.y * vec2(sin(a), -cos(a));
    return vec4(movedPic(from * uSize), 1.0);
}
