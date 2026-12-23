# Offline Android photo effects app: design and build plan

Status: approved 2026-12-23. Feature list: `inventory.md`.
Per-style designs: `styles/`; shared settings, 14 effects and extras: `shared-effects-extras.md`.

## Intent
Take a photo or pick one from the gallery, apply any style and adjust it, and save the result.
Same feature set as ascii-magic.com without AI generation, fast, fully offline, for personal use on one phone.

## Goals
- All 106 styles, 30 post-effects and 15 dither algorithms, each with its settings.
- Color, Lights, Mask, Text, Crop, Compare, Undo, Export.
- Depth (Depth Anything V2 Small, int8 weights, about 28 MB, bundled; run once per photo).
- Flow node editor, mock-up previews (our own layouts), random looks, export as Text/HTML/SVG/JSON/Markdown.
- Sliders respond while dragging.
- No network permission in the app manifest.

## Not goals
- AI generation, accounts, payments, sharing service, MCP.
- Copying their code, artwork, presets, sample images, name or branding. Styles are written from scratch.
- Exact pixel match.

## Excluded
The online Library and the site's sample images.

## Approaches
1. **Native Kotlin, Jetpack Compose, OpenGL ES 3.1 (recommended).** Fastest, full control of GPU work. Android only.
2. Flutter with fragment shaders. Could reach iOS, but multi-pass effects and CPU interop are harder.
3. Web app in a wrapper. Quickest start, weakest speed and memory limits on large photos.

## Architecture
Its own repository.

- **Effect registry.** Each style and post-effect is one descriptor: id, name, category, settings
  (type, range, default, when visible) and a renderer. The settings UI is built from the descriptor,
  so adding a style needs no UI code.
- **Render pipeline:** source, crop, tone (brightness, contrast, shadow cut), style (limited by the mask),
  backdrop composite, style blur, lights, color, post-effects in fixed order, text.
  Where lights and style blur sit is our choice; the site does not publish it.
- **GPU** for most passes. Text styles draw from a pre-built character atlas.
- **CPU** for error-diffusion dithers, pixel sort, stippling, low poly, Voronoi and contour work.
  These run off the UI thread and can be cancelled.
- **Preview** at screen size; **export** re-renders at 1x to 4x, in tiles when it exceeds the GPU texture limit.
  Sizes scale with export so the result matches the preview.
- **Saved looks:** a JSON file of style id and changed settings, with a version number.

Error handling: a failed or out-of-memory render keeps the last good preview, says what failed and
offers a smaller export size.

## Verification
- Every descriptor: a test that each setting's default is inside its range and the renderer runs at
  minimum, default and maximum.
- Every effect: a saved reference image on three fixed test photos; a change fails until reviewed.
- Every setting: a test that changing it changes the output.
- Every milestone: run on the real phone, record render time for preview and 4x export, and
  compare each style by eye with the site.

## Speed targets (to be confirmed on the phone, not yet measured)
- Slider preview under 50 ms for GPU styles.
- CPU styles: under 1 s, showing a progress indicator.

## Build plan
A milestone is done when every item listed has all its settings, passes verification and runs on the phone.

| # | Milestone | Contents | Styles |
|---|---|---|---|
| 0 | Skeleton | Android SDK setup, camera and gallery input, orientation, crop/rotate, pipeline, descriptor-driven settings, PNG/JPG export, zoom, compare, undo. One trial style end to end, plus speed test on the phone | 0 |
| 1 | Character engine | Characters, Mixed, Block, Dots, Braille, Keycap ASCII, ASCII Studio, Cross, Diamond, Lines, Diagonal; 17 ramps and custom; backdrop and intensity controls | 11 |
| 2 | Tiles | Pixel Art, Mosaic, LEGO, Voxel, Hex Mosaic, LED Matrix, Disco, Honeycomb Screen | 8 |
| 3 | Dither and print | Dither (15 algorithms, 15 palettes, custom palette), Stippling, Risograph, Comic, Sketch, Engraving, Warhol, Blueprint, Cyanotype, Halftone, Woodblock, Posterize, Mezzotint, Pointillize, Crosshatch, CMYK Drops, Crumpled Print | 17 |
| 4 | Shared stack | 30 post-effects, 9 style blur types, Color, Lights, Mask, Text | 0 |
| 5 | Warps, blur, light | Smudge, Pinch, Spherize, Twirl, ZigZag, Ripple, Polar, Shear, Motion Blur, Tilt-Shift, Gaussian Blur, Radial Blur, Anaglyph 3D, Gradient Map, Prism, Dreamdust, Light Wind, Kaleidoscope, Warpbloom, Duotone, Edge Glow, Aberration | 22 |
| 6 | Signal | CRT Screen, Pixel Sort, Forensics, Digital Distortion, Datamosh, Lofi, RGB Split, Scanline, Thermal, Beacon | 10 |
| 7 | Glass and material | Frosted, Tinted, Shatter, Vitrine, Glass Orb, Fluted; Cross Reeded, Hammered, Diamond, Hexagon, Ripple, Ice Crackle, Chevron Prism, Seedy Bubbles, Glass Pixel, Jello; Waves, Oil Paint, Watercolor, Chrome, Thin-Film, Marble, Molten Metal, Crystallize, Emboss, Petrol Sheen, Heat Tint | 27 |
| 8 | Geometry | Specimen, Low Poly, Droste, Truchet, Iso Extrude, Flow Field, Lattice, Topography, Forms, Schematic, Neon Grid | 11 |
| 9 | Extras | Saved looks, favourites, preset variants, search, export as Text/HTML/SVG/JSON/Markdown, random looks, Depth, Flow editor, mock-ups | 0 |
| 10 | Animation and video (last) | Animation tab (both types), depth parallax, GIF/MP4 loops, video conversion | 0 |

Styles total: 106.

Before each milestone, every locked style in it is compared with the preview the site shows visitors.

A detailed task-by-task plan is written one milestone at a time, starting with 0 and 1.

## Risks
- **Settings of the locked items** (91 styles, 14 post-effects) are our own design, not the site's.
- **Looks are approximations.** Glass, material and geometry styles are the most likely to differ.
- **Memory** on 4x exports of camera photos.
- **Modest hardware.** Target phone: Samsung Galaxy A17 5G (Exynos 1330, Mali-G68 MP2, 4 to 8 GB RAM
  depending on variant). Heavy styles and 4x export must be tested on it from milestone 0.

## Decided
- Settings of locked styles and effects: designed by us.
- Working name `glyphcam`, minSdk 33.

## Open
- Nothing at present. Read from the phone on 2026-12-23: SM-A176B, Android 16 (API 36), MemTotal 7641096 kB (the 8 GB variant).
