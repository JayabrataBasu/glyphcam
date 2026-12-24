## Shared settings
- **CELL** (glyph/tile styles, as read from free styles): backdrop mode/softness 0..60/opacity 0..100; cell size 3..80 (11);
  blend (Normal, Overlay, Color Dodge, Screen, Lighter); char opacity 0..100; invert mapping; dot grid;
  coverage 0..100 (100); brightness -100..100 (0); contrast -100..100 (70); style blur (9 types).
  Glyph styles add hide shadows 0..60 (42) and randomize.
- **FRAME** (whole-image styles, our design): strength 0..100 (100); blend (Normal, Multiply, Screen, Overlay,
  Soft Light, Hard Light, Darken, Lighten, Color Dodge, Color Burn, Difference, Exclusion, Color, Luminosity);
  brightness, contrast as above; seed where random.
- Notation below: `name min..max (default)`; `[a/b]` = choice, first is default; `col` = colour; `xy` = draggable point.

### 14 locked post-effects (ranges from the site's docs unless noted; defaults ours)
Levels: in black 0..253 (0), white 2..255 (255), gamma 0.1..9.9 (1), out 0..255; per channel or all.
Curves: up to 16 points, composite and R,G,B, monotone. ASCII: ramp (Forensic), size 4..64 (10), [source/mono], invert [off/on].
Diffuse: amount 0..100 (20), [normal/darken/lighten]. Threshold: cutoff (50), smoothness (5). Reduce Noise: amount (50), radius [1/2/3].
Pinch, Spherize: amount -150..150 (50), radius 10..150 (70), centre 0..100. Twirl: -300..300 (90). ZigZag: amount 0..100 (30), wavelength 5..100 (30).
Ripple: amount (30), ridges 1..20 (5), radius, centre. Polar: [to/from], rotation 0..100. Shear: -100..100 (30), period 25..300 (120). Fragment: offset 1..40 (10), copies 2..8 (4).

### Extras
- **Flow:** nodes Source, Style, Effect, Adjust, Output; one linear chain plus a blend node; same registry, saved with looks. Built 2026-12-25: any net without circles works, up to 24 boxes; Adjust is the Color box.
- **Mock-ups:** our own original layouts (posters, phone screens, social, print, web), about 47, each a template with one image slot.
- **Random looks:** Inspire = random style and settings on your photo; Restyle = next preset; Shuffle = same look on the next gallery photo. No site sample images.
- **Text export:** Text, HTML, SVG, JSON, Markdown for character styles; exact, compact or one-colour.
- **Depth:** Depth Anything V2 Small, int8 weights (~28 MB, bundled), LiteRT; run once per photo and cached. Fog and Falloff 0..100.

