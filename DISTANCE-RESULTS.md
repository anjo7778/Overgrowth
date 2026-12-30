# Joint body and held-item trials

[Field code](https://github.com/anjo7778/Overgrowth/commit/276ee19271f4f294d0a5ac546d421c47daedf297) · [Passing GitHub run](https://github.com/anjo7778/Overgrowth/actions/runs/52800037234) · [Earlier cost isolation](CLIENT-COSTS.md) · [Remaining checks](RELEASE.md)

**Keep the playable RC10 renderer unchanged.** The combined experiment consistently improved frame times on generated actors. Final silhouettes, transitions, weapon contact, performance with finished art and sustained play still need verification. The test build did not publish another JAR.

This run used an AMD EPYC 9V45 and Sodium 0.8.13 with llvmpipe (LLVM 20.1.2, 256 bits). Compare settings within this run. RC10 used a different CPU. Neither software renderer measures an RTX 3070.

## Same formation

The camera saw 180 actors throughout. H and M denote humanoid and mechanical actors. The reference submitted 90 of each held weapon per frame. The distant trial kept 35 of each at full detail and replaced 55 of each. The isolated body change raised FPS by 17.6%, distant weapons by 34.2% and both together by **67.9%** relative to this run's reference. Body quads fell by 61.9%. The two paths share rendering resources, so individual changes do not add linearly.

| Mode | Full H/M | Prop H/M | Body / prop quads | Body ms | FPS | Frame p50/p95/p99 ms | TPS | Tick mean/p95 ms | Max sampled heap MiB |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FULL | 90/90 | 0/0 | 111540/0 | 7.37 | 9.68 | 101.11/117.24/147.08 | 20.02 | 3.18/5.78 | 2028 |
| LOD | 90/90 | 0/0 | 42510/0 | 3.42 | 11.38 | 85.57/102.61/124.33 | 20.01 | 3.26/6.17 | 2017 |
| DISTANT | 35/35 | 55/55 | 111540/3480 | 7.09 | 12.98 | 75.43/88.25/106.40 | 19.96 | 3.22/5.88 | 2025 |
| COMBINED | 35/35 | 55/55 | 42510/3480 | 3.39 | 16.25 | 60.39/70.07/82.80 | 19.98 | 3.27/5.97 | 1938 |

Differences below compare COMBINED against FULL within each four-window block. Lower times are better. Both frame tails improved in every combined block. The body-only case had a slower p99 in block one.

| Block | FPS change | Δ median ms | Δ p95 ms | Δ p99 ms |
| --- | --- | --- | --- | --- |
| 1 | +72.9% | -43.89 | -54.34 | -81.60 |
| 2 | +66.1% | -39.58 | -45.19 | -67.35 |
| 3 | +66.8% | -39.57 | -45.42 | -51.73 |
| 4 | +66.3% | -39.86 | -43.71 | -56.44 |

## Live combat

Each pair covers two 200-tick openings with full combat, after a 40-tick deployment. Controls ran first in dispersed matches and second in concentrated matches. Each layout has one pair. Results include reinforcements, casualties and differences in visibility. They cannot establish sustained performance at the starting population. The 100-per-side combined samples averaged 173.2 and 142.4 live combatants. In the concentrated trial at least 180 were alive for just 36 ticks.

| Team size | Layout | FPS change | Δ median ms | Δ p95 ms | Δ p99 ms | Δ mean tick ms |
| --- | --- | --- | --- | --- | --- | --- |
| 50 | dispersed | +42.1% | -18.60 | -20.30 | -14.10 | 0.26 |
| 50 | concentrated | +34.9% | -16.00 | -16.80 | -26.70 | 0.66 |
| 100 | dispersed | +57.2% | -34.90 | -28.20 | -25.10 | 0.77 |
| 100 | concentrated | +55.4% | -30.70 | -45.50 | -20.90 | 0.68 |

Server TPS stayed between 19.98 and 20.01. Mean server tick time increased in every live pair. The largest increase was 0.77 ms. The 50-per-side concentrated sample reached a higher heap peak with the candidate (2,016 vs 1,775 MiB). At 100 per side, all four peaks were within 8 MiB. This short test cannot distinguish persistent memory growth from collection timing.

| Start | Layout | Combined | End | Live avg/min/tick 60 | Ticks ≥90% | Frames | Shots | Prop H/M per frame | Body / prop quads per frame | FPS | Frame p50/p95/p99 ms | TPS | Tick mean/p95 ms | Heap MiB |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 50+50 | dispersed | false | 41+46 | 90.8/76/88 | 119 | 165 | 936 | 0/0 | 33364/0 | 16.53 | 60.00/74.80/81.40 | 19.99 | 9.33/17.10 | 1599/2016/1002 |
| 50+50 | dispersed | true | 42+41 | 91.1/77/89 | 131 | 233 | 963 | 27.6/28.3 | 19998/1789 | 23.49 | 41.40/54.50/67.30 | 19.98 | 9.59/16.30 | 1083/1759/1759 |
| 50+50 | concentrated | true | 31+29 | 63/37/56 | 23 | 217 | 499 | 24.7/21.5 | 28214/1509 | 21.78 | 45.60/56.70/66.30 | 20.00 | 7.28/13.50 | 1852/2016/1119 |
| 50+50 | concentrated | false | 37+26 | 67.5/38/57 | 24 | 160 | 528 | 0/0 | 50213/0 | 16.14 | 61.60/73.50/93.00 | 20.00 | 6.62/12.00 | 1209/1775/1775 |
| 100+100 | dispersed | false | 76+71 | 175/147/177 | 86 | 112 | 1410 | 0/0 | 64967/0 | 11.34 | 88.50/102.40/119.00 | 19.98 | 12.49/21.40 | 1902/2012/1688 |
| 100+100 | dispersed | true | 70+72 | 173.2/142/179 | 78 | 178 | 1465 | 53.5/50.5 | 35637/3358.3 | 17.83 | 53.60/74.20/93.90 | 19.99 | 13.26/22.50 | 1819/2007/1622 |
| 100+100 | concentrated | true | 45+48 | 142.4/86/159 | 36 | 167 | 806 | 60.3/57 | 45189/3846.6 | 16.80 | 57.80/73.80/105.50 | 20.01 | 10.24/17.80 | 1767/2004/1371 |
| 100+100 | concentrated | false | 40+47 | 138.1/86/153 | 29 | 107 | 808 | 0/0 | 90568/0 | 10.81 | 88.50/119.30/126.40 | 19.99 | 9.56/16.80 | 1509/2006/1075 |

Heap after cleanup in row order was 1,019 / 1,777 / 1,136 / 1,790 / 1,706 / 1,643 / 1,388 / 1,090 MiB. Fixed-formation cleanup reported 1,504 MiB.

## Appearance and alignment checks

- Both generated layered rigs passed 864 poses each, including 434 changing blends. The prop origin and three axes were checked against the item transform. Maximum blended socket error was below 0.000003 model units. Each rig passed 21 aim cases, 90 falling poses and 150 appearance and limb cases.
- Two NPCs shared the generated base skin. Helmet and armor could be removed independently. The player used its own renderer. Missing and invalid custom rigs took the fallback path. Removing a fully enclosing shell restored the covered box.
- The mechanical fixture retained an articulated neck and three two-segment digits per hand at 128 blocks. Scaling checks sampled both sides of the distance boundaries numerically. The weapon threshold test observed only two switches over a sequence that crossed and revisited the boundary.
- These checks establish transform and layer behavior. They cannot confirm that finished art looks correct, that the trigger and support hands contact a specific weapon surface, or that the swap is visually unobtrusive. See the [artist handoff](V6-ART.md).
- Campaign and Conquest regressions passed, including the stock and optional weapon checks, both server battle layouts, campaign reloads, player slots, stamina, roles, capture, outcomes, rematches, cleanup and fresh-world setup.

## Trial design

Use the same 1920 × 1080 Fast settings, six chunks of simulation and view distance, VSync off and 120 FPS cap throughout. The generated NPCs, camera, daylight, scheduled impacts and weapon pack stay fixed. The paused scene deploys 100 actors per side. Each of four blocks covers all four settings, with each setting occupying each position once across blocks. Discard 24 frames per window. Time the next 100. A window reports indices 50, 95 and 99 of its sorted frame intervals, so p99 here is the slowest measured frame. Report the arithmetic mean of the four window summaries alongside the individual windows.

- **FULL** uses the reference renderer, including its existing 24 and 48 block cutoffs and full TaCZ items.
- **LOD** changes body detail only. It keeps the reference through 12 blocks. Synthetic relief fades in bands at 12–14, 14–18, 28–32 and 56–64 blocks. Intact, fully equipped humanoid and mechanical fixtures have 110/150, 55/75, 25/35 and 19/28 cubes respectively at 14, 20, 45 and 90 blocks. The last tier protects joints and the mechanical neck and fingers. Only declared opaque test shells with strict same-bone containment can suppress an underlying box. Removing the gear restores it.
- **DISTANT** changes only the item drawing path. At 36 blocks the field client substitutes six or five original boxes for the respective items. Accent pieces fade to three shared structural boxes from 56 to 64 blocks. Once selected, the substitute remains until distance drops below 32 blocks. This prevents rapid switching on a boundary. It cannot guarantee a visually seamless model swap. The test restores the same client stack after each entity render and checks server equipment after the paused scene.
- **COMBINED** applies both changes. Injured and dying actors keep the reference path. All substitutions remain in the field harness. There is no production switch and no redistribution of third-party models.

Count right-hand transform submissions separately from replacement props. Body quads exclude the prop and full TaCZ geometry. Prop quads cover the replacements alone. Full item mesh complexity is unknown. Heap samples cover the integrated client and server JVM. Values show start, highest in-window observation and final read in MiB. Garbage collection and the last read can move them in either direction. No GPU memory measurement is available.

## Individual fixed-camera windows

| Pass | Mode | Frames | Particles | FPS | Frame p50/p95/p99 ms | TPS | Tick mean/p95 ms | Heap MiB |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 0 | FULL | 100 | 6076 | 9.20 | 105.92/125.96/159.42 | 19.97 | 3.65/6.61 | 1115/1547/1548 |
| 1 | LOD | 100 | 5236 | 10.69 | 89.02/117.58/164.12 | 20.00 | 3.77/6.74 | 1641/2017/797 |
| 2 | COMBINED | 100 | 3528 | 15.91 | 62.03/71.62/77.82 | 20.05 | 3.45/6.19 | 861/1122/1123 |
| 3 | DISTANT | 100 | 4396 | 12.79 | 76.90/87.15/107.41 | 19.96 | 3.47/6.19 | 1193/1493/1493 |
| 4 | LOD | 100 | 4900 | 11.45 | 84.96/101.73/118.57 | 19.92 | 3.20/6.08 | 1580/1958/1959 |
| 5 | DISTANT | 100 | 4284 | 13.07 | 75.34/86.17/99.01 | 19.99 | 3.11/5.51 | 808/1104/1105 |
| 6 | FULL | 100 | 5740 | 9.78 | 99.96/114.59/144.38 | 20.05 | 3.01/5.41 | 1201/1617/1617 |
| 7 | COMBINED | 100 | 3444 | 16.24 | 60.38/69.40/77.03 | 19.97 | 3.35/5.98 | 1679/1938/1938 |
| 8 | DISTANT | 100 | 4284 | 13.11 | 75.06/83.83/105.54 | 19.93 | 3.15/5.99 | 2010/2025/1059 |
| 9 | COMBINED | 100 | 3388 | 16.43 | 59.77/68.66/90.39 | 19.87 | 3.28/6.02 | 1121/1374/1377 |
| 10 | LOD | 100 | 4788 | 11.64 | 84.22/95.93/107.87 | 20.02 | 3.12/5.99 | 1464/1837/1837 |
| 11 | FULL | 100 | 5684 | 9.85 | 99.34/114.08/142.12 | 20.00 | 3.17/5.53 | 1936/2028/1085 |
| 12 | COMBINED | 100 | 3416 | 16.41 | 59.36/70.61/85.97 | 20.02 | 2.99/5.68 | 1150/1406/1407 |
| 13 | FULL | 100 | 5684 | 9.87 | 99.22/114.32/142.41 | 20.04 | 2.89/5.57 | 1501/1914/1915 |
| 14 | DISTANT | 100 | 4312 | 12.96 | 74.40/95.84/113.63 | 19.95 | 3.14/5.82 | 1990/2016/1041 |
| 15 | LOD | 100 | 4760 | 11.75 | 84.07/95.18/106.76 | 20.09 | 2.95/5.86 | 1130/1502/1502 |
