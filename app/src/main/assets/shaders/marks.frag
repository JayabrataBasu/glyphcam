#version 310 es
// Backdrop, one mark per cell, and the blend between them. Every pixel is worked out from its own position
// in the whole picture (uOffset + gl_FragCoord), so a picture drawn in tiles equals one drawn in one go.
precision highp float;
precision highp int;
uniform highp sampler2D uBackdrop;
uniform highp usampler2D uInfo;      // shape, scale, glyph layer, has a glyph
uniform highp sampler2D uColor;
uniform highp sampler2D uInk;        // colour of the character on a key
uniform mediump sampler2DArray uGlyphs;
uniform vec2 uOutSize;
uniform vec2 uOffset;
uniform ivec2 uGrid;
uniform float uBackdropLod;
uniform float uBackdropOpacity;      // of the image over black
uniform int uBackdropKind;           // 0 image, 1 plain, 2 none
uniform vec3 uBackground;            // colour of the plain backdrop
uniform bool uGridLines;
uniform float uKeyGap;
uniform float uBevel;
uniform int uBlend;
uniform float uOpacity;
uniform bool uDotGrid;
uniform int uLayout;                 // 0 rectangles, 1 honeycomb, 2 honeycomb turned a quarter
uniform vec2 uPitch;                 // between neighbours in a row and between rows of a honeycomb, in pixels
uniform float uAcross;               // width of a hexagon across its flat sides, in pixels
uniform int uReach;                  // marks that reach into other cells: 1 lamps, 2 cubes
uniform int uLamp;                   // 0 round, 1 square, 2 colour stripes, 3 bulb
uniform float uGlow;
uniform float uUnlit;
uniform vec3 uFaces;                 // brightness of the top, left and right face
uniform float uOutline;
out vec4 color;                      // premultiplied

// The order of Shape in Marks.kt.
const uint GLYPH = 1u;
const uint SQUARE = 2u;
const uint DOT = 3u;
const uint CROSS = 4u;
const uint DIAMOND = 5u;
const uint HLINE = 6u;
const uint DIAGONAL = 7u;
const uint CHECKER = 8u;
const uint KEY = 9u;
const uint TILE = 10u;
const uint STUD = 11u;
const uint MIRROR = 12u;
const uint HEX = 13u;
const uint HEXDOT = 14u;
const uint VLINE = 17u;              // 15 and 16 are lamps and cubes, drawn on their own
const uint CROSSED = 18u;

