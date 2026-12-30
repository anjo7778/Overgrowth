# Conquest length and infantry AI

[Player guide](CONQUEST.md) · [Initial build](https://github.com/anjo7778/Overgrowth/commit/29bd6075799159d5f1d65265dac4799f1e038560) · [Field harness](https://github.com/anjo7778/Overgrowth/commit/6fbe71025c62d71dd7652c69b21e55888a1ffb30) · [Wave and scoring fix](https://github.com/anjo7778/Overgrowth/commit/5068a6c6bbdaa1eaf412327ac815974d16df7c76) · [Cover adjustment](https://github.com/anjo7778/Overgrowth/commit/23eab023920936c2311a0bb3918378a429d508db)

## Live scores

6/16 target rounds completed on GitHub-hosted Ubuntu runners. Every listed target round has a natural result and a successful fresh rematch and cleanup check. Standard defaults to 50 per team and remains selected when the size changes to 100. All four new lengths end on ticket depletion. RC12 scoring retains the original timeout. A separate test watchdog fails a stalled trial without awarding victory.

| Team size | Length | Completed | Median | Range | Control / casualty % | Captures | Recaptures | Winners | Empty seconds | TPS |
|---:|---|---:|---:|---|---|---|---|---|---:|---|
| 50 | RC12 | 2 | 0m50s | 0m47s–0m53s | 3.36 / 96.64 | 4/6 | 0/1 | Blue/Orange | 0 | 19.99/19.99 |
| 50 | QUICK | 2 | 4m56s | 4m52s–5m00s | 67.78 / 32.22 | 23/26 | 18/21 | Blue/Blue | 0 | 19.99/20.00 |
| 50 | STANDARD | 2 | 14m29s | 14m22s–14m36s | 67.99 / 32.01 | 59/51 | 54/46 | Orange/Orange | 0 | 20.00/20.00 |
| 100 | RC12 | 2 | 0m50s | 0m50s–0m50s | 1.45 / 98.55 | 6/5 | 1/0 | Orange/Orange | 0 | 20.00/20.00 |
| 100 | QUICK | 2 | 9m30s | 9m24s–9m36s | 67.68 / 32.32 | 20/26 | 15/21 | Orange/Orange | 0 | 20.00/20.00 |

Time uses 20 game ticks per second, rounded to whole seconds for this table. The two runs per row use unit seeds 711 and 712 in that order. Percentages pool actual losses across both teams and both runs. Captures include the first five neutral objectives. Recaptures require changing an owned sector. Empty seconds sum the ticks with either roster empty. Blue starts at A, orange at G. Small samples describe these matches only.

## Playable RC13

[Runner artifact](https://github.com/anjo7778/Overgrowth/actions/runs/52825197180/artifacts/18271962875) · [Package and player checks](https://github.com/anjo7778/Overgrowth/actions/runs/52825197180/job/163520675928). The archive contains only the Sectorfall JAR and expires 6 January 2027. All 48 production classes matched the field build. The JAR SHA-256 is `1a5c43e71d792ecabe11c3f4b64d51df97110cc1e1c154b07289a4b8c8327f8f`.

The automated player selected 50 Quick and coordinated AI, deployed as heavy, died, returned as marksman and played through a defeat at 5,805 ticks (0–494). All seven sectors were visited, 15 captures occurred and the player recorded 40 deaths. The rematch reset the field with the same settings. Quitting and reopening kept inventory with no lingering match or forced chunks. A second title launch used 100 Standard and exercised exit after a forced death. This player path is separate from the unmodified AI-only score trials. It exercises controls and lifecycle, without measuring human skill or enjoyment.

### Mirrored checks with coordinated AI

Each entry is an independent pass on the integrated server. Drills use controlled opposition, increased durability and actual TaCZ shooting. Times are game ticks. The command test injects casualty and ticket conditions. The cover test uses a two-block stone wall created only in a disposable arena.

| Behavior | Blue | Orange |
|---|---|---|
| Neutral under fire | Entered 146, captured 205, stayed 21 | Entered 150, captured 209, stayed 21 |
| Enemy sector under fire | Entered 151, captured 210, stayed 21 | Entered 151, captured 210, stayed 21 |
| Contested defense | Held 130/130, dealt 372.6 | Held 130/130, dealt 360 |
| Reinforce | 2/2 arrived, first 206, donors kept 2 each | 2/2 arrived, first 223, donors kept 2 each |
| Break pursuit | Broke at 1, returned 59, dealt 414 | Broke at 1, returned 59, dealt 180 |
| Commander allocation | 4 → 6 → 7 home defenders | 4 → 6 → 7 home defenders |
| Overwatch | 2 covering shots, captured by 187 | 2 covering shots, captured by 192 |
| Physical cover | Sight blocked at 53, peek at 85, subsequent damage 31.05 | Sight blocked at 53, peek at 83, subsequent damage 36 |

The initial tests showed guards stopping short of shelter. The adjustment uses collision-checked movement for the last 3.25 blocks. After the wall drill, a separate loss-of-all-points test deployed 16 safe replacements per side and refused rear deployment at zero tickets. Controlled command-round tests also exercised both winners, draw, contested capture, class selection, unsafe spawns, rematch and cleanup.

Both 50 long pairs and all three longer 100 pairs are still running. See the job links in the method below.

### Rules and independent calibration

The server creates a fresh immutable settings record before deployment. A rematch reuses the settings with new mutable rules. At 50 and 100 per team, each qualifying sector costs the opposing team 8 or 16 tickets every 40 ticks. A lead adds 4 or 8 per interval, capped at seven sectors of drain. Only points held for at least 40 ticks qualify. An ownership change resets this hold. A casualty costs two tickets. Initial pools are 21 or 42 times the selected target in seconds. Final charges are clipped to the remaining balance. Holding three each therefore drains both sides even without kills. At seven to zero the losing side pays the cap while the leading side pays no sector drain.

[Standalone Java verification](https://github.com/anjo7778/Overgrowth/actions/runs/52825197180/job/163520675136) runs without Minecraft. For each size and side it checks a 30-death disadvantage overcome by control, a tied three-point hold with exact simultaneous depletion, a reversal after 400 ticks and a full sweep at the cap. The following simulation uses nine synthetic occupancy and casualty sequences per cell, calibrated with pilot attrition. Seconds are minimum, median and maximum. These are forecasts only.

```text
SIM size=50 length=STANDARD pool=18900 n=9 seconds=800/864/930 control=69.13% casualty=30.87%
SIM size=50 length=EXTENDED pool=37800 n=9 seconds=1640/1730/1824 control=69.12% casualty=30.88%
SIM size=50 length=MARATHON pool=75600 n=9 seconds=3273/3516/3664 control=69.19% casualty=30.81%
SIM size=50 length=QUICK pool=6300 n=9 seconds=262/280/294 control=69.03% casualty=30.97%
SIM size=100 length=STANDARD pool=63000 n=9 seconds=1381/1452/1517 control=69.26% casualty=30.74%
SIM size=100 length=EXTENDED pool=113400 n=9 seconds=2460/2626/2744 control=69.32% casualty=30.68%
SIM size=100 length=MARATHON pool=226800 n=9 seconds=4894/5258/5526 control=69.34% casualty=30.66%
SIM size=100 length=QUICK pool=25200 n=9 seconds=529/568/614 control=69.07% casualty=30.93%
```

### Hosted method

- [Initial paired tests](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395) · [Revised Quick, 50 Standard and 100 AI](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334) · [50 long trials](https://github.com/anjo7778/Overgrowth/actions/runs/52824285330) · [100 long trials](https://github.com/anjo7778/Overgrowth/actions/runs/52825197180). Each job link below is independent. Earlier package checks caught cover failures, even when field jobs passed.
- Flat title map, world seed 7262, frozen daylight at 1000, seven points, opposing bases and five neutral sectors. Full matches use live bots with an overhead spectator. No score or casualty injection. Unit deployment timers and combat RNG are seeded by side and spawn sequence. Entity IDs, engine timing and TaCZ cooldowns can vary. Separate player tests use a participant.
- Scoring uses RC12 AI throughout. Matched AI tests use RC12 scoring throughout, alternating the order for the second seed and reversing the starting order between sizes. Normal AI matches end naturally. Separate sustained tests raise health and refill it every five ticks to maintain both complete rosters. Their 35 seconds include five seconds of warmup. They test load only. Both updated AI jobs also discard an initial 220-tick combat warmup.
- 1920 × 1080, Sodium 0.8.13, software OpenGL llvmpipe, fallback bodies, TaCZ and a temporary converted pack. Camera (0.5, −14, 0.5), pitch 90°, graphics fast, view and simulation distances 6, entity distance scale 2, FOV option 0.5, cap 120, VSync off. Performance samples exclude the first 100 ticks of every battle. Visible counts are live fighter render callbacks per frame. Memory is used JVM heap. These results cannot establish target GPU performance or private model quality.
- Each dedicated long job selects a unique mode, size and pair in `ci/study.txt`. To repeat only a missed cell, list that cell alone on the campaign branch and include the [study-only] marker in the commit message. The plan rejects duplicates and runs a standalone rules simulation before field jobs. Runner data and dependencies are temporary. Only a successful package job archives the mod.

### Calibration failures

Both initial 50 Quick matches missed the territory target. Both 100 Quick matches lost the opposing force before the result. The 100 configuration initially admitted only 16 replacements per four seconds. After the change the cap scales to 32 at 100. Both teams also have safe rear entry outside all rings when no regular spawn passes clearance. Command worlds keep the prior behavior. The 50 benchmark keeps the 16 cap, and the revised 100 comparison applies the same 32 cap to both AI versions and scoring variants.

| Job | Size | Length | AI | Seed | Ending | Seconds | Held / casualty tickets | Control % | Deaths | Captures / flips | Lead changes | Time empty (s) | Rear spawns |
|---|---:|---|---|---:|---|---:|---:|---:|---|---|---:|---:|---|
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053683) | 50 | QUICK | RC12 | 711 | Blue | 332.95 | 7014 / 4370 | 61.61 | 1099/1086 | 33 / 28 | 20 | 0 | – |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053565) | 50 | QUICK | RC12 | 712 | Draw | 330 | 7012 / 4388 | 61.51 | 1124/1070 | 29 / 24 | 19 | 0 | – |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053684) | 100 | QUICK | RC12 | 711 | Blue | 532 | 18589 / 2524 | 88.05 | 574/688 | 11 / 6 | 5 | 371.9 | – |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053617) | 100 | QUICK | RC12 | 712 | Orange | 574 | 20243 / 5384 | 78.99 | 1411/1281 | 12 / 7 | 5 | 235.3 | – |

