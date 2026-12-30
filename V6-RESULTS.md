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

## RC9 field-only rerun

[RC9 source](https://github.com/anjo7778/Overgrowth/commit/73fbd23b2f20cb7271e8a36118483189c4952b42) · [Hosted run](https://github.com/anjo7778/Overgrowth/actions/runs/52784215889)

The candidate now lives exclusively in the field harness and stores the selected arrays in a per-rig identity map. This follow-up used AMD EPYC 7763 and retained the same display settings, formation, tier counts and 111,540 submitted quads per frame. Both 150-case synthetic checks passed again.

| Pass | Path | Model ms/frame | FPS | Frame p50 / p95 / p99 ms | TPS | Mean / p95 tick ms | Heap start / peak / end MiB |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | Reference | 13.440 | 6.33 | 156.18 / 171.38 / 183.70 | 20.02 | 3.95 / 6.87 | 1637 / 2050 / 777 |
| 2 | Cached | 9.112 | 6.51 | 151.09 / 173.53 / 184.16 | 20.00 | 3.57 / 6.49 | 905 / 1320 / 1320 |
| 3 | Cached | 9.126 | 6.53 | 151.25 / 171.09 / 180.82 | 19.99 | 3.50 / 6.43 | 1446 / 1861 / 1861 |
| 4 | Reference | 12.590 | 6.34 | 155.66 / 179.76 / 217.18 | 19.98 | 3.65 / 6.54 | 1988 / 2051 / 1111 |

The cached pair averaged 6.52 FPS versus 6.34 for the reference pair on this runner. The earlier run showed no average FPS gain and higher tail latency. Keep the experiment out of the shipped renderer pending a consistent improvement. Cleanup completed at 1,113 MiB heap.
