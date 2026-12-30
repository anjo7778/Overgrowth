# First Contact · 0.1 field notes

**Recommended starting battle** · `/og battle 25 100`. The three measured openings stayed close to 20 TPS and above 100 FPS on average. Brief dips below 60 FPS occurred. Try `/og battle 50 200` for a larger opening volley. That size has one measured run so far.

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

Both 10 vs 40 matches reached a droid victory in 16–17 seconds. Other formations were cleared after the opening sample. Checks included pause and resume, deployment counts, issuing the player's rifle, joining and leaving, friendly damage rejection, hostile damage, body limits, casualty counts and a bystander surviving cleanup. The repeated run ended after the third 125-unit trial when testing moved to hosted runners. No 500-unit result is claimed.

## Hosted JAR verification

The [GitHub-hosted run](https://github.com/anjo7778/Overgrowth/actions/runs/52680493606) built commit `2237824`. The packaged JAR passed two headless 8 vs 2 matches. Stock TaCZ recorded 35 shots. The converted SWB setup recorded 24 shots. Both matches ended in a trooper victory with eight survivors and zero live units after cleanup. The test uses a deliberate delay for TaCZ's real-time cooldown, so these server timings are unsuitable for performance comparisons. This verifies server loading and combat. A multiplayer session with remote clients remains untested.

SHA-256 for `sectorfall-0.1.0-alpha.jar` is `c4ae2ebd69dbb60b683af591639f111e8a67485b5ce17fecc5d23f8dba558827`.

## Verification policy

Use GitHub-hosted runners only for builds, tests, Minecraft runs, simulations, benchmarks and rendering. No local or self-hosted fallback. Keep downloaded mods and converted packs in ephemeral runner storage, pin versions and check hashes. The only release artifact is the original mod JAR. The server smoke test loads this JAR in a separate test mod, deploys both factions, checks gunfire and casualties and clears the arena.