| Job | Size | Seed | AI | Live / drawn | TPS | Tick ms mean / p95 | FPS | Frame ms p50 / p95 / p99 | Heap MiB start / peak / end | Paths / peak per tick | Queue delay ticks mean / p95 / max |
|---|---:|---:|---|---|---:|---|---:|---|---|---|---|
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053683) | 50 | 711 | RC12 QUICK | 85.51 / 85.11 | 20.00 | 11.226/19.774 | 13.67 | 71.26/89.76/107.22 | 904/1793/857 | 17898 / 44 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053565) | 50 | 712 | RC12 QUICK | 85.69 / 85.16 | 20.00 | 13.172/24.001 | 9.52 | 101.63/129.26/164.33 | 1056/1661/1296 | 17268 / 42 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053684) | 100 | 711 | RC12 QUICK | 106.54 / 104.37 | 20.00 | 7.944/16.226 | 12.46 | 73.34/108.91/142.60 | 935/1966/889 | 16758 / 42 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502053617) | 100 | 712 | RC12 QUICK | 110.30 / 108.65 | 20.00 | 12.147/24.162 | 8.37 | 116.10/144.56/193.83 | 1025/2018/1675 | 27096 / 39 | 0.00 / 0 / 0 |

### Retuned full matches

| Job | Size | Length | AI | Seed | Ending | Seconds | Held / casualty tickets | Control % | Deaths | Captures / flips | Lead changes | Time empty (s) | Rear spawns |
|---|---:|---|---|---:|---|---:|---:|---:|---|---|---:|---:|---|
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056720) | 50 | QUICK | RC12 | 711 | Blue | 292 | 8232 / 3908 | 67.81 | 962/992 | 23 / 18 | 15 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056716) | 50 | QUICK | RC12 | 712 | Blue | 300 | 8380 / 3990 | 67.74 | 995/1000 | 26 / 21 | 20 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056686) | 50 | STANDARD | RC12 | 711 | Orange | 862 | 24912 / 11740 | 67.97 | 2942/2928 | 59 / 54 | 47 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056634) | 50 | STANDARD | RC12 | 712 | Orange | 876 | 25416 / 11956 | 68.01 | 2986/2992 | 51 / 46 | 39 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056638) | 100 | QUICK | RC12 | 711 | Orange | 564 | 32872 / 15672 | 67.72 | 3968/3868 | 20 / 15 | 17 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056663) | 100 | QUICK | RC12 | 712 | Orange | 576 | 33480 / 16008 | 67.65 | 4060/3944 | 26 / 21 | 22 | 0 | 0/0 |

