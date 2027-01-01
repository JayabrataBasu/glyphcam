# glyphcam

An Android camera app that turns photos into ASCII, halftone, glass, glitch and about a hundred other looks.
It works entirely offline: the app has no internet permission, and the only permission it asks for is the camera.

## Before and after

| Before | After | After |
|:---:|:---:|:---:|
| ![Photo of a blue and yellow macaw](docs/examples/macaw.jpg)<br>Photo | ![The same photo in the Characters style](docs/examples/macaw-characters.jpg)<br>Characters | ![The same photo in the Risograph style](docs/examples/macaw-risograph.jpg)<br>Risograph |
| ![Photo of a butterfly on a marigold](docs/examples/butterfly.jpg)<br>Photo | ![The same photo in the LED Matrix style](docs/examples/butterfly-led-matrix.jpg)<br>LED Matrix | ![The same photo in the Comic style](docs/examples/butterfly-comic.jpg)<br>Comic |
| ![Photo of a red and yellow dahlia](docs/examples/dahlia.jpg)<br>Photo | ![The same photo in the Low Poly style](docs/examples/dahlia-low-poly.jpg)<br>Low Poly | ![The same photo in the Tinted Glass style](docs/examples/dahlia-tinted-glass.jpg)<br>Tinted Glass |
| ![Photo of Hong Kong at night](docs/examples/city.jpg)<br>Photo | ![The same photo in the Dither style](docs/examples/city-dither.jpg)<br>Dither | ![The same photo in the Woodblock style](docs/examples/city-woodblock.jpg)<br>Woodblock |
| ![Photo of a tabby cat](docs/examples/cat.jpg)<br>Photo | ![The same photo in the Shatter style](docs/examples/cat-shatter.jpg)<br>Shatter | ![The same photo in the Warhol style](docs/examples/cat-warhol.jpg)<br>Warhol |

Every picture was drawn by the app on the phone. Characters is set to a black background and brighter, larger letters;
the other styles are as they start. The photos are public domain (CC0), see [the credits](THIRD_PARTY_NOTICES.md#example-photos).

See all 106 styles on one photo ([Aberration to Lattice](docs/looks-phone-1.jpg), [LED Matrix to ZigZag](docs/looks-phone-2.jpg)) and [the 53 mock-ups](docs/looks-mockups.jpg).

## What it does

- **Take or pick a photo**, crop it, choose a style, adjust it and save it.
- **106 styles**: characters and text, tiles, print and paper, warps, glitch and signal, glass, materials and geometry.
  Each has its own settings, and there are ready-made variants and random looks.
- **30 effects** to stack on top, such as bloom, grain, vignette and scan lines.
- **Color, blur, lights, mask and text** tools.
- **Depth**: a small model on the phone works out what is near and far, for fog, falloff and parallax.
- **Flow editor**: join several styles and effects in a chain of boxes.
- **Moving looks**, saved as MP4 or GIF loops, and styles applied to videos.
- **Mock-ups**: see the result on posters, covers, frames and screens.
- **Favourites and saved looks.**

| Save as | Details |
|---|---|
| PNG, JPG | 1x to 4x; 1x is up to 2048 pixels on the long side |
| MP4, GIF | moving looks and videos |
| Text, HTML, SVG, JSON, Markdown | for styles made of characters |

## Requirements

- A 64-bit ARM phone (`arm64-v8a`) with Android 13 or newer and OpenGL ES 3.1.
- To build: JDK 21 and the Android SDK with platform 37.1 and build tools 37.0.0.

It is built for and tested on one phone, a Samsung Galaxy A17 5G. Other phones may work but have not been tried.

## Build and install

There is no ready-made download yet. With the phone connected and USB debugging on:

```
git clone https://github.com/JayabrataBasu/glyphcam.git
cd glyphcam
./gradlew installRelease
```

Use the release build: the heavy styles are 5 to 8 times faster in it than in the debug build. It is signed with your
computer's own debug key, so it is meant for your own phone and not for an app store.

## Tests

```
./gradlew testDebugUnitTest                        # on the computer
./gradlew installDebug installDebugAndroidTest     # then, on the phone, one class at a time:
adb shell am instrument -w -e class dev.glyphcam.RenderTest dev.glyphcam.test/androidx.test.runner.AndroidJUnitRunner
```

`./gradlew connectedDebugAndroidTest` runs all the phone tests, but it uninstalls the app afterwards, along with your saved looks.
The phone tests also replace the photo that is open in the app.

## How it is built

Kotlin, Jetpack Compose, CameraX, OpenGL ES 3.1 and LiteRT.

Every style and effect is one description: a name, its settings and how it is drawn. The settings screen, random looks,
saved looks and the Flow editor are all built from that list. The preview and the saved picture share one renderer.

| Folder in `app/src/main` | What it holds |
|---|---|
| `kotlin/dev/glyphcam/effects` | the styles, effects and their settings |
| `kotlin/dev/glyphcam/render` | the renderer |
| `kotlin/dev/glyphcam/ui` | the screens |
| `assets/shaders` | the graphics programs |

The design notes are in [`docs/specs`](docs/specs).

## Known limits

- Flow Field is slow on videos.
- HDR videos have not been tried.
- Long video conversions need the app to stay open.

## Licence

MIT, see [`LICENSE`](LICENSE). The bundled fonts and depth model have their own licences, listed in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
