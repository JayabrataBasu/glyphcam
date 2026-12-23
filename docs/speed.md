# Speed on the phone

Galaxy A17 5G (SM-A176B, 8 GB, Android 16), debug build, 4096 x 3072 synthetic photo. Goal: preview under 50 ms.
Measured with `SpeedTest` (results in `adb logcat -s speed`). Median of 10 to 20 runs, each with a changed setting.

## 2026-12-23, Characters

| What | Before | After |
|---|---|---|
| Preview, contrast slider | 47.7 ms | 25.7 ms |
| Preview, size slider | 36.3 ms | 34.7 ms |
| Preview, smallest size (161,730 cells) | 278.0 ms | 57.2 ms |
| Preview, softness slider | 42.2 ms | 36.4 ms |
| Export 1x (2048 x 1536), drawing only | 57.3 ms | 60.4 ms |
| Export 4x (8192 x 6144), drawing only | 726.2 ms | 563.3 ms |

App memory (PSS, read after each run): about 260 MB in the preview, about 600 MB at 4x export.

The largest cost was copying cell data to the GPU one byte at a time (180 ms at the smallest size); it is now
copied in one go. The smallest size is still just over the goal. Encoding and saving the file is not included.

## 2026-12-23, all 11 styles

Median preview time in ms, 5 to 10 runs.

| Style | Contrast slider | Size slider | Smallest size |
|---|---|---|---|
| Characters | 43.8 | 30.8 | 44.5 |
| ASCII Studio | 34.7 | 33.1 | 36.5 |
| Keycap | 27.7 | 44.9 | **54.9** |
| Block | 24.9 | 31.0 | 37.7 |
| Dots | 30.6 | 31.1 | 41.1 |
| Mixed | 31.1 | 33.3 | 41.2 |
| Braille | 28.4 | 37.7 | **103.0** |
| Cross | 27.6 | 32.3 | 38.0 |
| Diamond | 24.8 | 32.4 | 36.4 |
| Lines | 28.5 | 31.5 | 38.9 |
| Diagonal | 25.2 | 31.8 | 39.2 |

Export with Characters: 1x 44.7 ms, 4x 556.7 ms, drawing only. Only the two bold cells miss the 50 ms goal.
Braille measures eight points per cell, so its smallest size is the slowest.
