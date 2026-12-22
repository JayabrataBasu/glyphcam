#version 310 es
// Shared by every whole-picture style; the style's own file follows and defines `vec4 style(vec2 p)`.
// Positions and sizes are in units of a 1080-wide picture, so preview, export and export tiles agree.
precision highp float;
precision highp int;
uniform highp sampler2D uPhoto;
uniform vec2 uOffset;
uniform float uUnit;                 // output pixels per unit
uniform vec2 uSize;                  // of the whole picture, in units
uniform float uTexels;               // photo pixels per unit
uniform int uSeed;
uniform int uKind;                   // which of the styles that share a shader this is
uniform bool uKeepAlpha;             // the picture may be see-through: true for effects, false for styles
uniform float u_strength;
uniform int u_frameBlend;
uniform float u_brightness;
uniform float u_contrast;
out vec4 color;

const float PI = 3.14159265;

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

// Repeatable random number in 0..1 for a whole-numbered place. `use` keeps different uses apart.
float rnd(vec2 place, int use) {
    uvec3 v = uvec3(ivec3(ivec2(floor(place)), use * 131 + uSeed)) * 1664525u + 1013904223u;
    v.x += v.y * v.z; v.y += v.z * v.x; v.z += v.x * v.y;
    v ^= v >> 16u;
    v.x += v.y * v.z; v.y += v.z * v.x; v.z += v.x * v.y;
    return float(v.x >> 8u) / 16777216.0;
}

// Smooth random hills, 0..1, one unit apart.
float hills(vec2 p, int use) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(rnd(i, use), rnd(i + vec2(1, 0), use), f.x), mix(rnd(i + vec2(0, 1), use), rnd(i + vec2(1, 1), use), f.x), f.y);
}

// Rough hills: each layer half as large and half as high as the one before.
float rough(vec2 p, int use) {
    float sum = 0.0, high = 0.5333;
    for (int i = 0; i < 4; i++) {
        sum += high * hills(p, use + i);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p;
        high *= 0.5;
    }
    return sum;
}

vec2 turn(vec2 p, float degrees) {
    float a = radians(degrees);
    return vec2(cos(a) * p.x + sin(a) * p.y, -sin(a) * p.x + cos(a) * p.y);
}

vec3 toned(vec3 c) { return clamp((c - 0.5) * (1.0 + u_contrast / 100.0) + 0.5 + u_brightness / 200.0, 0.0, 1.0); }

// The photo at p, averaged over about `wide` units, before and after Brightness and Contrast.
vec3 photoAt(vec2 p, float wide) {
    return textureLod(uPhoto, p / uSize, log2(max(max(wide, 1.0 / uUnit) * uTexels, 1.0))).rgb;
}
vec3 pic(vec2 p, float wide) { return toned(photoAt(p, wide)); }

// Effects on see-through pictures: how much there is at p, and what an effect leaves of it (below 0: as it was).
float seen = -1.0;
float alphaAt(vec2 p, float wide) {
    return uKeepAlpha ? textureLod(uPhoto, p / uSize, log2(max(max(wide, 1.0 / uUnit) * uTexels, 1.0))).a : 1.0;
}
float softAlpha(vec2 p, float radius) {
    if (!uKeepAlpha || radius <= 0.0) return alphaAt(p, 0.0);
    float sum = 0.0, all = 0.0;
    for (int i = 0; i < 16; i++) {
        float r = sqrt((float(i) + 0.5) / 16.0), a = float(i) * 2.39996323, w = 1.2 - r * r;
        sum += w * alphaAt(p + radius * r * vec2(cos(a), sin(a)), radius * 0.5);
        all += w;
    }
    return sum / all;
}
// Light spreads past the edge of what gives it.
float lightAlpha(vec2 p, vec3 c) { return max(alphaAt(p, 0.0), min(max(c.r, max(c.g, c.b)), 1.0)); }

// A round, smooth blur: small averages spread over a disc.
vec3 soft(vec2 p, float radius) {
    if (radius <= 0.0) return pic(p, 0.0);
    vec3 sum = vec3(0.0);
    float all = 0.0;
    for (int i = 0; i < 16; i++) {
        float r = sqrt((float(i) + 0.5) / 16.0);
        float a = float(i) * 2.39996323;
        float w = 1.2 - r * r;
        sum += w * pic(p + radius * r * vec2(cos(a), sin(a)), radius * 0.5);
        all += w;
    }
    return sum / all;
}

// How strongly brightness and colour change at p, compared over `reach` units.
float edge(vec2 p, float reach) {
    vec3 x = pic(p + vec2(reach, 0), reach) - pic(p - vec2(reach, 0), reach);
    vec3 y = pic(p + vec2(0, reach), reach) - pic(p - vec2(0, reach), reach);
    return sqrt(dot(x, x) + dot(y, y)) / 1.7320508;
}

