uniform float u_p0;
uniform float u_p25;
uniform float u_p50;
uniform float u_p75;
uniform float u_p100;
uniform float u_p0R;
uniform float u_p25R;
uniform float u_p50R;
uniform float u_p75R;
uniform float u_p100R;
uniform float u_p0G;
uniform float u_p25G;
uniform float u_p50G;
uniform float u_p75G;
uniform float u_p100G;
uniform float u_p0B;
uniform float u_p25B;
uniform float u_p50B;
uniform float u_p75B;
uniform float u_p100B;

// A smooth line through five points that never swings past them (Fritsch and Carlson's monotone cubic).
float slopeAt(float before, float after) { return before * after <= 0.0 ? 0.0 : 2.0 * before * after / (before + after); }

float curve(float v, float a, float b, float c, float d, float e) {
    float y[5] = float[5](a, b, c, d, e);
    float at = clamp(v, 0.0, 1.0) * 4.0;
    int i = int(min(at, 3.0));
    float t = at - float(i);
    float here = y[i + 1] - y[i];
    float s0 = i == 0 ? here : slopeAt(y[i] - y[i - 1], here);
    float s1 = i == 3 ? here : slopeAt(here, y[i + 2] - y[i + 1]);
    float t2 = t * t, t3 = t2 * t;
    return ((2.0 * t3 - 3.0 * t2 + 1.0) * y[i] + (t3 - 2.0 * t2 + t) * s0 + (3.0 * t2 - 2.0 * t3) * y[i + 1] + (t3 - t2) * s1) / 100.0;
}

vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0);
    c.r = curve(c.r, u_p0R, u_p25R, u_p50R, u_p75R, u_p100R);
    c.g = curve(c.g, u_p0G, u_p25G, u_p50G, u_p75G, u_p100G);
    c.b = curve(c.b, u_p0B, u_p25B, u_p50B, u_p75B, u_p100B);
    for (int i = 0; i < 3; i++) c[i] = curve(c[i], u_p0, u_p25, u_p50, u_p75, u_p100);
    return vec4(c, 1.0);
}