const float TIP = 0.57735027;        // middle to corner of a hexagon that is 1 across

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
        // Thin arms that reach the neighbours when full.
        d = min(box(p, vec2(halfCell.x * size, 0.2 * r)), box(p, vec2(0.2 * r, halfCell.y * size)));
    } else if (shape == DIAMOND) {
        d = (abs(p.x) + abs(p.y) - r) * 0.70710678;
    } else if (shape == CHECKER) {
        // Four by four squares; the two colours are the mark and what is behind it.
        vec2 square = floor((p / max(r, 1e-3) + 1.0) * 2.0);
        if (mod(square.x + square.y, 2.0) > 0.5) return 0.0;
        d = box(p, vec2(r));
    } else if (shape == DIAGONAL) {
        d = max(abs(p.x + p.y) * 0.70710678 - 0.2 * r, max(abs(p.x), abs(p.y)) - r);
    } else if (shape == CROSSED) {
        d = max(min(abs(p.x + p.y), abs(p.x - p.y)) * 0.70710678 - 0.2 * r, max(abs(p.x), abs(p.y)) - r);
    } else if (shape == VLINE) {
        d = abs(p.x) - 0.6 * halfCell.x * size;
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

// A rounded key lit from above, with its character. Returns colour and coverage.
vec4 drawKey(ivec2 cell, uvec4 info, vec2 inCell, vec2 cellSize, vec3 keyColor) {
    vec2 p = (inCell - 0.5) * cellSize;
    vec2 halfKey = 0.5 * cellSize * (1.0 - uKeyGap);
    float small = min(halfKey.x, halfKey.y);
    float corner = 0.25 * small;
    vec2 q = abs(p) - halfKey + corner;
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - corner;

    float rim = clamp(1.0 + d / (0.3 * small), 0.0, 1.0);          // 0 on the flat top, 1 at the edge
    float light = -p.y / halfKey.y * rim * uBevel * 0.6;
    vec3 rgb = light > 0.0 ? mix(keyColor, vec3(1.0), light) : keyColor * (1.0 + light);

    if (info.a != 0u) {
        vec2 onKey = p / (halfKey * 1.4) + 0.5;                    // the character fills 70 % of the key
        if (all(greaterThanEqual(onKey, vec2(0.0))) && all(lessThanEqual(onKey, vec2(1.0))))
            rgb = mix(rgb, texelFetch(uInk, cell, 0).rgb, textureLod(uGlyphs, vec3(onKey, float(info.b)), 0.0).r);
    }
    return vec4(rgb, clamp(0.5 - d, 0.0, 1.0));
}

// Light above 0 mixes in white, below 0 darkens.
vec3 lit(vec3 rgb, float light) {
    return light > 0.0 ? mix(rgb, vec3(1.0), min(light, 1.0)) : rgb * max(1.0 + light, 0.0);
}

// Mosaic, bricks and mirrors, lit from the upper left. p is in pixels from the middle of the cell.
vec4 drawTile(uint shape, ivec2 cell, vec2 p, vec2 cellSize, vec3 rgb) {
    float small = min(cellSize.x, cellSize.y);
    float joint = shape == STUD ? 0.0 : 0.045 * small;
    float d = box(p, 0.5 * cellSize - joint);
    float cover = shape == STUD ? 1.0 : clamp(0.5 - d, 0.0, 1.0);
    vec2 u = p / (0.5 * cellSize);
    // Which side the nearest edge faces: 1 for left and top, -1 for right and bottom.
    float side = abs(u.x) > abs(u.y) ? -sign(u.x) : -sign(u.y);
    if (shape == TILE) return vec4(lit(rgb, side * 0.22 * smoothstep(-0.14 * small, 0.0, d)), cover);
    if (shape == MIRROR) {
        vec2 lean = texelFetch(uInk, cell, 0).rg * 2.0 - 1.0;
        float light = dot(u, vec2(-0.16, -0.2) + 0.5 * lean) + side * 0.25 * smoothstep(-0.12 * small, 0.0, d);
        return vec4(lit(rgb, light), cover);
    }
    float light = side * 0.2 * smoothstep(-0.09 * small, 0.0, d);
    float r = 0.31 * small;
    float soft = max(0.06 * small, 1.0);
    // The stud's shadow, then the stud: a bright rim towards the light, a dark one away from it.
    light -= 0.38 * (1.0 - smoothstep(-soft, soft, length(p - vec2(0.07, 0.09) * small) - r));
    float stud = length(p) - r;
    float rim = dot(p / max(length(p), 1e-3), vec2(-0.6, -0.8)) * smoothstep(-0.1 * small, -0.02 * small, stud);
    light = mix(light, 0.07 + 0.4 * rim, clamp(0.5 - stud, 0.0, 1.0));
    return vec4(lit(rgb, light), cover);
}

// Position from the middle of the nearest hexagon, and that cell.
vec2 nearestHex(vec2 at, out ivec2 cell) {
    vec2 q = uLayout == 2 ? at.yx : at;
    float first = floor(q.y / uPitch.y);
    vec2 best = vec2(1e9);
    for (float row = first; row < first + 1.5; row += 1.0) {
        float shift = 0.5 * mod(row, 2.0);
        float col = max(round(q.x / uPitch.x - shift), 0.0);
        vec2 p = q - vec2((col + shift) * uPitch.x, row * uPitch.y);
        if (dot(p, p) < dot(best, best)) {
            best = p;
            cell = ivec2(col, row);
        }
    }
    if (uLayout == 2) cell = cell.yx;
    cell = clamp(cell, ivec2(0), uGrid - 1);
    return best;
}

float hexDistance(vec2 p) {
    p = abs(p);
    return max(p.x, 0.5 * p.x + 0.8660254 * p.y) - 0.5 * uAcross;
}

// Flat hexagons and honeycomb dots at one point.
vec4 hexAt(vec2 at) {
    ivec2 cell;
    vec2 p = nearestHex(at, cell);
    uvec4 info = texelFetch(uInfo, cell, 0);
    if (info.r == 0u) return vec4(0.0);
    vec3 rgb = texelFetch(uColor, cell, 0).rgb;
    float size = float(info.g) / 255.0;
    if (size >= 1.0) return vec4(rgb, 1.0);
    float inside;
    if (info.r == HEX) inside = clamp(0.5 - hexDistance(p) - 0.5 * uAcross * (1.0 - size), 0.0, 1.0);
    else {
        float r = size * TIP * uAcross;
        inside = clamp(0.5 - length(p) + r, 0.0, 1.0) * min(2.0 * r, 1.0);
    }
    return vec4(mix(texelFetch(uInk, cell, 0).rgb, rgb, inside), 1.0);
}

// Four points per pixel, so that the slanted edges are smooth.
vec4 drawHex(vec2 at) {
    vec4 sum = vec4(0.0);
    for (int i = 0; i < 4; i++) {
        vec2 off = vec2(i == 0 ? -0.125 : i == 1 ? 0.375 : i == 2 ? -0.375 : 0.125, float(i) * 0.25 - 0.375);
        vec4 one = hexAt(at + off);
        sum += vec4(one.rgb * one.a, one.a);
    }
    return vec4(sum.rgb / max(sum.a, 1e-4), sum.a / 4.0);
}

vec4 drawLed(ivec2 cell, vec2 p, vec2 cellSize) {
    float small = min(cellSize.x, cellSize.y);
    vec3 spill = vec3(0.0);
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        ivec2 other = cell + ivec2(x, y);
        if (any(lessThan(other, ivec2(0))) || any(greaterThanEqual(other, uGrid))) continue;
        float level = float(texelFetch(uInfo, other, 0).g) / 255.0;
        vec2 away = (p - vec2(x, y) * cellSize) / small;
        // Gone by the far side of the neighbouring cell.
        float fade = max(1.0 - dot(away, away) / 2.25, 0.0);
        spill += texelFetch(uColor, other, 0).rgb * level * level * fade * fade * fade;
    }
    spill *= 0.45 * uGlow;

    uvec4 info = texelFetch(uInfo, cell, 0);
    vec3 body = vec3(0.0);
    float cover = 0.0;
    if (info.r != 0u) {
        float level = float(info.g) / 255.0;
        vec3 rgb = texelFetch(uColor, cell, 0).rgb;
        float r = (uLamp == 3 ? 0.45 : 0.38) * small;
        float grown = r * (0.6 + 0.4 * level);
        float whole;                                   // distance outside the lamp, and outside its lit part
        float shining;
        float hot = 0.0;
        if (uLamp == 1) {
            whole = box(p, vec2(r));
            shining = box(p, vec2(grown));
            hot = 0.2 * (1.0 - smoothstep(0.0, 0.5 * r, max(abs(p.x), abs(p.y))));
        } else if (uLamp == 2) {
            float third = 0.3 * small;
            float bar = clamp(round(p.x / third), -1.0, 1.0);
            vec2 q = vec2(p.x - bar * third, p.y);
            whole = box(q, vec2(0.11, 0.42) * small);
            shining = whole;
            rgb *= vec3(bar < -0.5, abs(bar) < 0.5, bar > 0.5);
        } else {
            whole = length(p) - r;
            shining = length(p) - grown;
            hot = (uLamp == 3 ? 0.75 : 0.2) * (1.0 - smoothstep(0.0, (uLamp == 3 ? 0.7 : 0.8) * r, length(p)));
        }
        cover = clamp(0.5 - whole, 0.0, 1.0);
        body = rgb * uUnlit;
        body = mix(body, max(body, mix(rgb, vec3(1.0), hot * level) * level), clamp(0.5 - shining, 0.0, 1.0));
        // A bulb is glass: it catches a little light even when it is off.
        if (uLamp == 3) body += 0.25 * uUnlit * (1.0 - smoothstep(0.0, 0.3 * r, length(p + 0.45 * r)));
    }
    // Too bright is scaled back as a whole; cutting off each colour by itself would turn amber into yellow.
    vec3 light = body * cover + spill;
    light /= max(1.0, max(light.r, max(light.g, light.b)));
    float a = max(cover, max(light.r, max(light.g, light.b)));
    return vec4(light / max(a, 1e-4), a);
}