| Job | Size | Seed | AI | Live / drawn | TPS | Tick ms mean / p95 | FPS | Frame ms p50 / p95 / p99 | Heap MiB start / peak / end | Paths / peak per tick | Queue delay ticks mean / p95 / max |
|---|---:|---:|---|---|---:|---|---:|---|---|---|---|
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056720) | 50 | 711 | RC12 QUICK | 84.89 / 84.47 | 19.99 | 10.117/17.845 | 14.49 | 67.07/84.67/105.45 | 1408/2289/1127 | 15621 / 41 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056716) | 50 | 712 | RC12 QUICK | 85.70 / 85.25 | 20.00 | 9.967/18.364 | 11.77 | 82.47/103.99/126.81 | 1464/1865/1695 | 16239 / 45 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056686) | 50 | 711 | RC12 STANDARD | 85.89 / 85.49 | 20.00 | 13.388/24.665 | 11.64 | 84.20/103.46/118.69 | 1806/1943/1564 | 46436 / 46 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056634) | 50 | 712 | RC12 STANDARD | 85.50 / 85.11 | 20.00 | 14.342/26.143 | 9.18 | 107.24/126.08/150.54 | 1454/1953/1349 | 45792 / 45 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056638) | 100 | 711 | RC12 QUICK | 170.81 / 169.76 | 20.00 | 15.667/26.280 | 10.03 | 97.51/122.66/147.84 | 1732/2064/1257 | 61355 / 71 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056663) | 100 | 712 | RC12 QUICK | 171.00 / 169.88 | 20.00 | 13.117/24.076 | 8.72 | 113.15/134.17/158.53 | 883/2030/1407 | 62551 / 73 | 0.00 / 0 / 0 |

