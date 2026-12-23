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
