# First Contact · 0.1 field notes

**Recommended starting battle** · `/og battle 25 100`. The three measured openings stayed close to 20 TPS and above 100 FPS on average. Brief dips below 60 FPS occurred. Try `/og battle 50 200` for a larger opening volley. That size has one measured run so far.

## 100 troopers vs 400 droids · hosted server

[GitHub Actions run 52683612931](https://github.com/anjo7778/Overgrowth/actions/runs/52683612931) tested the same 0.1 JAR checksum as the installed copy. The runner reported an Intel Xeon Platinum 8573C. All three formations deployed 500 individual NPCs on a flat stone platform, with the converted SWB pack, DC-15A and E-5 weapons and default effects. Every cleanup check passed.

| Trial | Spawn ms | TPS | Mean tick ms | p95 ms | Worst ms | Ticks over 50 ms | NPCs firing | Shots | Alive at 10 s |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 50 vs 200 comparison | 100.5 | 20.00 | 18.64 | 42.34 | 279.97 | 8 | 239 | 1,137 | 123 |
| 100 vs 400 · 1 | 28.1 | 20.00 | 17.22 | 36.41 | 113.95 | 2 | 371 | 1,566 | 312 |
| 100 vs 400 · 2 | 16.0 | 20.00 | 14.38 | 22.77 | 33.28 | 0 | 382 | 1,528 | 307 |
| 100 vs 400 · 3 | 8.7 | 20.00 | 13.25 | 21.44 | 32.11 | 0 | 372 | 1,497 | 305 |

Each sample covers the opening 200 ticks. The harness paces the server at 20 TPS for TaCZ cooldowns. Tick costs exclude pacing sleeps. The comparison ran first on a cold server, so its higher cost may reflect startup. The three larger battles spent 94, 78 and 89 ticks at or above 450 living units (3.9–4.7 seconds). The headless test measures server simulation only. It cannot predict player FPS, networking or the cost of keeping 500 units alive indefinitely.

The third battle continued to a trooper victory at 29 seconds. **19 troopers survived, 481 distinct NPCs fired and the match totaled 3,407 shots.** The first two battles were reset after the opening sample. One completed battle does not establish faction balance.

## Development client

Minecraft 1.21.1, NeoForge 21.1.262, Java 21, TaCZ 1.2.0-hotfix2 and the optional SWB setup in the [guide](README.md). Singleplayer Superflat, spectator camera, default effects, 1280 × 720, 120 FPS cap, VSync off, fast graphics, six chunks of render and simulation distance, sound muted. Ryzen 7 5800X and RTX 3070. Measurements were collected before moving all subsequent runs to GitHub-hosted Actions.

| Troopers vs droids | Mean FPS | 1% low FPS | TPS | p95 tick | Shooters | Shots | Casualties |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 10 vs 40 | 116.3 | 55.7 | 20.00 | 16.9 ms | 47 | 351 | 27 |
| 25 vs 100 · 1 | 107.6 | 51.1 | 19.99 | 12.3 ms | 122 | 721 | 69 |
| 25 vs 100 · 2 | 113.4 | 61.4 | 20.00 | 9.6 ms | 123 | 754 | 78 |
| 25 vs 100 · 3 | 114.7 | 57.7 | 20.00 | 9.8 ms | 122 | 689 | 78 |
| 50 vs 200 · earlier camera | 82.8 | — | 20.00 | 14.1 ms | 242 | 1,152 | 139 |

Each sample covers 200 unpaused ticks after deployment, including initial weapon draw. A shooter is a distinct NPC that successfully fired. The 1% low uses the mean duration of the slowest 1% of frames. Tick times come from the integrated server. The earlier 250-unit run had a more distant camera and a 20.1 ms 99th-percentile frame time.

The 125-unit formations stayed at or above 90% strength for 53–56 ticks, roughly 2.7 seconds. The starting counts represent actual individuals, with fewer alive as combat continues. These figures describe the opening clash. They cannot predict sustained full-strength performance, city combat, gameplay with shaders or multiplayer latency.

Both 10 vs 40 matches reached a droid victory in 16–17 seconds. Other client formations were cleared after the opening sample. Checks included pause and resume, deployment counts, issuing the player's rifle, joining and leaving, friendly damage rejection, hostile damage, body limits, casualty counts and a bystander surviving cleanup. The repeated client run ended after the third 125-unit trial when testing moved to hosted runners.

## Hosted JAR verification

The [GitHub-hosted run](https://github.com/anjo7778/Overgrowth/actions/runs/52680493606) built commit `2237824`. The packaged JAR passed two headless 8 vs 2 matches. Stock TaCZ recorded 35 shots. The converted SWB setup recorded 24 shots. Both matches ended in a trooper victory with eight survivors and zero live units after cleanup. The test uses a deliberate delay for TaCZ's real-time cooldown, so these server timings are unsuitable for performance comparisons. This verifies server loading and combat. A multiplayer session with remote clients remains untested.

SHA-256 for `sectorfall-0.1.0-alpha.jar` is `c4ae2ebd69dbb60b683af591639f111e8a67485b5ce17fecc5d23f8dba558827`.

## Verification policy

Use GitHub-hosted runners only for builds, tests, Minecraft runs, simulations, benchmarks and rendering. No local or self-hosted fallback. Keep downloaded mods and converted packs in ephemeral runner storage, pin versions and check hashes. The only release artifact is the original mod JAR. The server smoke test loads this JAR in a separate test mod, deploys both factions, checks gunfire and casualties and clears the arena.
