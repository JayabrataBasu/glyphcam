package dev.glyphcam.effects

/** Ready-made settings for a style. */
class Variant(val name: String, val values: Values)

/** One line per style: its id, then variants as `Name | setting=value, setting=value`, separated by semicolons. */
private const val LIST = """
characters: Fine | size=6, hideShadows=20; Matrix | ramp=Katakana, size=14, randomize=true, backdrop=Solid Black; On Black | backdrop=Solid Black; Over the Photo | backdrop=Original Image, backdropOpacity=45, size=16
asciiStudio: Ember | palette=Ember, size=13; Terminal | marks=Chars, palette=Matrix, backdrop=Solid Black; Amber Screen | marks=Chars, palette=Amber, size=9; Ocean Shapes | palette=Ocean, size=18
keycap: Light Desk | background=Light, palette=Source; Accent Keys | accentOn=true, size=34; Small Keys | size=18, palette=Mono, grid=false; Soft Keys | bevel=100, keyGap=22, palette=Ember
block-chars: Fine | size=6; Chunky | size=26, hideShadows=10; Glow | backdrop=Blurred Image, softness=30, backdropOpacity=50, blend=Screen
dots: Fine | size=8; Large | size=32; Inverted | invert=true, size=12; Over the Photo | backdrop=Original Image, backdropOpacity=40, size=14
mixed: Fine | size=7; Confetti | size=24, randomize=true; Soft Glow | backdrop=Blurred Image, softness=35, backdropOpacity=45
braille: Fine | size=6; Large | size=22; Negative | invert=true; On Blur | backdrop=Blurred Image, softness=25, backdropOpacity=40
cross: Fine | size=8; Large | size=30; On Blur | backdrop=Blurred Image, softness=30, backdropOpacity=45
diamond: Fine | size=8; Large | size=34; Inverted | invert=true, size=14
lines: Fine | size=6; Bold | size=26; On Blur | backdrop=Blurred Image, softness=30, backdropOpacity=45
diagonal: Fine | size=7; Bold | size=28; Inverted | invert=true, size=14
pixel: 8-Bit | size=22; Tiny | size=6; Huge | size=48, contrast=30
mosaic: Wide Tiles | tileShape=Wide, size=16; Tall Tiles | tileShape=Tall, size=20; Large Squares | size=36, contrast=20
lego: Small Bricks | size=7; Large Bricks | size=26; Calm | contrast=20, size=16
3d: Outlined | outline=25, size=18; Tall Shadows | lightSide=70, darkSide=25, size=16; Loose Blocks | spacingX=135, spacingY=135, size=14; Small | size=7
hexmosaic: Grouted | grout=3, size=24; White Grout | grout=4, groutColour=#f2efe6, size=28; Flat Tops | orientation=Flat, size=20; Large | size=78
ledmatrix: Red Sign | tint=#ff2a1f, size=14; Full Colour | ledColour=Photo, lamp=SMD; Marquee | lamp=Marquee, size=26, glow=80; Stadium | ledColour=Photo, lamp=RGB Stripe, size=16
disco: Large Mirrors | size=24; Wild | uniformity=20, size=16; Calm | uniformity=100
hexhalftone: Photo Colours | inkFrom=Photo, paperColour=#14110c; Blue Ink | inkColour=#1d3f8f, size=14; Large | size=39; Night | inkColour=#ffc93c, paperColour=#101424, invert=true
dither: Game Boy | palette=Game Boy, size=5, algorithm=Bayer 4×4; Pico | palette=Pico-8, size=5; Atkinson | algorithm=Atkinson, size=3; Cyberpunk | palette=Cyberpunk, size=4; Soft Grey | palette=Grey 3-bit, algorithm=Blue Noise
halftone: Newspaper | size=8, shape=Dot, angle=45; Big Dots | shape=Dot, size=30, angle=45; Blue Lines | shape=Line, ink=#1b3a8c, size=10; Pink Pop | shape=Dot, ink=#e0206b, paper=#fff2c9, size=18
risograph: Two Inks | inks=Two; Sunset | ink1=#6a2c91, ink2=#ff6a3d, ink3=#ffd23f, size=10; Misprint | misregister=14, grain=60; Clean | misregister=0, grain=10, size=5
halftonecmyk: Sharp Dots | dot=Sharp, size=12, gridNoise=0; Large Drops | size=40; Fine Print | size=7, gridNoise=10; Loose Ink | softness=40, gridNoise=90, size=18
stippling: Dense | points=30, size=5; Bold | size=16, points=5; Gold | from=Ink, ink=#ffce54, paper=#0d0b08, points=16, size=6; Blue Night | from=Ink, ink=#8fd0ff, paper=#06101e
pointillize: Fine | size=9; Bold | size=36, boost=160; On White | paper=#f6f2e8, size=18; Tidy Rows | jitter=0, size=16
engraving: Banknote | ink=#1f5a3c, paper=#eef0dc, size=9, wave=70; Straight | wave=0, size=12; Gentle Waves | wave=30, size=20; Wine | ink=#6b1f2e, paper=#f6e9df, size=11
crosshatch: Pen | ink=#101014, width=2, layers=4; Bold | size=16, width=5; Sepia | ink=#6b3f1e, paper=#f3e6cf; Blue Pen | ink=#1c3fae, width=2, size=7
mezzotint: Fine | size=1, density=70; Long Strokes | dash=18; On Paper | from=Paper, density=70; Coarse | size=6, dash=10
sketch: Charcoal | stroke=30, density=85; Light Pencil | stroke=6, density=35, pencil=#4a4a4e; Red Chalk | pencil=#a03a2a, paper=#f3e4d0; Chalkboard | pencil=#f2efe6, paper=#22352c
comic: Dotted | dots=70, size=8; Heavy Ink | outline=7, levels=3; Soft | outline=1, levels=6; Flat Pop | levels=2, outline=4
posterize: Two Tone | levels=2; Smooth | smoothing=90, levels=5; Clashing | mode=Per Channel, levels=5; Gritty | smoothing=0, levels=3
ukiyoe: Sea | palette=Sea; Photo Colours | palette=Photo, levels=6; Bold Lines | outline=6, levels=4; Old Print | grain=80, paper=#e6d2a4
warhol: Four | grid=2 x 2; Second Set | set=2; Third Set | set=3, tones=4; No Gaps | gap=0, set=5
blueprint: Line Drawing | theme=Line Drawing, line=70; With Grid | grid=true; Black Plan | paper=#101216, grid=true, theme=Line Drawing; Faded | paper=#4a6fae, grain=70
cyanotype: Old Print | yellowing=75, ragged=50; Deep Blue | sun=85, yellowing=0; Hand Washed | streaks=70, ragged=30; Pale | sun=20
paperstock: Torn | torn=true, crease=30; Badly Crumpled | crease=70, sink=55; Smooth Old Paper | crease=4, grain=75; Side Light | light=250, crease=35
pinch: Strong | amount=130; Bulge | amount=-140; Tiny Middle | amount=150, radius=35
spherize: Full Ball | amount=150, radius=110; Hollow | amount=-120; Small Lens | radius=35, amount=130
twirl: Whirlpool | amount=280; Other Way | amount=-160; Small Knot | radius=45, amount=240
ripple: Tight | wavelength=12, amount=30; Wide | wavelength=90, amount=75; Shattered | wavelength=20, amount=100
zigzag: Drop in Water | ridges=6, amount=45; Tight Rings | ridges=20; Small Drop | radius=50, ridges=8, amount=90
polar: Quarter Turn | rotation=25; Unrolled | mode=From Polar; Half Turn | rotation=50
shear: Strong Wave | amount=85; Tight Wave | period=40, amount=20; Upright | axis=Vertical, amount=45
motionblur: Fast | distance=85; Falling | angle=90, distance=60; Slight | distance=12
tiltshift: Toy Town | blur=75, width=15, saturation=145; Upright Band | angle=90; Low Band | position=72, width=20, blur=60
gaussianblur: Slight | radius=6; Soft | radius=40; Colour Only | radius=100
radialblur: Rush | amount=80; Spin | type=Spin; Fast Spin | type=Spin, amount=75
anaglyph: Deep | offset=32; Green and Magenta | mode=Green / Magenta; Diagonal | angle=45, offset=22
gradientmap: Ocean | gradient=Ocean; Neon | gradient=Neon; Forest | gradient=Forest; Copper | gradient=Copper; Dusk | gradient=Dusk
prism: Small Shards | size=110; Strong Colours | dispersion=95, refraction=55; No Joints | joint=0, size=380; Thick Joints | joint=18, size=200
dreamdust: Silver | tint=#dfe8f2; Storm | amount=100, drift=90, size=3; Large Sparks | size=14, amount=40; Photo Dust | from=Photo, photo=40
lightwind: Upwards | angle=90; Short | length=35; Soft Haze | strands=5, length=80; Few Rays | threshold=70, intensity=100
starburst: Snowflake | pattern=Mirrors, segments=12, zoom=160; Three Mirrors | pattern=Mirrors, segments=3; Many | segments=24, zoom=70; Turned | rotation=90, segments=6
warpbloom: Glow Only | warp=0, streak=0, bloom=90; Long Streaks | streak=100; Melted | warp=100, scale=80; Fine Warp | scale=10, warp=70
duotone: Blue and Peach | shadow=#12265e, highlight=#ffc7a8; Green and Cream | shadow=#0f3b2e, highlight=#f3ecc8; Red and Pink | shadow=#5a0f1e, highlight=#ffb3c7; Light | balance=45; Violet and Mint | shadow=#38106b, highlight=#a7f5d0
edgeglow: Neon Blue | colour=#38c8ff, glow=80; Photo Colours | from=Photo, glow=70; Thick | thickness=6; On the Photo | dim=40, colour=#ffd23f
lens: Slight | amount=5, smear=5; Extreme | amount=95, smear=90; Fish Eye | bulge=95, amount=25
smudge: Sideways | angle=0; Long | length=80, amount=80; Slight | length=12, amount=40
crt: Old Television | curvature=60, scanline=50, vignette=65; Stripes | mask=Stripes, size=9; Large Pixels | size=30, glow=70; Flat Monitor | curvature=0, vignette=0, mask=Shadow Mask, size=8
pixelsort: Falling | direction=Vertical; Long Streaks | run=2000, low=10, high=95; By Hue | key=Hue; Highlights | low=60, high=100, reverse=true
glitch: Slight | slices=15, bands=10, blocks=5, noise=5; Broken | slices=90, blocks=80, split=25; Colour Split | split=36, blocks=0, bands=0; Static | noise=80, scanlines=70
datamosh: Large Blocks | size=120; Meltdown | affected=90, smear=100; Fine | size=20, affected=60; Sideways | direction=0, smear=80
lofi: Disposable Camera | grain=70, glow=65, saturation=145; Faded Tape | faded=65, wobble=45, saturation=90; Bleeding Tape | bleed=18, wobble=30; Clean | grain=10, wobble=0, bleed=2
rgbsplit: Slight | offset=4, lines=0; Wide | offset=36; Upright | angle=90, offset=18; Lined | lines=85
scanline: Fine | spacing=5; Heavy | darkness=90, spacing=18; Shifted | shift=16; Glowing | glow=95, darkness=70
thermal: Ironbow | palette=Ironbow; White Hot | palette=White Hot; Black Hot | palette=Black Hot; Grainy | grain=70, smoothing=0
forensics: Green Strips | colour=#36d67a; Four Strips | strips=4, width=12; Plain | strips=0; Harsh | hard=100, grain=80, colour=#e5282f
beacon: Fine | size=7; Large | size=20; Brighter Photo | backdropOpacity=65; On Black | backdrop=Solid Black
frostedglass: Bathroom | scatter=40, softness=14; Fine | size=1, scatter=20; Coarse | size=14, scatter=30; Misty | softness=28, scatter=6
stainedglass: Large Panes | size=130, lead=13; Small Panes | size=28, lead=4; Strong Tint | tint=95, light=60; Thin Lead | lead=3
shatter: Few Pieces | shards=25, displacement=45; Many | shards=260; Only Cracks | displacement=4, cracks=100; Blown Out | displacement=95, edge=4
vitrine: Small Panes | size=55, line=3; Large Panes | size=260, bevel=70; Thick Frames | line=15; Strong Bend | refraction=95, bevel=85
glassorb: Large | radius=80; Small | radius=22, refraction=80; Blurred Surroundings | background=70; Rainbow Rim | dispersion=95, rim=90
flutedglass: Wide Ribs | scale=90; Fine Ribs | scale=12; Lying Down | angle=90; Frosted | frost=55, scale=44; Diagonal | angle=45
crossreeded: Fine | scale=14; Large | scale=90; Turned | angle=45; Frosted | frost=50
hammered: Large Dents | scale=100, refraction=65; Fine | scale=14; Frosted | frost=45; Shiny | highlight=95
diamondglass: Large | scale=130; Fine | scale=18; No Colours | dispersion=0; Turned | angle=30, scale=70
hexagonglass: Large | scale=110; Fine | scale=16; Frosted | frost=50; Rainbow | dispersion=100, scale=60
rippleglass: Large Rings | scale=170; Fine | scale=16; Strong | refraction=100, dispersion=80; Frosted | frost=45
icecrackle: Large Pieces | scale=170; Fine | scale=18; Frosted | frost=60; Strong | refraction=100, highlight=80
chevronprism: Wide | scale=150; Fine | scale=22; Upright | angle=0; No Colours | dispersion=0
seedybubbles: Many Small | scale=13; Large Bubbles | scale=140; Misty | frost=40; Shiny | highlight=100, refraction=90
glasspixel: Large | scale=120; Fine | scale=18; Turned | angle=45; Shiny | highlight=90
jello: Large | scale=110; Fine | scale=18; No Colours | dispersion=0; Shiny | highlight=95
waves: Calm Lake | amplitude=12, chop=10, wavelength=140; Rough Sea | amplitude=70, chop=90; Fine Ripples | wavelength=22, amplitude=25; Upright | angle=90
oilpaint: Fine Brush | brush=4; Broad Brush | brush=18, sharp=80; Thick Paint | relief=80, brush=11; Bright Colours | colour=70
watercolor: Light Wash | paper=55, wash=60; Very Wet | bleed=95, wash=85; Dark Rims | edge=100, paper=30; Rough Paper | grain=95
chrome: Gold | dark=#3a2208, light=#ffe3a0; Many Bands | bands=16; Liquid | smooth=85, shine=90, bands=4; Tinted | keep=70
thinfilm: Soap Bubble | bands=1, flow=70, glow=60; Many Colours | bands=8; Still | flow=0; Bright | glow=90
marble: Fine Swirls | size=70; Gold Veins | tint=#e8c15a, vein=90; Veined | vein=80, turbulence=60; Calm | turbulence=25, lines=12
molten: Gold | alloy=Gold; Copper | alloy=Copper; Steel | alloy=Steel, grain=10; White Hot | heat=90, glow=80; Cooling | heat=20, flow=80
crystallize: Large | size=130; Fine | size=22; Outlined | edge=4; Cut Gems | facet=90, size=80
emboss: Copper | metal=#c98a5e; Deep | depth=95, reach=5; Fine | reach=1, depth=70; Photo Colours | keep=85
oilpool: Strong | strength_=90; Fine Bands | scale=90, strength_=55; Everywhere | flat=0, bright=0, strength_=50; Wide Bands | scale=5, strength_=60
anodized: Temper Colours | colours=Temper; Torched | rings=6, colours=Temper; Polished | brush=0; Upright Brush | angle=90, brush=85
lowpoly: Few Triangles | points=250; Many Triangles | points=4000, wire=0; Wire | wire=3, wireStrength=80; Dark Lines | wireColor=#000000, wire=2, wireStrength=70
droste: Spiral | way=Spiral; Turning | twist=60; Slow Steps | zoom=2, swirl=0; Deep | zoom=6, swirl=90
truchet: Large | tile=90; Fine | tile=18; Chalk | ink=One Color, inkColor=#f2efe6, paper=#1d3a30, photo=0, width=45, byTone=100; Thick | width=70
isoextrude: Skyscrapers | height=95, cell=32; Fine | cell=12, gap=0; From Above | tilt=65; Sunk | up=Dark Parts, height=60; Other Side | angle=135
flowfield: Fine Hair | width=4, lines=18000, length=50; Broad Strokes | width=38, lines=3000; Wild | turbulence=95; Thick Paint | relief=90, bristles=80
topography: Map | inkColor=#7a4a22, paper=#f0e6cf, glow=0; Many Lines | levels=34, fifth=5; Photo Lines | ink=Photo; Over the Photo | photo=60, inkColor=#ffffff; Smooth | smooth=80
neongrid: Pink | inkColor=#ff2e93; Photo Colours | ink=Photo; Fine | spacing=20; Large | spacing=90, move=100; Green Screen | inkColor=#3bff6f, gap=50
lattice: Fine | spacing=28; Everywhere | from=10, spacing=80; Gold | inkColor=#ffce54, ownColor=0; Laser | inkColor=#ff3355, ownColor=0, glow=95, dim=80
forms: Flowers | form=Flower, cell=60; Rings | form=Ring, turn=0, cell=34; Mixed | form=Mixed, turn=100, cell=50; Triangles on Paper | form=Triangle, paper=#f1ead9; Fine Crosses | form=Cross, cell=20
specimen: Many | boxes=20, size=8, width=4; Joined | joined=true, width=4; White | inkColor=#ffffff, width=3, warm=0; Few Large | boxes=3, size=34
schematic: Dense | cell=55, node=5; Wiring | lines=Wiring, labels=true, cell=220, node=16; Green Board | lines=Wiring, ownColor=0, width=3, node=8, cell=120, inkColor=#7dffa1, dim=80; Night | dim=70
"""

