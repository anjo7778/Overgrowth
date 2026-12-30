# Client rendering isolation

This is a development-only extension to the hosted field client. The profiling controls run only in the field harness. The [earlier tier cache experiment](V6-RESULTS.md) is not part of this comparison.

The [follow-up joint comparison](DISTANCE-RESULTS.md) adds repeated body-only, distant-item-only and combined conditions, with full close detail and both live presets. The protocol and measurements below describe the earlier RC10 run.

## Matched scene

Use generated opaque, layered box fixtures on a fixed 100 + 100 formation, full gear, spectator camera, no AI or incoming fire. Use the existing permitted runner weapon dependencies with the synthetic actors. Keep the same 1920 × 1080 Fast configuration, six chunks for view and simulation, VSync off and a 120 FPS limit. Each window discards 20 frames and measures 80. The team counts and absence of server shots are checked again before cleanup.

Use mirrored samples to isolate body submission, both weapons, each faction’s weapons and impacts. Check the same pose count and the expected submitted quads and armed count each time.

| Mode | Change from full scene | What remains |
| --- | --- | --- |
| FULL | None | Poses, layered body geometry, held weapons and synthetic impacts |
| NO_BODY | Skip body vertex submission | Pose evaluation, weapon transforms, held items, shadows and impacts |
| NO_HAND | Temporarily empty the paused client's main-hand display copies | Original server loadout, poses, body and effects |
| NO_FX | Skip synthetic block and spark particles | Poses, body and weapons |

The effect stream models four nonfatal hit groups per client tick using a fixed schedule, velocities and 12-tick lifetime. It measures client particles, excluding server dispatch and bullet simulation. Totals vary with the time needed to render 80 frames. The work uses generated skin and model fixtures. Submitted quads refer only to body geometry, excluding weapon and particle geometry. The timings include downstream rendering and draw ordering, so isolated differences cannot be added together.

The held-blaster controls bracket each both-off window with both-on windows. Separate NO_TROOPER and NO_DROID windows remove only that faction's main-hand item. Counts are armed right-hand transform submissions from the NPC item layer, not hardware draw calls. Only the test client changes display copies. The world clock stays at noon. Report the FPS cost as OFF minus ON, divided by OFF for the percentage. Report frame cost in milliseconds as ON minus OFF.

## Conditional distant weapon trial

If the two bracketed comparisons each show a median frame cost of at least 2 ms for held items, compare full / proxy / proxy / full. At 32 blocks and farther the test renders a three-box original prop using the same weapon transform. It is a performance probe with an intentionally generic silhouette. It has no effect on playable weapons.

## Progressive geometry in live matches

Test the reference against simplified layered geometry at 50 and 100 per side in dispersed and concentrated battles. Both sizes include player slots. Restore the player to spectator mode and fill the roster before timing. Use the same camera, two seconds of paused deployment and ten seconds of active simulation. Alternate control order between layouts. Counts include the mean live population, minimum, count at tick 60 and ticks at or above 90% of deployment.

The test targets 110 / 55 / 25 / 12 humanoid cubes and 150 / 75 / 35 / 15 mechanical cubes across boundaries at 12, 32 and 64 blocks. Structural geometry overrides the budget. Scale small relief smoothly over the last eighth of each band. Remove enclosed base cubes only where a six-face, fully opaque generated shell on the same bone strictly encloses every corner. Do not infer opacity from arbitrary user textures. If the shell is removed, restore the underlying body. Keep joint transforms, tint, item origin, all three digits and independent damaged limb contact. The numerical transition check cannot establish the absence of visible popping in finished art.

The experimental code runs in the field harness only. A reduction in submitted geometry alone is insufficient to change gameplay defaults. Review median and tail times, FPS, tick rates, memory and visual checks together.

## RC10 results

