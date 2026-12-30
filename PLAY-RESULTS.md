# RC11 standalone Conquest

[Play guide](CONQUEST.md) · [Clean hosted build and test log](https://github.com/anjo7778/Overgrowth/actions/runs/52809195952) · [Gameplay code](https://github.com/anjo7778/Overgrowth/tree/d98ade216b38837f8c7cd430c90b02b73a616070) · [Temporary JAR download](https://github.com/anjo7778/Overgrowth/actions/runs/52809195952/artifacts/18264868322)

The main-menu route passed on Minecraft 1.21.1 with NeoForge 21.1.262, Java 21, Sodium 0.8.13, TaCZ 1.2.0-hotfix2 and the optional converted weapon pack. The 1920 × 1080 hosted client used llvmpipe and fallback actor rendering. This was an automated gameplay check. It measured no performance target and used no private artwork or personal saves.

The job ran a clean build with the independent rules consumer, tested the packaged server with stock TaCZ and checked the optional conversion. The field client exercised the same production code with a separate driver. All 38 production class files matched the shipped JAR byte for byte. Only Sectorfall is in the artifact. Extract `sectorfall-1.0.0-rc11.jar` from the download. Install dependencies separately as described in the [README](README.md#install-and-play-conquest).

JAR SHA-256 `510aa070e298add84c693b1220915f055be92a1804b1319ba015b9338f1919b7`. The hosted artifact is scheduled to expire on January 6, 2027.

## What changed after playing the route

- The earlier flow required commands to rejoin after death, retry a blocked deployment and start another round. [RC11's initial implementation](https://github.com/anjo7778/Overgrowth/commit/07f43b7512c3bc4c5d54605877007ccafdb9adb2) added a class picker, a server queue for safe placement, results, host rematches and exit. Groups of up to four receive a shared objective. Roles, tickets, slot accounting and victory still use the independent rules.
- The [first run](https://github.com/anjo7778/Overgrowth/actions/runs/52806157560) revealed that respawning could unload part of the field and abort the round. [Transient chunk tickets](https://github.com/anjo7778/Overgrowth/commit/1f7e2b9085d795a2a852dbb9b5542ca2a1cc6b79) keep a title-created arena available across deaths. They are released when the round is cleared or the level unloads.
- In the [next run](https://github.com/anjo7778/Overgrowth/actions/runs/52807453448) the player survived the round transitions, but all 150 enemy tickets went to casualties with zero captures. [The new opening](https://github.com/anjo7778/Overgrowth/commit/d98ade216b38837f8c7cd430c90b02b73a616070) starts teams at A and G with five neutral objectives. Existing command matches keep the original three sectors per side and a neutral center. Team size, weapons and scoring settings stayed unchanged.

## Main-menu match

The driver pressed the setup controls, kept the default 50, selected Heavy and created a new flat Survival arena. The player had a TaCZ rifle alongside 49 friendly bots against 50 opponents. Each side initially fielded 13 temporary groups with four distinct orders. The driver steered toward B and then D. It used the normal Minecraft respawn and the new class and rematch screens. It did not inject tickets, ownership, victory, bots or player damage in this 50-per-side run. The fallback scripted first death did not trigger. The driver did not aim and fire a player weapon.

| Game tick | Observed event |
| --- | --- |
| 0 | 150 tickets each, player deployed as Heavy, nearest enemy 66.03 blocks away |
| 181–199 | Orange captured F and E, blue captured C and B |
| 305 | A droid killed the player. The team retained the seat. The player selected Marksman and redeployed 40.44 blocks from the nearest enemy. |
| 400 | 107 blue tickets and 119 orange |
| 521 / 692 / 881 | D went to orange, blue and orange in succession |
| 920 | Defeat at 0–13 after 3,389 NPC shots and seven captures |

All seven points were occupied simultaneously at least once. The match recorded 141 friendly NPC losses, 132 enemy NPC losses and five player deaths to enemy fire. The remaining nine spent tickets came from sector bleed. The player used Deploy five times. The final state had no live fighters, bodies, tracked projectiles, enlisted players or stamina reserves.

**Pacing is open.** This round lasted only 46 seconds of game time. Casualties dominated scoring. The test proves a playable loop and does not establish balance over multiple rounds.

## Rematch, exit and compatibility

- The result panel showed Defeat. Rematch retained Marksman and the 50-per-side settings. It restored the full lineup, starting sectors and tickets with a fresh rules instance, no previous chunk tickets, projectiles or shots. The player saved and quit through the ordinary pause menu.
- Reopening the same generated arena retained the kit and had no active match, ghost troops, pending reserves or saved forced chunks. A separate controlled check round-tripped legacy empty, hold, front and city NBT fixtures. Personal worlds were never opened.
- Controlled 8-per-side cases exercised blocked and occupied spawns, player replacement, contested points, bleed, recapture, pause, both winning sides, rematches, timeout draw and reset. These cases intentionally manipulate the test state. Only the defeat screen was reached through the complete ordinary title match. The automatic retry path under a prolonged spawn lock still needs a dedicated live check.
- The player selected 100 per team from the title screen and deployed as Assault alongside 99 friendly bots against 100 opponents. Each side had 26 groups and four distinct orders. A scripted casualty exercised the Exit arena button and return to title. This covered the larger opening and exit, not a full 100-per-side match.

Remote multiplayer, live victory-screen presentation, manual combat feel and accessibility remain separate checks. See [release status](RELEASE.md).
