# glyphcam

An Android camera app that turns photos into ASCII, halftone, glass, glitch and about a hundred other looks.
It works entirely offline: the app has no internet permission, and the only permission it asks for is the camera.

![All 106 styles on the same test portrait](docs/looks.jpg)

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
