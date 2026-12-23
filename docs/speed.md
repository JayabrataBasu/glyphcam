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

## Milestone 2: tile styles (2026-12-23, on the phone)

Median and worst time to redraw the preview, 1440 px.

```
pixel contrast slider              median   45.1 ms  worst   66.5 ms  memory  236 MB
pixel size slider                  median   39.0 ms  worst   53.9 ms  memory  238 MB
pixel smallest size                median   79.2 ms  worst  143.9 ms  memory  232 MB
mosaic contrast slider             median   38.4 ms  worst   46.8 ms  memory  235 MB
mosaic size slider                 median   50.7 ms  worst   86.7 ms  memory  238 MB
mosaic smallest size               median   68.1 ms  worst   97.3 ms  memory  231 MB
lego contrast slider               median   52.4 ms  worst   95.8 ms  memory  235 MB
lego size slider                   median   54.3 ms  worst   93.3 ms  memory  238 MB
lego smallest size                 median   68.9 ms  worst   92.0 ms  memory  248 MB
3d contrast slider                 median   55.8 ms  worst   77.0 ms  memory  252 MB
3d size slider                     median   84.8 ms  worst  177.1 ms  memory  225 MB
3d smallest size                   median  110.1 ms  worst  124.5 ms  memory  246 MB
hexmosaic contrast slider          median   75.4 ms  worst  101.4 ms  memory  223 MB
hexmosaic size slider              median   70.3 ms  worst   89.7 ms  memory  230 MB
hexmosaic smallest size            median  118.3 ms  worst  122.8 ms  memory  243 MB
ledmatrix contrast slider          median   58.3 ms  worst   71.2 ms  memory  248 MB
ledmatrix size slider              median   61.1 ms  worst   68.7 ms  memory  250 MB
ledmatrix smallest size            median   74.8 ms  worst   81.3 ms  memory  231 MB
disco contrast slider              median   51.1 ms  worst   62.6 ms  memory  235 MB
disco size slider                  median   39.4 ms  worst   44.3 ms  memory  238 MB
disco smallest size                median  100.7 ms  worst  104.2 ms  memory  235 MB
hexhalftone contrast slider        median   79.0 ms  worst   84.6 ms  memory  242 MB
hexhalftone size slider            median   82.8 ms  worst  111.4 ms  memory  247 MB
hexhalftone smallest size          median  186.3 ms  worst  209.3 ms  memory  251 MB
export 1x                          median   56.5 ms  worst   65.5 ms  memory  263 MB
export 4x                          median  899.3 ms  worst  995.4 ms  memory  530 MB
```
