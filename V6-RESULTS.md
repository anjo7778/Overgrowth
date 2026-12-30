# V6 synthetic renderer evidence

[RC8 implementation](https://github.com/anjo7778/Overgrowth/commit/84c2106a41753dcf893d2b671d28ec5ed2e0e527) · [Hosted run](https://github.com/anjo7778/Overgrowth/actions/runs/52781227604) · [Artist handoff](V6-ART.md)

**Keep ordinary filtering in the installable mod.** Average model submission fell from 9.29 to 8.59 ms per frame with the candidate cache. Mean FPS was 8.005 for both pairs. Both cached p95 and p99 frame times exceeded both reference samples. RC9 confines the candidate to the development field harness. The renderer still bakes geometry once and retains the original distance cutoffs.

## Layer and contact checks

Both generated rigs passed 150 cases each. The tests selected full, body only, helmet over body, armor over body and full again at six distances including 24 and 48 blocks. They checked a generated 64 × 64 skin, the selected face list and order, finite transforms, the weapon socket and grounded intact or separated groups. The maximum measured socket discrepancy was 0.00000164 model units for each fixture. These are generic boxes.

| Full gear fixture | Near quads | Middle quads | Far quads |
| --- | --- | --- | --- |
| Trooper | 1,566 | 654 | 174 |
| Droid | 2,052 | 708 | 228 |

## Fixed-camera comparison

A paused roster kept all 100 + 100 units present. Each sample recorded 180 model draws and 111,540 submitted quads per frame, with 20 near, 90 middle and 70 far draws. Submitted quads need not all survive pixel occlusion. Each pass discarded 24 warm-up frames and measured 80 frames. Camera, models and gear stayed fixed. The hosted runner used AMD EPYC 9V74, llvmpipe LLVM 20.1.2, Sodium 0.8.13, Fast, 1920 × 1080, 6 chunks each, VSync off and a 120 FPS limit.

| Pass | Path | Model ms/frame | FPS | Frame p50 / p95 / p99 ms | TPS | Mean / p95 tick ms | Heap start / peak / end MiB |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | Reference | 9.375 | 8.02 | 123.12 / 134.27 / 146.16 | 20.05 | 3.33 / 6.28 | 893 / 1231 / 1231 |
| 2 | Cached | 8.530 | 8.03 | 122.31 / 146.87 / 151.43 | 19.98 | 3.34 / 6.21 | 1333 / 1670 / 1670 |
| 3 | Cached | 8.642 | 7.98 | 122.97 / 144.46 / 169.03 | 19.95 | 3.35 / 6.10 | 1771 / 1862 / 997 |
| 4 | Reference | 9.200 | 7.99 | 123.30 / 140.63 / 146.53 | 19.97 | 3.04 / 5.32 | 1098 / 1435 / 1435 |

The heap was 1,436 MiB after cleanup. These short windows include normal allocation and collection activity. They do not isolate cache memory or measure live AI. The separate legacy synthetic live Conquest checks produced 9.99 FPS dispersed and 9.80 FPS concentrated at 19.99 TPS. No private data, real character art or local hardware samples are included.