### AI comparisons

Both comparisons use the revised wave capacity, rear lanes and an extra warmup. Both tests use flat open terrain. The separate pressure drills supply real blocks.

| Job | Size | Length | AI | Seed | Ending | Seconds | Held / casualty tickets | Control % | Deaths | Captures / flips | Lead changes | Time empty (s) | Rear spawns |
|---|---:|---|---|---:|---|---:|---:|---:|---|---|---:|---:|---|
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | RC12 | RC12 | 711 | Blue | 53 | 1 / 288 | 0.35 | 139/149 | 4 / 0 | 0 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | RC12 | Coord | 711 | Orange | 49.05 | 14 / 268 | 4.96 | 137/131 | 5 / 0 | 1 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | RC12 | Coord | 712 | Orange | 46.8 | 15 / 253 | 5.60 | 139/114 | 6 / 1 | 1 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | RC12 | RC12 | 712 | Orange | 47.35 | 18 / 259 | 6.50 | 137/122 | 6 / 1 | 1 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | RC12 | Coord | 711 | Orange | 47.4 | 11 / 530 | 2.03 | 290/240 | 5 / 0 | 2 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | RC12 | RC12 | 711 | Orange | 50.25 | 14 / 566 | 2.41 | 290/276 | 6 / 1 | 2 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | RC12 | RC12 | 712 | Orange | 50.35 | 3 / 588 | 0.51 | 300/288 | 5 / 0 | 2 | 0 | 0/0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | RC12 | Coord | 712 | Orange | 48.65 | 4 / 567 | 0.70 | 296/271 | 5 / 0 | 1 | 0 | 0/0 |