// The photo at a place that was moved there from p: averaged over as much as the move squeezed together.
vec3 movedPic(vec2 from) {
    float wide = max(length(dFdx(from)), length(dFdy(from)));
    seen = alphaAt(from, min(wide, 12.0));
    return pic(from, min(wide, 12.0));
}

// The irregular cell around q, for cells one unit apart: its point, its number, and how far q is from the nearest border.
struct Cell { vec2 at; vec2 id; float edge; };
vec2 cellPoint(vec2 id, float jitter, int use) { return id + 0.5 + jitter * (vec2(rnd(id, use), rnd(id, use + 1)) - 0.5); }
Cell cellAt(vec2 q, float jitter, int use) {
    vec2 home = floor(q);
    Cell c = Cell(vec2(0.0), vec2(0.0), 1e9);
    float near = 1e9;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 id = home + vec2(x, y), s = cellPoint(id, jitter, use);
        float d = distance(s, q);
        if (d < near) { near = d; c.at = s; c.id = id; }
    }
    for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
        if (x == 0 && y == 0) continue;
        vec2 s = cellPoint(c.id + vec2(x, y), jitter, use);
        c.edge = min(c.edge, dot(0.5 * (s + c.at) - q, normalize(s - c.at)));
    }
    return c;
}

// The photo split into a small rainbow along `way`: seven steps from red to blue.
vec3 spectrum(vec2 p, vec2 way) {
    vec3 c = vec3(0.0), all = vec3(0.0);
    for (int i = 0; i < 7; i++) {
        float t = float(i) / 6.0;
        vec3 w = max(vec3(1.0 - 2.2 * t, 1.0 - 2.6 * abs(t - 0.5), 2.2 * t - 1.2), 0.0);
        c += w * pic(p + way * (t - 0.5) * 2.0, length(way) / 3.0);
        all += w;
    }
    return c / all;
}

// 1 inside, 0 outside; d is the distance outside an edge in units, softened over one output pixel.
float inside(float d) { return clamp(0.5 - d * uUnit, 0.0, 1.0); }

vec4 style(vec2 p);

float dodge(float a, float b) { return a <= 0.0 ? 0.0 : min(1.0, a / max(1.0 - b, 1e-4)); }
float burn(float a, float b) { return a >= 1.0 ? 1.0 : 1.0 - min(1.0, (1.0 - a) / max(b, 1e-4)); }

// Moves a colour to brightness l and back into range without changing its hue.
vec3 withLuma(vec3 c, float l) {
    c += l - luma(c);
    float low = min(c.r, min(c.g, c.b)), high = max(c.r, max(c.g, c.b));
    if (low < 0.0) c = l + (c - l) * l / max(l - low, 1e-4);
    if (high > 1.0) c = l + (c - l) * (1.0 - l) / max(high - l, 1e-4);
    return clamp(c, 0.0, 1.0);
}

vec3 blended(vec3 a, vec3 b) {
    vec3 multiply = a * b, screen = a + b - a * b;
    if (u_frameBlend == 1) return multiply;
    if (u_frameBlend == 2) return screen;
    if (u_frameBlend == 3) return mix(2.0 * multiply, 2.0 * screen - 1.0, step(0.5, a));
    if (u_frameBlend == 4) return mix(2.0 * multiply + a * a * (1.0 - 2.0 * b), 2.0 * a * (1.0 - b) + sqrt(a) * (2.0 * b - 1.0), step(0.5, b));
    if (u_frameBlend == 5) return mix(2.0 * multiply, 2.0 * screen - 1.0, step(0.5, b));
    if (u_frameBlend == 6) return min(a, b);
    if (u_frameBlend == 7) return max(a, b);
    if (u_frameBlend == 8) return vec3(dodge(a.r, b.r), dodge(a.g, b.g), dodge(a.b, b.b));
    if (u_frameBlend == 9) return vec3(burn(a.r, b.r), burn(a.g, b.g), burn(a.b, b.b));
    if (u_frameBlend == 10) return abs(a - b);
    if (u_frameBlend == 11) return a + b - 2.0 * multiply;
    if (u_frameBlend == 12) return withLuma(b, luma(a));
    if (u_frameBlend == 13) return withLuma(a, luma(b));
    return b;
}

void main() {
    vec2 p = (gl_FragCoord.xy + uOffset) / uUnit;
    vec3 photo = photoAt(p, 0.0);
    vec4 drawn = style(p);
    color = vec4(mix(photo, blended(photo, clamp(drawn.rgb, 0.0, 1.0)), u_strength / 100.0 * drawn.a), 1.0);
    if (uKeepAlpha) {
        // Colours are already multiplied by their alpha, so they can never be larger.
        float a = seen < 0.0 ? alphaAt(p, 0.0) : seen;
        color = vec4(min(color.rgb, a), a);
    }
}

