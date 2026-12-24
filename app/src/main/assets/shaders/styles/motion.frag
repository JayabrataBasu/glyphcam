// A finished style in motion. The same sums as Motion.kt, in blocks of 12 units instead of cells.
uniform highp sampler2D uMade;       // the finished style
uniform int u_type;                  // 0 signature, 1 shimmer
uniform int u_preset;
uniform float u_intensity;
uniform int u_direction;
uniform float u_glint;
uniform float u_randomness;
uniform float u_phase;               // 0..10000

const float BAND = 0.18, ROOM = 0.33, SOFT = 0.08;

float along(int way, vec2 a) {
    if (way == 0) return a.x;
    if (way == 1) return 1.0 - a.x;
    if (way == 2) return a.y;
    if (way == 3) return 1.0 - a.y;
    if (way == 4) return (a.x + a.y) / 2.0;
    if (way == 5) return (1.0 - a.x + a.y) / 2.0;
    if (way == 6) return (a.x + 1.0 - a.y) / 2.0;
    return (2.0 - a.x - a.y) / 2.0;
}

float wave(float turns) { return cos(2.0 * PI * turns); }
float passed(float front, float place) { return smoothstep(0.0, SOFT, front * (1.0 + SOFT) - place); }

vec4 style(vec2 p) {
    vec2 at = p / uSize;
    vec3 c = textureLod(uMade, at, 0.0).rgb;
    float t = u_phase / 10000.0, random = u_randomness / 100.0;
    float r = rnd(p / 12.0, 90), off = (r - 0.5) * random;
    if (u_type == 1) {
        float light = u_direction == 8 ? pow(max(wave(t + r * random), 0.0), 24.0)
            : pow(max(1.0 - abs(along(u_direction, at) + 0.3 * off - (t * (1.0 + 2.0 * ROOM) - ROOM)) / BAND, 0.0), 2.0);
        return vec4(mix(c, vec3(1.0), 0.7 * light * u_glint / 100.0), 1.0);
    }
    float there;
    if (u_preset == 0) there = 0.5 + 0.5 * wave(t - 1.2 * at.x - 0.6 * at.y + 0.5 * off);
    else if (u_preset == 1) there = 0.5 + 0.5 * wave(t + 2.0 * length((p - 0.5 * uSize) / length(0.5 * uSize)) + 0.5 * off);
    else if (u_preset == 2) there = 0.5 + 0.5 * wave(t + 0.5 * off);
    else {
        int way = u_preset == 8 ? 6 : u_preset - 3;
        float place = (along(way, at) + 0.35 * random * r) / (1.0 + 0.35 * random);
        there = passed(t / 0.45, place) * (1.0 - passed((t - 0.55) / 0.45, place));
    }
    return vec4(c, 1.0 - u_intensity / 100.0 * (1.0 - there));
}