/** The settings written in [text], on top of the style's own. */
internal fun readVariant(style: Style, text: String): Variant {
    val (name, changes) = text.split("|").map { it.trim() }
    val values = changes.split(",").fold(style.descriptor.defaults()) { v, change ->
        val (id, value) = change.split("=").map { it.trim() }
        val setting = requireNotNull(style.descriptor.settings.firstOrNull { it.id == id }) { "${style.descriptor.id} has no $id" }
        v.choose(
            id,
            when (setting) {
                is Slider -> value.toInt()
                is Toggle -> value.toBooleanStrict()
                is ColorPick -> (0xFF shl 24) or value.removePrefix("#").toInt(16)
                else -> value
            },
        )
    }
    return Variant(name, values)
}

internal val VARIANT_TEXTS: Map<String, List<String>> = LIST.trim().lines().associate { line ->
    line.substringBefore(":").trim() to line.substringAfter(":").split(";").map { it.trim() }
}

/** The ready-made variants of [style], beside the way it comes. */
fun variantsOf(style: Style): List<Variant> = VARIANT_TEXTS[style.descriptor.id].orEmpty().map { readVariant(style, it) }

/** What "Restyle" goes to: the next variant, and after the last one the style as it comes. */
fun nextVariant(style: Style, now: Values): Values {
    val all = listOf(style.descriptor.defaults()) + variantsOf(style).map { it.values }
    return all[(all.indexOf(now) + 1) % all.size]
}