// The three faces of a cube, p from its middle.
vec3 cubeColor(vec3 rgb, vec2 p) {
    float ridge = p.y + abs(p.x) * TIP;                // below 0 on the top face
    float top = clamp(0.5 - ridge * 0.8660254, 0.0, 1.0);
    float side = mix(uFaces.y, uFaces.z, clamp(0.5 + p.x, 0.0, 1.0));
    vec3 shaded = min(rgb * mix(side, uFaces.x, top), vec3(1.0));
    if (uOutline <= 0.0) return shaded;
    float edge = min(-hexDistance(p), abs(ridge) * 0.8660254);
    if (p.y > 0.0) edge = min(edge, abs(p.x));
    // A line thinner than half a pixel is drawn that wide but fainter, so that every size of picture looks alike.
    float width = 0.16 * uOutline * uAcross;
    float inside = clamp(edge - max(width, 0.5) + 0.5, 0.0, 1.0);
    return shaded * mix(1.0, inside, min(width / 0.5, 1.0));
}

// Front to back: lower rows stand in front, and in a row the one on the right.
vec4 drawCubes(vec2 at) {
    vec3 sum = vec3(0.0);
    float a = 0.0;
    float middle = round(at.y / uPitch.y);
    for (float row = middle + 2.0; row > middle - 2.5; row -= 1.0) {
        if (row < 0.0 || row >= float(uGrid.y)) continue;
        float shift = 0.5 * mod(row, 2.0);
        float near = round(at.x / uPitch.x - shift);
        for (float col = near + 1.0; col > near - 1.5; col -= 1.0) {
            if (col < 0.0 || col >= float(uGrid.x)) continue;
            vec2 p = at - vec2((col + shift) * uPitch.x, row * uPitch.y);
            // Solid up to its edge and soft just outside it, so that touching cubes leave no seam.
            float cover = clamp(1.01 - hexDistance(p), 0.0, 1.0);
            if (cover <= 0.0 || texelFetch(uInfo, ivec2(col, row), 0).r == 0u) continue;
            sum += (1.0 - a) * cover * cubeColor(texelFetch(uColor, ivec2(col, row), 0).rgb, p);
            a += (1.0 - a) * cover;
            if (a > 0.999) return vec4(sum / a, 1.0);
        }
    }
    return vec4(sum / max(a, 1e-4), a);
}