| Job | Size | Seed | AI | Live / drawn | TPS | Tick ms mean / p95 | FPS | Frame ms p50 / p95 / p99 | Heap MiB start / peak / end | Paths / peak per tick | Queue delay ticks mean / p95 / max |
|---|---:|---:|---|---|---:|---|---:|---|---|---|---|
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 711 | RC12 RC12 | 85.54 / 84.76 | 19.99 | 10.075/19.466 | 11.52 | 83.76/107.85/118.42 | 1178/1866/1660 | 2540 / 23 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 711 | Coord RC12 | 87.13 / 86.68 | 20.00 | 9.048/16.900 | 11.35 | 84.45/108.83/124.41 | 754/1921/757 | 2479 / 7 | 0.17 / 1 / 4 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 712 | Coord RC12 | 85.78 / 85.71 | 20.00 | 8.650/15.609 | 12.15 | 80.35/97.69/108.18 | 1007/1899/857 | 2486 / 7 | 0.19 / 2 / 5 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 712 | RC12 RC12 | 85.80 / 85.74 | 19.99 | 8.638/15.976 | 12.20 | 79.87/97.92/111.41 | 1106/1897/989 | 2468 / 32 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 711 | Coord load | 100.00 / 100.00 | 20.00 | 8.409/14.732 | 12.67 | 76.72/92.50/98.44 | 1240/1885/1872 | 1240 / 7 | 0.26 / 2 / 4 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 711 | RC12 load | 100.00 / 100.00 | 20.00 | 8.542/15.227 | 12.60 | 76.53/97.11/111.55 | 932/1872/1566 | 1207 / 19 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 712 | RC12 load | 100.00 / 100.00 | 20.01 | 7.857/14.338 | 12.80 | 76.33/89.53/97.52 | 1816/1875/1205 | 1334 / 22 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52826035152/job/163523634341) | 50 | 712 | Coord load | 100.00 / 100.00 | 20.00 | 7.914/13.389 | 12.67 | 76.48/92.99/106.77 | 1454/1894/858 | 1391 / 7 | 0.23 / 2 / 4 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 711 | Coord RC12 | 170.42 / 168.94 | 19.99 | 13.221/23.476 | 10.00 | 95.48/126.89/149.92 | 1478/1949/963 | 5201 / 13 | 0.17 / 1 / 6 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 711 | RC12 RC12 | 174.13 / 173.31 | 20.00 | 12.366/21.567 | 10.25 | 95.21/115.70/127.09 | 1423/1929/1051 | 5515 / 51 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 712 | RC12 RC12 | 173.58 / 172.53 | 20.00 | 11.977/20.358 | 10.10 | 96.53/122.34/145.76 | 1510/1886/1178 | 5146 / 48 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 712 | Coord RC12 | 171.66 / 170.65 | 20.00 | 11.052/19.165 | 10.45 | 94.58/111.38/128.53 | 1633/1919/967 | 5130 / 13 | 0.19 / 1 / 6 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 711 | RC12 load | 200.00 / 200.00 | 20.00 | 12.518/22.865 | 9.73 | 98.30/124.80/164.89 | 1424/1916/1130 | 2926 / 37 | 0.00 / 0 / 0 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 711 | Coord load | 200.00 / 200.00 | 20.00 | 11.384/20.083 | 10.20 | 95.59/111.38/132.50 | 1584/1908/1264 | 2992 / 13 | 0.31 / 2 / 6 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 712 | Coord load | 200.00 / 200.00 | 20.00 | 10.934/19.471 | 10.47 | 93.10/109.00/129.75 | 1727/1902/1334 | 3011 / 13 | 0.26 / 2 / 6 |
| [job](https://github.com/anjo7778/Overgrowth/actions/runs/52822344334/job/163511056738) | 100 | 712 | RC12 load | 200.00 / 200.00 | 20.00 | 11.027/20.250 | 10.43 | 93.34/108.66/124.60 | 1796/1894/1556 | 2840 / 40 | 0.00 / 0 / 0 |

Paths count navigation requests issued by the mod. Delay is extra ticks in the FIFO beyond the next flush. The coordinated cap is 7 per tick at 50 and 13 at 100. Peak, drops, wait distributions and time spent issuing paths appear in the PATH lines, with per-side command counters under PLANS. RC12 keeps immediate path requests. The coordinated option stays experimental.

The [first 50 test](https://github.com/anjo7778/Overgrowth/actions/runs/52819692395/job/163502054201) showed a small p95 tick cost increase under sustained load. After the additional warmup and revised deployment, the effect did not repeat. With all 100 fighters visible, the two p95 tick costs moved from 15.23 and 14.34 ms to 14.73 and 13.39 ms. With all 200 visible they moved from 22.87 and 20.25 to 20.08 and 19.47 ms. Both sustained loads stayed close to 20 TPS. The frame-time tails still vary by trial. At 100 per side the first normal coordinated p99 frame was 149.92 ms against 127.09 ms on RC12, while the second pair went the opposite way. There is no consistent frame-rate win in these samples. Orange won all four normal coordinated matches with legacy scoring. Two seeds per size cannot establish faction balance. Retain RC12 as the AI default.

### Sector holds

Each line shows team size, length, AI, seed, seconds with orange ahead / tied / blue ahead, then seconds held for A–G by blue and A–G by orange. These count actual ownership from capture, including the two-second qualifying period. HOLDS in each linked job includes the first 18 events in tick, sector, owner order.

```text
50 · RC12 · RC12 · 711 · 0 / 51.25 / 1.75 · 53 / 43.25 / 43.85 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 43.4 / 41.95 / 53
50 · RC12 · Coord · 711 · 25.95 / 21.55 / 1.55 · 49.05 / 39.35 / 39.85 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 25.95 / 39.3 / 38.3 / 49.05
50 · RC12 · Coord · 712 · 22.45 / 17.3 / 7.05 · 46.8 / 36.95 / 37.7 / 5.05 / 0 / 0 / 0 / 0 / 0 / 0 / 22.45 / 37.05 / 35.6 / 46.8
50 · RC12 · RC12 · 712 · 25.5 / 12.35 / 9.5 · 47.35 / 37.15 / 37.9 / 8.1 / 0 / 0 / 0 / 0 / 0 / 0 / 25.5 / 37.35 / 36.3 / 47.35
100 · RC12 · Coord · 711 · 20.15 / 26.4 / 0.85 · 47.4 / 38.3 / 38.25 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 20 / 38.45 / 37.4 / 47.4
100 · RC12 · RC12 · 711 · 20.05 / 22.15 / 8.05 · 50.25 / 40.45 / 41.25 / 8.05 / 0 / 0 / 0 / 0 / 0 / 0 / 19.65 / 41.6 / 40.5 / 50.25
100 · RC12 · RC12 · 712 · 0.4 / 43.3 / 6.65 · 50.35 / 41.5 / 40.55 / 6.3 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 41.15 / 40.95 / 50.35
100 · RC12 · Coord · 712 · 8.15 / 40.1 / 0.4 · 48.65 / 39.1 / 39.55 / 0 / 0 / 0 / 0 / 0 / 0 / 0 / 8.15 / 39.1 / 39.15 / 48.65
50 · QUICK · RC12 · 711 · 116.6 / 21 / 154.4 · 292 / 282.2 / 282.55 / 149.1 / 0 / 25.35 / 0 / 0 / 0 / 0 / 120.3 / 282.15 / 255.6 / 292
50 · QUICK · RC12 · 712 · 130.95 / 24.6 / 144.45 · 300 / 289.95 / 290.95 / 142.85 / 17.35 / 0 / 0 / 0 / 0 / 0 / 130.95 / 272.95 / 289 / 300
50 · STANDARD · RC12 · 711 · 502.4 / 21.5 / 338.1 · 862 / 824.85 / 831.95 / 357.9 / 0 / 10.95 / 0 / 0 / 27.35 / 20.6 / 481 / 852.15 / 840 / 862
50 · STANDARD · RC12 · 712 · 463.3 / 22.75 / 389.95 · 876 / 865.95 / 842.5 / 385.75 / 29.5 / 0 / 0 / 0 / 0 / 24 / 466.3 / 836.8 / 864.95 / 876
100 · QUICK · RC12 · 711 · 343.4 / 22.5 / 198.1 · 564 / 555.05 / 554.55 / 197.8 / 0 / 0 / 0 / 0 / 0 / 0 / 343.15 / 555.3 / 554.25 / 564
100 · QUICK · RC12 · 712 · 307.45 / 18.35 / 250.2 · 576 / 567.05 / 566.5 / 249.9 / 0 / 0 / 0 / 0 / 0 / 0 / 307.35 / 566.75 / 566.6 / 576
```
