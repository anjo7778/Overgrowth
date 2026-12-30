# RC4 · Campaign and renderer results

**The hosted suite passed. Final 1.0 acceptance remains open.** [Build 52763727586](https://github.com/anjo7778/Overgrowth/actions/runs/52763727586) tested [49eecbd](https://github.com/anjo7778/Overgrowth/commit/49eecbdba0b0b6c92c1289e74f9739fb4f0ae68c). The packaged mod declares the same version as the filename. SHA-256 for `sectorfall-1.0.0-rc4.jar` is `95972f649b45471c572d73078e85fee40f3215d252042337237890a37a7f0441`.

## Renderer checks

Rifle rotation now uses the head’s yaw convention. The shoulders turn with the raised weapon. Falling rigs use their transformed cube corners to find the floor, with separate support for a detached limb. Settled bodies stop showing the damage tint.

The [client checks](https://github.com/anjo7778/Overgrowth/blob/49eecbd/src/field/java/dev/sectorfall/BlendCheck.java) used generated box rigs. Each rig passed 96 joint poses, 864 transition samples and 434 comparisons against premixed inputs. Pace, aim, recoil and weapon service all affected the pose. Both rigs had zero measured mismatch at ordinary tick boundaries. The first death step uses a separate displacement limit.

| Generated rig | Head parent | Aim samples | Max forward vector error | Fall samples | Max contact error | Max falling socket error |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| Trooper | Torso | 21 | 0.000000179 | 90 | 0.001224 | 0.00000234 |
| Droid | Neck | 21 | 0.000000179 | 90 | 0.001250 | 0.00000240 |

Each aim series combines seven horizontal angles including wraparound with three elevations. The fall series samples 18 times for the intact body and each of four displaced limb groups. Contact and socket distances are in model units on a flat floor. These checks cover transforms before TaCZ draws the mesh. Actual finger placement, rifle contact, tint, armor clearance, planted feet and visual transitions still require inspection. See [release checks](RELEASE.md).

## 500-unit comparison

All eight battles began with **100 troopers and 400 droids**. The fixed camera observed 200 simulation ticks per trial after 30 paused ticks. Each map used baseline, tuned, tuned, baseline. Tuning enables small-face filtering at distance, less frequent targeting for large groups, navigation reuse and fewer impact particles. Every trial includes the RC4 renderer corrections.

| Map | Mean baseline FPS | Mean tuned FPS | Mean baseline MSPT | Mean tuned MSPT | Tuned end population |
| --- | ---: | ---: | ---: | ---: | ---: |
| Open | 2.05 | 3.40 | 22.51 | 22.18 | 313–326 |
| City | 1.85 | 3.50 | 19.81 | 19.73 | 464–471 |

The integrated server held 19.98–19.99 TPS with tuning. Model submission averaged 103 to 24 microseconds per draw in the open and 99 to 16 in the city, comparing baseline with tuning. Open p95 tick time increased on average, while city p95 decreased. The short samples support a clear rendering difference on this runner and little change in mean server tick cost.

The [earlier RC3 run with the same generated skeletons](https://github.com/anjo7778/Overgrowth/actions/runs/52698789691) averaged 4.55 and 4.60 tuned FPS in open and city trials. That machine reported an AMD EPYC 9V45. RC4 ran on an AMD EPYC 9V74, and baseline FPS also fell from 2.70 and 2.55. Comparing builds across those machines cannot isolate the effect of the renderer changes. Neither run measures a desktop GPU. The 1080p hardware target remains unverified.

### Reproduction and samples

GitHub-hosted Ubuntu 24.04, Java 21, NeoForge 21.1.262, Minecraft 1.21.1, TaCZ 1.2.0-hotfix2, converted SWB v1.9alpha, Gunsmith Lib 7.5.1, LesRaisins Tactical Equipements 0.4.4 and Sodium 0.8.13. Software rendering used llvmpipe (LLVM 20.1.2, 256 bits) at 1920 × 1080 with Fast graphics, render and simulation distances of six chunks, VSync off, 120 FPS cap, muted audio and a 4 GiB heap limit. The fresh peaceful Superflat world used seed 7262. Combat outcomes vary. Only city trials have reinforcement waves.

End counts live NPCs. The Shooters column counts distinct NPCs that fired. Frame percentiles are in milliseconds. At these frame rates the p99 often represents a single frame.

| Trial | End | Shots | Shooters | FPS | p50 ms | p95 ms | p99 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Open 1 · base | 328 | 1435 | 355 | 2.00 | 535.0 | 735.5 | 735.5 |
| Open 2 · tuned | 313 | 1505 | 377 | 3.40 | 309.8 | 364.0 | 401.4 |
| Open 3 · tuned | 326 | 1518 | 363 | 3.40 | 292.3 | 410.7 | 449.7 |
| Open 4 · base | 330 | 1452 | 367 | 2.10 | 486.0 | 519.2 | 527.5 |
| City 1 · base | 480 | 191 | 76 | 1.80 | 524.1 | 587.1 | 587.1 |
| City 2 · tuned | 471 | 193 | 71 | 3.50 | 289.3 | 321.0 | 327.1 |
| City 3 · tuned | 464 | 213 | 79 | 3.50 | 292.6 | 313.4 | 317.0 |
| City 4 · base | 471 | 198 | 74 | 1.90 | 504.8 | 655.9 | 655.9 |

Memory is sampled Java heap usage for the combined client and integrated server. After clear is measured 39 ticks after cleanup. GC is automatic. These measurements do not show native or video memory use or prove long-term stability.

| Trial | TPS | Mean MSPT | p95 MSPT | Heap start/peak/end (MiB) | After clear (MiB) |
| --- | ---: | ---: | ---: | ---: | ---: |
| Open 1 · base | 19.95 | 24.64 | 36.04 | 1813/1861/1426 | 1439 |
| Open 2 · tuned | 19.99 | 22.37 | 35.68 | 1630/1891/1198 | 1215 |
| Open 3 · tuned | 19.98 | 21.99 | 32.60 | 1405/1931/880 | 898 |
| Open 4 · base | 19.98 | 20.37 | 28.66 | 1082/1940/1613 | 1631 |
| City 1 · base | 19.99 | 20.74 | 37.50 | 1836/1936/1156 | 1211 |
| City 2 · tuned | 19.99 | 19.34 | 34.54 | 1410/1931/1925 | 789 |
| City 3 · tuned | 19.98 | 20.11 | 30.53 | 988/1927/1517 | 1557 |
| City 4 · base | 19.99 | 18.88 | 32.54 | 1758/1918/1035 | 1077 |

Subsystem elapsed milliseconds per trial, with draw count in the last column. Lane includes line of sight and ally checks. The Paths column covers navigation requests. Bullet ticks can include effect handling. Model submission times vertex writes and excludes pose solving and GPU execution. The individual timers can overlap.

| Trial | Targeting | Lane | Paths | Bullet ticks | Effects | Model submission | Draws |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Open 1 · base | 14.4 | 145.0 | 521.4 | 379.4 | 5.4 | 950.4 | 8573 |
| Open 2 · tuned | 9.0 | 143.7 | 347.3 | 267.5 | 1.5 | 351.3 | 14723 |
| Open 3 · tuned | 8.6 | 139.0 | 349.1 | 255.0 | 1.8 | 347.8 | 14948 |
| Open 4 · base | 9.7 | 130.1 | 401.3 | 215.6 | 0.9 | 897.2 | 9419 |
| City 1 · base | 12.0 | 91.7 | 312.8 | 58.2 | 0.4 | 929.0 | 9255 |
| City 2 · tuned | 13.1 | 91.1 | 224.0 | 51.8 | 0.2 | 268.0 | 16757 |
| City 3 · tuned | 10.0 | 83.7 | 239.3 | 59.9 | 0.3 | 268.9 | 16636 |
| City 4 · base | 13.0 | 101.7 | 223.3 | 57.0 | 0.4 | 921.8 | 9502 |

All eight cleanups left no tracked troops, droids, corpses, bullets or active campaign.

## Campaign regression checks

- The packaged dedicated server ran stock TaCZ combat with 58 shots and eight survivors. With SWB it rejected blocked placement and 501-unit deployment, preserved a replacement block, and verified two approaches to the plaza for both sides.
- At 25 vs 100, front and city recorded 427 and 229 shots respectively. The dedicated 100 vs 400 city opening recorded 222 shots by 70 shooters, 472 survivors, 20.00 TPS, 25.65 ms p95 ticks and two ticks over 50 ms.
- The server completed an accelerated 6,000-tick draw and twelve resets. The 1 vs 16 city campaign reached droid victory by tick 500 with 54 shots.
- The instrumented client passed kit, enlistment, damage filters and spectator checks. It covered tied and empty points, recaptures, a saved hold, a live point win, locked bases and twelve reversals. A 12 vs 3 city campaign resumed from tick 144, expended all three droid reserves and finished the five-second hold with 76 shots.
- The hosted client logged an unavailable narrator library. Audio accessibility remains outside this evidence. For earlier results see the [original RC3 report](CAMPAIGN-RESULTS.md).