void main() {
    vec2 at = gl_FragCoord.xy + uOffset;
    vec3 below = vec3(0.0);
    if (uBackdropKind == 0) below = textureLod(uBackdrop, at / uOutSize, uBackdropLod).rgb * uBackdropOpacity;
    if (uBackdropKind == 1) below = uBackground;
    float belowAlpha = uBackdropKind == 2 ? 0.0 : 1.0;

    vec2 cellSize = uOutSize / vec2(uGrid);
    vec2 position = at / cellSize;
    ivec2 cell = min(ivec2(position), uGrid - 1);
    vec2 inCell = position - vec2(cell);

    if (uGridLines && belowAlpha > 0.0) {
        vec2 toLine = abs(inCell - round(inCell)) * cellSize;
        float line = 0.12 * clamp(1.0 - min(toLine.x, toLine.y), 0.0, 1.0);
        vec3 lineColor = vec3(dot(uBackground, vec3(0.333)) < 0.5 ? 1.0 : 0.0);
        below = mix(below, lineColor, line);
    }

    uvec4 info = texelFetch(uInfo, cell, 0);
    vec3 mark = texelFetch(uColor, cell, 0).rgb;
    float cover = 0.0;
    if (uReach != 0 || uLayout != 0) {
        vec4 drawn = uReach == 1 ? drawLed(cell, (inCell - 0.5) * cellSize, cellSize) : uReach == 2 ? drawCubes(at) : drawHex(at);
        mark = drawn.rgb;
        cover = drawn.a;
    } else if (info.r == TILE || info.r == STUD || info.r == MIRROR) {
        vec4 tile = drawTile(info.r, cell, (inCell - 0.5) * cellSize, cellSize, mark);
        mark = tile.rgb;
        cover = tile.a;
    } else if (info.r == GLYPH) cover = textureLod(uGlyphs, vec3(inCell, float(info.b)), 0.0).r;
    else if (info.r == KEY) {
        vec4 key = drawKey(cell, info, inCell, cellSize, mark);
        mark = key.rgb;
        cover = key.a;
    } else if (info.r != 0u) cover = shapeCover(info.r, (inCell - 0.5) * cellSize, cellSize, float(info.g) / 255.0);

    float a = cover * uOpacity;
    vec3 mixed = belowAlpha > 0.0 ? blend(below, mark) : mark;
    vec3 rgb = below * (1.0 - a) + mixed * a;
    float alpha = a + belowAlpha * (1.0 - a);

    if (uDotGrid) {
        vec2 toCorner = (inCell - round(inCell)) * cellSize;
        if (uLayout != 0) {
            ivec2 unused;
            toCorner = nearestHex(at, unused);         // in a honeycomb the dots sit in the middles
        }
        float radius = max(0.06 * min(cellSize.x, cellSize.y), 0.5);
        float dot = 0.5 * clamp(radius + 0.5 - length(toCorner), 0.0, 1.0);
        rgb = rgb * (1.0 - dot) + vec3(dot);
        alpha = dot + alpha * (1.0 - dot);
    }
    color = vec4(rgb, alpha);
}
