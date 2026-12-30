# Standalone Conquest evidence

[RC6 source](https://github.com/anjo7778/Overgrowth/commit/5bb8a15996bbc2c9489df275a55d33763c00fd8a) · [Hosted tests](https://github.com/anjo7778/Overgrowth/actions/runs/52776172366)

The packaged server passed the existing campaign checks. The development client checked 8 vs 8 deployment and replacement, contested and lost spawns, player death, respawning with a queued class, recapture, bleed, pause, both winners, a timed draw, cleanup, rematches and title setup. The title path opened a fresh world with a Heavy player, a weapon and seven friendly bots. The larger test also checked one player plus 99 friendly bots against 100 opponents before switching to a spectator for the timing samples.

## RC6 baseline

Sodium 0.8.13, llvmpipe LLVM 20.1.2, synthetic models, 1920 × 1080 Fast, 6 chunks for rendering and simulation, 120 FPS cap, VSync off. Each opening ran for 200 server ticks with 100 bots per side at deployment. Minimum counts and end counts reflect casualties and reinforcements. Points are the maximum concurrently occupied rings. All times are milliseconds.

| Opening | End | Min live | Points | Shots | FPS | Frame p50 / p95 / p99 | TPS | Mean / p95 tick | Heap start / peak / end / after clear (MiB) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Dispersed | 69 + 70 | 134 | 6 | 1,369 | 10.49 | 93.2 / 110.7 / 127.6 | 19.99 | 14.43 / 28.2 | 1420 / 2034 / 1158 / 1176 |
| Concentrated | 51 + 43 | 85 | 7 | 825 | 10.20 | 101.8 / 125.9 / 130.5 | 20.00 | 11.48 / 21.1 | 1295 / 2034 / 859 / 876 |

One opening per layout is a smoke measurement. These results cannot establish sustained performance, final model rendering cost or a user's hardware FPS. The concentrated case begins with a denser formation and allows normal movement afterward. Cleanup checks tracked entities and a surviving unrelated animal. Heap readings include allocations before garbage collection.

## RC7 modular rules

[RC7 source](https://github.com/anjo7778/Overgrowth/commit/4ef85259b63c9104ad9a79fc398d97dbcd550a70) · [Hosted tests](https://github.com/anjo7778/Overgrowth/actions/runs/52778588722)

The server, client, title and Conquest tests passed. The new checks covered invalid inputs, default values, empty and contested rings, simultaneous losses, bleed order, terminal states, independent rematches and generated legacy NBT for all three campaign modes. The existing client also reopened two test worlds.

| Opening | End | Min live | Points | Shots | FPS | Frame p50 / p95 / p99 | TPS | Mean / p95 tick | Heap start / peak / end / after clear (MiB) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Dispersed | 75 + 61 | 131 | 6 | 1,434 | 8.20 | 117.1 / 164.6 / 189.8 | 20.00 | 17.69 / 29.9 | 1421 / 2030 / 1165 / 1184 |
| Concentrated | 52 + 42 | 84 | 7 | 827 | 8.40 | 120.6 / 154.9 / 187.9 | 20.00 | 13.35 / 25.0 | 1298 / 2033 / 845 / 864 |

RC6 ran on Intel Xeon and RC7 ran on AMD EPYC. Renderer settings were the same. Frame times increased across the Conquest samples and the separate 500-unit tests. The hardware and combat populations differed, so attribution to a code change is unresolved.

## RC9 independent rules and Sectorfall regressions

[RC9 source](https://github.com/anjo7778/Overgrowth/commit/73fbd23b2f20cb7271e8a36118483189c4952b42) · [Hosted run](https://github.com/anjo7778/Overgrowth/actions/runs/52784215889) · [Build artifact](https://github.com/anjo7778/Overgrowth/actions/runs/52784215889/artifacts/18255809314) (temporary)

The isolated CanalMatch consumer passed with Reed and Slate, four role IDs, three objectives, a Slate victory and an independent reset. The packaged mod contains the three production classes. The isolated consumer is a separate verification source. See the [core boundary](CONQUEST-CORE.md).

The packaged server passed stock and optional weapon checks and a droid victory. The hosted client passed two world reloads, a trooper victory, synthetic save checks, hostile filtering, stamina and healing, role and spawn rules, contest and recapture, victory, draw, cleanup, rematches and the new-world title flow. Each synthetic V6 rig passed 150 appearance and contact cases. The [V6 comparison](V6-RESULTS.md) records the separate fixed-camera measurements.

AMD EPYC 7763, llvmpipe, Sodium 0.8.13, Fast, 1920 × 1080, 6 chunks for rendering and simulation, 120 FPS cap and VSync off. Both live openings started with 100 + 100. Occupancy and casualties differ by sample.

| Opening | End | Min live | Points | Shots | FPS | Frame p50 / p95 / p99 ms | TPS | Mean / p95 tick ms | Heap start / peak / end / after clear (MiB) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Dispersed | 70 + 69 | 131 | 6 | 1,404 | 7.79 | 121.6 / 177.7 / 199.6 | 19.97 | 18.62 / 38.1 | 1963 / 2062 / 1652 / 1667 |
| Concentrated | 39 + 49 | 86 | 7 | 841 | 7.79 | 122.8 / 185.1 / 233.3 | 19.98 | 14.24 / 28.0 | 1781 / 2054 / 1303 / 1319 |

The two openings retained close to 20 TPS. Client frame times remain high. The measurements cover short openings on a software renderer. Full-length multiplayer and final private visual acceptance remain open.

JAR SHA-256 `52a70484dd394a25eebc887a188b39717b7113642f5cea3c9e7c7e55b144c433`.
