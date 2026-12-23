#version 310 es
// Backdrop, one mark per cell, and the blend between them. Every pixel is worked out from its own position
// in the whole picture (uOffset + gl_FragCoord), so a picture drawn in tiles equals one drawn in one go.
precision highp float;
precision highp int;
uniform highp sampler2D uBackdrop;
uniform highp usampler2D uInfo;      // shape, scale, glyph layer
uniform highp sampler2D uColor;
uniform mediump sampler2DArray uGlyphs;
uniform vec2 uOutSize;
uniform vec2 uOffset;
uniform ivec2 uGrid;
uniform float uBackdropLod;
uniform float uBackdropOpacity;      // of the image over black
uniform int uBackdropKind;           // 0 image, 1 black, 2 none
uniform int uBlend;
uniform float uOpacity;
uniform bool uDotGrid;
out vec4 color;                      // premultiplied

// The order of Shape in Marks.kt.
const uint GLYPH = 1u;
const uint SQUARE = 2u;
const uint DOT = 3u;
const uint CROSS = 4u;
const uint DIAMOND = 5u;
const uint HLINE = 6u;
const uint DIAGONAL = 7u;

float box(vec2 p, vec2 halfSize) {
    vec2 d = abs(p) - halfSize;
    return max(d.x, d.y);
}

// How much of this pixel the shape covers. p is in pixels from the cell's centre, size is 0..1.
float shapeCover(uint shape, vec2 p, vec2 cellSize, float size) {
    vec2 halfCell = 0.5 * cellSize;
    float r = min(halfCell.x, halfCell.y) * size;
    float d = 1.0;               // distance outside the edge, in pixels
    if (shape == SQUARE || shape == HLINE) {
        if (size >= 1.0) return 1.0;   // neighbours touch: no soft edge, or a seam would show
        d = shape == SQUARE ? box(p, halfCell * size) : abs(p.y) - halfCell.y * size;
    } else if (shape == DOT) {
        d = length(p) - r;
    } else if (shape == CROSS) {
        d = min(box(p, vec2(r, 0.3 * r)), box(p, vec2(0.3 * r, r)));
    } else if (shape == DIAMOND) {
        d = (abs(p.x) + abs(p.y) - r) * 0.70710678;
    } else if (shape == DIAGONAL) {
        d = (abs(p.x + p.y) - r) * 0.70710678;
    }
    return clamp(0.5 - d, 0.0, 1.0);
}

vec3 blend(vec3 below, vec3 mark) {
    if (uBlend == 1) return mix(2.0 * below * mark, 1.0 - 2.0 * (1.0 - below) * (1.0 - mark), step(0.5, below));
    if (uBlend == 2) return mix(min(vec3(1.0), below / max(1.0 - mark, 1e-4)), vec3(0.0), equal(below, vec3(0.0)));
    if (uBlend == 3) return below + mark - below * mark;
    if (uBlend == 4) return min(vec3(1.0), below + mark);
    return mark;
}

void main() {
    vec2 at = gl_FragCoord.xy + uOffset;
    vec3 below = vec3(0.0);
    if (uBackdropKind == 0) below = textureLod(uBackdrop, at / uOutSize, uBackdropLod).rgb * uBackdropOpacity;
    float belowAlpha = uBackdropKind == 2 ? 0.0 : 1.0;

    vec2 cellSize = uOutSize / vec2(uGrid);
    vec2 position = at / cellSize;
    ivec2 cell = min(ivec2(position), uGrid - 1);
    vec2 inCell = position - vec2(cell);

    uvec4 info = texelFetch(uInfo, cell, 0);
    float cover = 0.0;
    if (info.r == GLYPH) cover = textureLod(uGlyphs, vec3(inCell, float(info.b)), 0.0).r;
    else if (info.r != 0u) cover = shapeCover(info.r, (inCell - 0.5) * cellSize, cellSize, float(info.g) / 255.0);

    float a = cover * uOpacity;
    vec3 mark = texelFetch(uColor, cell, 0).rgb;
    vec3 mixed = belowAlpha > 0.0 ? blend(below, mark) : mark;
    vec3 rgb = below * (1.0 - a) + mixed * a;
    float alpha = a + belowAlpha * (1.0 - a);

    if (uDotGrid) {
        vec2 toCorner = (inCell - round(inCell)) * cellSize;
        float radius = max(0.06 * min(cellSize.x, cellSize.y), 0.5);
        float dot = 0.5 * clamp(radius + 0.5 - length(toCorner), 0.0, 1.0);
        rgb = rgb * (1.0 - dot) + vec3(dot);
        alpha = dot + alpha * (1.0 - dot);
    }
    color = vec4(rgb, alpha);
}
