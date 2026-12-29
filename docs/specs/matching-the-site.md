# Matching the site's looks (2026-12-29)

The owner approved the looks on 2026-12-29 and asked that every style "match in effect what occurs on the website".
Where this file and `styles/<name>.md` differ, this file is newer; the defaults themselves are in the code.

## How it was compared
1. `node tools/reference/capture.mjs --before "Comic" ...` saves the untouched picture of a locked style's preview; without `--before`, the styled one.
2. `PHOTO=some.png node tools/reference/capture.mjs --free Dots ...` opens free styles in the site's editor with their starting settings.
3. The untouched pictures go to `files/compare/<style id>.png` on the phone (debug build), `CompareTest` draws ours into `files/compared/`.
   `files/compare/settings.txt` with lines like `halftone: size=20` tries other settings.
4. Look at before, site and ours side by side. The site's pictures stay in `tools/reference/out/` and are never committed.

## What holds for whole families
- Whole-picture styles: the site lifts the contrast a little. Measured on its previews; ours starts at Contrast 13.
- Free character, shape and tile styles start with the photo itself behind the marks (Blurred Image, softness 0, opacity 100). Ours started on
  black until now, which was our own choice. Their cells are 0.6 as wide as high, also where the site says "Square".
- Lines are upright. Cross and Diagonal are thin strokes. Mixed is a jumble of dots, crosses, strokes and diamonds.
- Moulded glass: cells 16 to 50 units, the photo stays whole, colour fringes do most of the work, little shading, an uneven surface.

## Methods that changed
| Style | Now |
|---|---|
| Risograph | all inks on one screen, a little out of place, bright inks on white |
| Crosshatch | tone per small patch; lines everywhere, second direction only in darker parts |
| Engraving | large waves; dark parts as solid shapes |
| Woodblock | light paper colours, broad dark outlines where the photo is darker than around |
| Posterize | steps of brightness, hue kept (Per Channel is still there) |
| Datamosh | recoloured from black through purple and orange to cream (Photo is still there) |
| Kaleidoscope | petals: strips of small photos on black (Mirrors is still there) |
| Schematic | a web of small lights on bright parts (the old drawing is Lines: Wiring) |
| Aberration | red, green and blue pulled apart sideways as well as outwards |
| CRT Screen | dots grow with their colour's light, a faint grey photo behind |
| Digital Distortion | washed-out picture under the rainbow bands and blocks |
| Thin-Film | higher order of colours: purple and blue darks, yellow-green lights |
| Glass Orb | the whole scene in the ball, more contrast |
| ASCII Studio | bright photo with small dots, carets and open squares |
| Hammered, Ice Crackle, Chevron Prism, Jello, Hexagon | new surfaces in `relief.frag` |

## Still visibly different
Close in idea, not in detail: Warhol (its colours and offset grid), Woodblock, Molten Metal, Marble, Topography, Dreamdust, Flow Field,
Kaleidoscope, Keycap, Beacon (greyer on the site), Digital Distortion, Seedy Bubbles, Shatter (more cracks), Prism (stronger split), Glass Orb.
Neon Grid cannot be compared: the site shows two different pictures as before and after.
