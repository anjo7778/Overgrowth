# Sectorfall 1.0.0-rc3 · Campaign results

**Hosted tests passed. Real-model verification remains open.** [GitHub Actions run 52694036005](https://github.com/anjo7778/Overgrowth/actions/runs/52694036005) built [commit 9cfee68](https://github.com/anjo7778/Overgrowth/tree/9cfee688a2895d19ca0d4b2929595b662ecf4cc1). The JAR SHA-256 is `cdd250f88aff55ac7914e6b674f09d1a0720e365cf394be3b9599d5aa1118d21`.

## What changed with tuning

The integrated server stayed close to 20 TPS in all eight openings. The CPU software renderer struggled to draw hundreds of articulated units even with tuning. Every deployment started at **100 troopers and 400 droids**. Open combat ended the sampling window with 303–321 survivors. The city had 469–476 active units at that point, including replacements.

| Map | Baseline FPS | Tuned FPS | Baseline mean MSPT | Tuned mean MSPT |
| --- | ---: | ---: | ---: | ---: |
| Open | 2.15 | 3.65 | 21.92 | 20.60 |
| City | 2.10 | 3.55 | 19.80 | 20.17 |

Each value averages two trials. Model submission fell from 106 to 27 microseconds per draw in the open and from 100 to 19 in the city. Target selection took less time in both cases. City server tick time rose slightly. These samples do not establish an improvement to city simulation speed. There are too few rendered frames to estimate rare stutters reliably.

**Hardware limit.** The client used llvmpipe software rendering and synthetic box models. No valid conversion to a desktop GPU or the private models is available. The 60 FPS target at 1080p remains unverified. [Earlier 0.1.1 results](RESULTS.md) used different code, models and settings.

## Method

- GitHub-hosted Ubuntu 24.04, Intel Xeon 6975P-C, Java 21, Minecraft 1.21.1, NeoForge 21.1.262, TaCZ 1.2.0-hotfix2, converted SWB v1.9alpha, Gunsmith Lib 7.5.1 and LesRaisins Tactical Equipements 0.4.4. The dedicated server ran the packaged JAR. The instrumented client ran from the same commit with the test harness enabled.
- Sodium 0.8.13, llvmpipe (LLVM 20.1.2, 256 bits), 1920 × 1080, Fast graphics, six chunks each for render and simulation, 120 FPS cap, VSync off, audio muted and 4 GiB maximum Java heap. Fixed spectator view over a new peaceful Superflat world with seed 7262.
- The [field harness](https://github.com/anjo7778/Overgrowth/blob/9cfee68/src/field/java/dev/sectorfall/FieldTest.java) deployed each force paused for 30 ticks, sampled 200 ticks of combat and checked cleanup 39 ticks after clearing. Each map ran baseline, tuned, tuned, baseline. The baseline disabled detail filtering, slower retargeting in large fights, path reuse and reduced impact particles. Other gameplay rules stayed the same.
- Both maps used the same faction mix, equipment and client settings. The city has cover, objective movement and finite reinforcements. The open battle has no reserves. Compare within a map. Combat randomness and wall-clock weapon cooldowns vary between trials.

## Client frame times

The Shooters column counts distinct NPCs that fired. End counts active NPCs at the end of the sample, excluding reserves and bodies. Percentiles are frame durations.

| Trial | Start | End | Shots | Shooters | FPS | p50 ms | p95 ms | p99 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Open 1 · base | 500 | 321 | 1429 | 356 | 2.00 | 498.9 | 702.4 | 702.4 |
| Open 2 · tuned | 500 | 303 | 1448 | 371 | 3.50 | 284.1 | 341.0 | 352.7 |
| Open 3 · tuned | 500 | 308 | 1483 | 368 | 3.80 | 271.1 | 321.8 | 329.0 |
| Open 4 · base | 500 | 303 | 1542 | 383 | 2.29 | 455.0 | 507.3 | 513.8 |
| City 1 · base | 500 | 476 | 195 | 75 | 2.10 | 481.6 | 510.0 | 511.9 |
| City 2 · tuned | 500 | 471 | 180 | 66 | 3.50 | 277.4 | 322.1 | 332.9 |
| City 3 · tuned | 500 | 473 | 207 | 72 | 3.60 | 277.6 | 299.6 | 326.8 |
| City 4 · base | 500 | 469 | 202 | 76 | 2.10 | 477.4 | 557.0 | 565.2 |

## Integrated server and memory

MSPT measures milliseconds per tick. The heap samples cover the whole client JVM, including its integrated server. Garbage collection was automatic. These samples do not quantify native memory, video memory or long-term leaks.

| Trial | TPS | Mean MSPT | p95 MSPT | Heap start/peak/end (MiB) | After clear (MiB) |
| --- | ---: | ---: | ---: | ---: | ---: |
| Open 1 · base | 19.99 | 23.06 | 38.55 | 1830/1924/1434 | 1449 |
| Open 2 · tuned | 19.98 | 21.44 | 35.40 | 1642/1929/1100 | 1114 |
| Open 3 · tuned | 19.98 | 19.76 | 29.34 | 1309/1958/1873 | 1888 |
| Open 4 · base | 19.94 | 20.78 | 32.22 | 905/1980/1387 | 1402 |
| City 1 · base | 19.99 | 19.45 | 35.36 | 1610/1995/824 | 873 |
| City 2 · tuned | 19.99 | 20.85 | 35.67 | 1074/1978/1558 | 1591 |
| City 3 · tuned | 19.99 | 19.49 | 34.98 | 1794/1980/1077 | 1108 |
| City 4 · base | 19.97 | 20.15 | 30.76 | 1314/1967/1756 | 1795 |

## Timing by subsystem

Elapsed milliseconds per trial except for draw counts. The path timer covers navigation requests. The bullet timer includes impact handling and can overlap effects. The effects timer covers server particle dispatch. Model submission measures CPU work writing model geometry. It excludes pose computation, weapon rendering and GPU execution. Timers may overlap.

| Trial | Targets | Sight & lane | Paths | Bullets | Effects | Model submission | Draws |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Open 1 · base | 15.1 | 154.4 | 478.3 | 362.9 | 2.6 | 1001.4 | 9122 |
| Open 2 · tuned | 10.6 | 142.3 | 359.1 | 285.5 | 1.6 | 411.8 | 15387 |
| Open 3 · tuned | 10.2 | 127.1 | 354.2 | 242.6 | 1.7 | 432.1 | 16227 |
| Open 4 · base | 13.1 | 140.1 | 394.8 | 260.4 | 1.9 | 1025.2 | 10021 |
| City 1 · base | 15.6 | 97.8 | 263.2 | 60.9 | 0.4 | 1008.6 | 10016 |
| City 2 · tuned | 13.7 | 97.7 | 225.5 | 93.2 | 0.5 | 330.2 | 17471 |
| City 3 · tuned | 13.9 | 122.0 | 231.6 | 67.2 | 0.3 | 329.2 | 17538 |
| City 4 · base | 22.8 | 104.6 | 213.1 | 249.4 | 0.4 | 997.8 | 9956 |

All eight cleanups left the tracked troops, droids, corpses and projectiles empty with no active objective.

## Gameplay checks

| Environment | Evidence |
| --- | --- |
| Packaged server, stock TaCZ | An 8 vs 2 battle fired 57 shots and left eight survivors before clearing. |
| Packaged server, SWB | Blocked city placement and 501-unit requests were rejected. Both armies found paths to both sides of the central plaza. A different replacement block survived cleanup. |
| Packaged server, 25 vs 100 | Front had 441 shots, 84 survivors and 30.01 ms p95 ticks. City had 227 shots, 96 survivors and 9.73 ms p95 ticks. |
| Packaged server, 100 vs 400 city | 240 shots by 75 shooters, 472 survivors, 20.00 TPS and 21.57 ms p95 tick time. One tick exceeded 50 ms. |
| Packaged server, campaign | A 6,000-tick accelerated deadlock ended in a draw. Twelve deployment and clear cycles passed. A 1 vs 16 city campaign recorded droid victory by tick 500 with 75 shots. |
| Instrumented client | Player kit, enlistment, target eligibility, friendly damage filters, leaving, pause and cleanup passed. A 10 vs 40 open fight ended with seven troopers alive after 412 shots. |
| Instrumented objectives | Ties and empty points paused capture. Ownership changed from troopers to droids and back. Reopening the saved world restored control and the roster. An 8 vs 2 live hold ended in a trooper win. Base locking and twelve changes of front passed. |
| Instrumented city | A 12 vs 3 city battle reopened at tick 144 with 12 troopers, two droids, 20 shots and unchanged reserves. Troopers took all three points and completed the five-second hold after 46 shots. The campaign spent all three droid reserves. |

## Visual evidence still needed

The generated rigs passed 96 sampled poses each. Maximum joint gap was below 0.000005 model units, and maximum held-item origin error was below 0.000004. These checks compare transforms in synthetic skeletons. Neither the actual rifle meshes against private hands nor the private textures, animation quality, feet or armor clearance have been inspected. The hosted client also logged an unavailable narrator library and a Sodium warning about a third-party vertex writer. Their performance impact was not isolated.

See [character checks](RIG-CHECKS.md) and [release status](RELEASE.md) before treating this candidate as final.