[Hosted run 52795156988](https://github.com/anjo7778/Overgrowth/actions/runs/52795156988) passed on [RC10 code](https://github.com/anjo7778/Overgrowth/commit/335c3ef202f61337ea7ae16e7f973b6506acfe4e). The runner used a Xeon Platinum 8370C, Sodium 0.8.13 and llvmpipe (LLVM 20.1.2, 256 bits) at 1920 × 1080. It rendered generated actors in software. These comparisons identify work to investigate. They cannot predict performance on an RTX 3070 with finished models.

### Held items were the largest measured cost

The same 200 actors stayed deployed with 180 poses in view. With 90 `swb2:dc15a` and 90 `swb2:e5` submissions per frame, FPS fell from **9.79 to 5.47**. That is **4.32 FPS or 44.2%** relative to both weapons off. Body submissions stayed at 111,540 quads. Each comparison averages the window statistics, with the two adjacent FULL samples bracketing each NO_HAND window. Percentiles are means of window percentiles. They are sensitive to individual slow frames in these short samples.

| Weapon submissions per frame | FPS | Median ms | Added median vs off, ms |
| --- | --- | --- | --- |
| Neither | 9.79 | 100.96 | 0 |
| 90 humanoid only | 7.81 | 126.77 | 25.82 |
| 90 mechanical only | 6.48 | 153.16 | 52.21 |
| Both | 5.47 | 181.22 | 80.26 |

The two matched median differences were 80.71 and 79.82 ms. Both weapons together added 80.36 ms at p95 and 88.02 ms at p99. Relative to the four FULL windows in passes 0–13, omitting body submission saved 49.07 ms at the median. Omitting synthetic impacts saved 2.28 ms. The latter difference is small relative to window variation.

Passes 14–17 tested the distant prop separately. Keeping 50 full items and drawing 130 simple props raised FPS from **5.50 to 7.96** (+44.6%). Median frame time fell from 180.36 to 124.58 ms, p95 from 194.28 to 135.53 ms and p99 from 202.04 to 152.66 ms. Prioritize a quality review of distant weapon detail, especially on the mechanical side. The generic prop and weapon suppression remain test controls only. The packaged mod keeps normal weapons.

### Fixed formation measurements

Each row covers 80 measured frames. Items show full humanoid / full mechanical / generic prop submissions per frame. Particles are totals per window. Heap figures show start / highest in-window sample / final read in MiB. The final read may exceed the earlier samples. Tick rates here describe the frozen formation.

| Pass | Mode | Items | Particles | Body quads/frame | Body ms | FPS | Frame p50/p95/p99 ms | TPS | Tick mean/p95 ms | Heap MiB |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 0 | FULL | 90/90/0 | 8344 | 111540 | 14.421 | 5.37 | 182.55/205.57/236.74 | 20.01 | 3.33/6.26 | 1977/2173/1115 |
| 1 | NO_HAND | 0/0/0 | 4592 | 111540 | 13.023 | 9.76 | 101.17/117.64/120.32 | 19.89 | 3.14/6.06 | 1182/1434/1436 |
| 2 | FULL | 90/90/0 | 8148 | 111540 | 13.691 | 5.50 | 181.21/191.84/200.20 | 20.00 | 2.98/5.94 | 1555/2050/2050 |
| 3 | NO_TROOPER | 0/90/0 | 6944 | 111540 | 13.776 | 6.47 | 153.50/164.96/186.80 | 19.98 | 3.15/6.02 | 2150/2170/1179 |
| 4 | NO_DROID | 90/0/0 | 5740 | 111540 | 13.383 | 7.79 | 126.59/142.44/151.29 | 20.05 | 3.12/5.96 | 1266/1611/1611 |
| 5 | NO_BODY | 90/90/0 | 5992 | 0 | 0.000 | 7.48 | 132.53/146.33/149.34 | 20.01 | 3.07/6.06 | 1707/2102/2103 |
| 6 | NO_FX | 90/90/0 | 0 | 111540 | 13.715 | 5.53 | 179.81/194.40/207.18 | 19.97 | 3.00/5.88 | 831/1287/1287 |
| 7 | NO_FX | 90/90/0 | 0 | 111540 | 13.561 | 5.59 | 178.06/186.34/197.11 | 20.00 | 2.79/5.17 | 1402/1856/1856 |
| 8 | NO_BODY | 90/90/0 | 6048 | 0 | 0.000 | 7.41 | 131.76/155.58/171.31 | 20.01 | 2.87/5.25 | 1956/2155/986 |
| 9 | NO_DROID | 90/0/0 | 5712 | 111540 | 13.330 | 7.83 | 126.95/137.22/142.90 | 19.96 | 3.18/6.21 | 1073/1420/1420 |
| 10 | NO_TROOPER | 0/90/0 | 6916 | 111540 | 13.331 | 6.48 | 152.82/163.15/175.44 | 19.93 | 2.84/5.73 | 1519/1915/1915 |
| 11 | FULL | 90/90/0 | 8148 | 111540 | 13.800 | 5.51 | 180.54/193.34/216.02 | 19.97 | 2.95/5.80 | 2035/2153/1161 |
| 12 | NO_HAND | 0/0/0 | 4564 | 111540 | 13.152 | 9.82 | 100.74/115.66/132.19 | 20.01 | 3.40/6.07 | 1227/1477/1477 |
| 13 | FULL | 90/90/0 | 8148 | 111540 | 13.730 | 5.49 | 180.57/197.27/204.13 | 19.98 | 2.84/5.84 | 1596/2093/2094 |
| 14 | FULL | 90/90/0 | 8148 | 111540 | 13.889 | 5.49 | 180.48/195.44/201.63 | 19.97 | 2.91/5.52 | 823/1318/1319 |
| 15 | PROP | 25/25/130 | 5628 | 111540 | 13.109 | 7.94 | 124.72/135.67/152.96 | 19.95 | 3.19/6.10 | 1401/1722/1722 |
| 16 | PROP | 25/25/130 | 5600 | 111540 | 13.127 | 7.97 | 124.43/135.38/152.36 | 19.93 | 2.97/5.42 | 1803/2122/2122 |
| 17 | FULL | 90/90/0 | 8120 | 111540 | 13.709 | 5.51 | 180.24/193.12/202.45 | 20.04 | 2.91/5.78 | 869/1364/1364 |

### Live Conquest with full weapons

The trial used **110 / 55 / 25 / 19** equipped humanoid cubes and **150 / 75 / 35 / 28** mechanical cubes. Independent moving and damage groups set the minimum in the last band. Both generated rigs passed the tier boundary checks and 150 layer and pose cases each. Inspect visible transitions, silhouette, joint motion, three-digit grip and weapon contact with final art before adopting the tiers. See the [artist handoff](V6-ART.md).

Each layout and detail setting had one 200-tick opening. The distant weapon probe was disabled throughout. The two changes have no combined measurement. At 100 per team, progressive geometry raised observed FPS by 10.4% dispersed and 17.3% concentrated. Both frame tails improved across all four pairs. Concentrated mean tick time increased slightly at both sizes. Combat losses varied. The concentrated 100-per-team trial averaged 141.7 live units and spent only 36 ticks at or above 180. Sustained full-population performance remains open.

| Layout | Detail | Start | End | Live mean/min/tick 60 | Ticks ≥90% | Frames | Body quads/frame | Body ms | FPS | Frame p50/p95/p99 ms | TPS | Tick mean/p95 ms | Heap MiB |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| dispersed | Reference | 50+50 | 41+46 | 92.7/78/89 | 142 | 94 | 33051 | 5.49 | 9.43 | 104.8/132.4/148.2 | 19.98 | 11.48/20.4 | 1453/2079/2079 |
| dispersed | Tiers | 50+50 | 45+42 | 90.7/73/91 | 129 | 110 | 15898 | 3.19 | 11.10 | 89.6/104.5/109.3 | 19.96 | 10.56/20.0 | 2154/2154/1372 |
| concentrated | Tiers | 50+50 | 26+40 | 68.9/45/63 | 24 | 101 | 16906 | 3.00 | 10.25 | 98.2/115.6/120.3 | 19.99 | 8.16/14.0 | 1452/1968/1968 |
| concentrated | Reference | 50+50 | 25+42 | 68.3/43/64 | 25 | 89 | 51066 | 6.99 | 8.99 | 108.9/130.6/149.0 | 19.99 | 8.09/15.4 | 2043/2150/1129 |
| dispersed | Reference | 100+100 | 70+68 | 170.9/138/170 | 72 | 63 | 61936 | 9.26 | 6.44 | 152.0/179.7/186.9 | 19.99 | 15.47/28.5 | 1242/2142/798 |
| dispersed | Tiers | 100+100 | 74+63 | 168.4/135/173 | 58 | 70 | 30665 | 5.20 | 7.11 | 139.8/157.2/174.5 | 20.01 | 14.62/24.3 | 917/1863/1863 |
| concentrated | Tiers | 100+100 | 51+39 | 141.7/83/157 | 36 | 67 | 31294 | 5.32 | 6.85 | 147.7/186.2/197.7 | 20.01 | 11.66/21.0 | 1989/2143/1379 |
| concentrated | Reference | 100+100 | 47+39 | 140.4/86/155 | 28 | 57 | 93281 | 11.91 | 5.84 | 171.2/218.0/224.2 | 20.01 | 11.37/20.3 | 1500/2143/859 |

### Presets and appearance

The default 50-per-team match included a player taking one team slot. The checks covered explicit team sizes, reset, rematch, both layouts and the 100-per-team option. See [setup](CONQUEST.md) and the [release checklist](RELEASE.md).

The generated NPCs shared a base skin with separate helmet and armor visibility. The player retained a separate renderer. Conquest requested the full visual equipment mask while leaving vanilla head and chest slots empty. A missing or invalid custom rig can therefore show an unarmored vanilla humanoid. This is a possible explanation for missing armor. The historical RC4 `customRenderers=both` flag alone cannot establish what was visible. Private textures, the actual armor and the player's view still need visual verification.

## Hosted workflow status

Claude Code workflow on the campaign branch — absent.
