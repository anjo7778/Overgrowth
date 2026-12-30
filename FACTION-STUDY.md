# Registered faction balance study

This protocol precedes the first paired game. All [prior calibration and AI runs](CONQUEST-STUDY.md) are outside the sample. No simulation counts as a match.

## Fixed design

Every combination of RC12 or Coordinated AI, 50 or 100 per side, and Standard, Quick, Extended or Marathon scoring is a separate cell. Play both orientations on each of **614101 through 614115 inclusive** in every cell. That gives 15 clusters and 30 games per cell, 480 primary games in total. No stopping early for a pleasing result.

| Batch | Length | Inclusive seeds | Pairs |
| --- | --- | --- | ---: |
| S1 | Standard | 614101 | 4 |
| S2 | Standard | 614102–614115 | 56 |
| Q | Quick | 614101–614115 | 60 |
| E | Extended | 614101–614115 | 60 |
| M | Marathon | 614101–614115 | 60 |

Each batch spans both sizes and both AI versions. Scheduling may split a batch by seed to respect hosted capacity. Never dispatch an unfinished key twice. The registry is append-only. One job runs a seed pair on a single GitHub-hosted standard Ubuntu runner. No special hardware, custom runners, dependency caches, private data or benchmark artifact uploads. Games run at ordinary speed. At target durations the primary sample requires about 280 runner-hours before preparation. The account's other work may slow scheduling.

- Identical seed within each pair for the flat structure-free world, faction-specific unit streams and deployment order. Daylight frozen at 1000. Same seven objective coordinates, lighting, tickets, starting populations, class rotation from index zero for each side, kits, damage, AI, reinforcement caps and safety checks. Equal role rotation is specific to this study. Each faction retains its own weapons, identity, AI scheduling and targeting. Minecraft entity IDs, process scheduling, projectile randomness and real-time weapon cooldowns can still vary.
- One overhead spectator at (0.5, −14, 0.5), pitch 90°, independent of both rosters. Identical software-rendered 1080p client with Sodium and temporary TaCZ pack. The first 100 ticks are included in results but excluded from performance sampling. Two legs run in the same world with full cleanup and a fresh field each time. The first leg starts blue west on odd seeds and blue east on even seeds.
- W gives blue (Republic) A on the west and orange (CIS) G on the east. E reverses those owners while keeping the five neutral points, IDs and world coordinates. Initial grids, offsets, facing directions, later spawn iteration and emergency rear lanes rotate by 180 degrees. A legal reinforcement must be at a controlled point or the correct rear. Check both starting rosters and role counts. Log opening ownership, representative spawn coordinates and each leg's ending metrics.
- The documented shooting-credit rule counts opposing fighter damage sources or, if unavailable, Minecraft's opposing fighter kill credit. Other deaths remain unattributed. Count all casualties separately. Record kills, deaths, caps, flips, per-point hold ticks, lead time, tickets by source, wave count, replacements, rear use, live counts, outcome, game duration, TPS, tick tails, FPS, frame tails and heap. No scoring or health overrides.

## Eligibility, failure handling and retention

A valid game is an actual natural ticket result with the assigned settings, ownership, rosters and spectator, a valid ticket ledger and a NATURAL record. Draws, early wipes, blowouts, long matches, unusual performance and imbalance all count. Missing optional performance or a later cleanup failure cannot erase a valid game. One valid leg survives a failure of its partner. Store the paired records by AI, size, length, seed and blue starting end with run/job links.

Reject only a broken setup, a lost arena, missing or inconsistent required evidence, an interrupted or crashed game, or failure to finish before the safety watchdog (three target durations or the 345-minute hosted job ceiling). A watchdog cannot award victory. Report all failed attempts, distinguish infrastructure failures before play, crashes, timeouts and invalid games, and never relaunch a valid leg. Close an incomplete attempt in the ledger before retrying only its missing side(s) on the same seed. If a pair cannot be completed after two retries, take the next unused reserve seed from 614116–614145 for that cell in order. Report valid orphan legs separately and include them in all-valid descriptive rates, while paired inference uses complete pairs. Keep previously valid blowouts. A systematic fixture failure requires a documented correction before resuming. A gameplay correction starts a separate series.

## Analysis fixed before play

Each faction's win percentage uses **all valid games** in the cell, including draws in the denominator. Target 45–55% for each faction. At 30 games that means 14–16 wins each. No pooling AI versions, lengths or sizes. Report a 95% uncertainty interval for the mean paired win indicator (average of both orientations per seed) using independent seeds as clusters and Student's t with 14 degrees of freedom. Clip endpoints to the unit interval. Flag a constant sample as insufficient to estimate variance. Publish both orientation tables, paired faction sweeps, west/east sweeps, draws and orientation contrasts. Compare blue-minus-orange and west-minus-east results, combat, control and replenishment at the pair level. A point estimate outside the band is a flag for investigation. A point estimate inside the band cannot establish equivalence.

To avoid fishing across 16 cells, evaluate two-sided exact sign tests of the nonzero paired win differences for faction and starting-end advantage with Holm correction across all 32 comparisons at family error 0.05. Describe possible causes separately from demonstrated ones. Do not tune to these seeds, force outcomes or compensate winners. Trace a demonstrated bias to mechanics and validate an independently motivated fix on a fresh registered 15-pair set **714101–714115** for affected cells only, using 714116–714145 as ordered reserves. Keep those results separate.

## Interpretation after the Conquest AI change

The original [preregistration revision](https://github.com/anjo7778/Overgrowth/commit/f12db979e8c93747df61e51cfc1e19d709270018) remains frozen for the 480 games, including both AI versions. S1 and S2 began before the gameplay change. Later registered jobs explicitly check out the frozen revision. RC12 is the reference, and COORDINATED is the legacy commander-enabled comparison. Neither provides evidence for the new two-level AI. Only the separately named Squads jobs run the squad and individual path, under a separate ledger and without contributing any games to these cells.
