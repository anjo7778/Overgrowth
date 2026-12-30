# Sectorfall · Sector Warfare

[Historical RC13](https://github.com/anjo7778/Overgrowth/actions/runs/52825197180/artifacts/18271962875) · [Match lengths and field results](CONQUEST-STUDY.md) · [AI checks and match timeline](AI-RESULTS.md) · [Conquest player route](PLAY-RESULTS.md) · [Final release checks](RELEASE.md) remain open.

**Standalone Conquest** adds [a seven-point infantry battle](CONQUEST.md). From the title screen choose **Sectorfall / Conquest**, choose a class and create a fresh arena. Standard is selected initially. Click the length button to cycle through Extended, Marathon, Quick and Legacy RC12. The new presets use ticket depletion with no time limit. Current Conquest source uses squad and individual AI. The RC13 download above is a historical build with the earlier AI options. **50 vs 50** is the temporary default, including players. Click once for 100 vs 100. On flat ground in an existing world, use `/og conquest` and `/sf join`. Specify `/og conquest 100` for the larger match. Use `/sf class heavy` to choose a new role for the next life.

RC7 separates validated per-match settings and scoring from Minecraft events and HUD output. See the [architecture review](ARCHITECTURE.md), [Conquest evidence](CONQUEST-RESULTS.md) and [roadmap through 2.0](ROADMAP.md).

RC5 adds campaign stamina and hostile controls. **1.0.0-rc4** passed the [hosted campaign tests](RC4-RESULTS.md). See the [remaining release checks](RELEASE.md). Public tests use generated box rigs or the vanilla fallback. Final art, motion quality, weapon alignment and final performance require separate private checks.

Fight alongside the troopers or watch an autonomous battle for three linked city sectors. Take the central plaza, push to the opposing base and keep control for five seconds. Droids can retake the center and reverse the attack.

The [shared Conquest rules](CONQUEST-CORE.md) are tested independently. See the [V6 appearance contract](V6-ART.md) and [renderer evidence](V6-RESULTS.md).

## Install and play Conquest

1. Use **Java 21** and **NeoForge 21.1.262** for Minecraft 1.21.1. Put Sectorfall, [TaCZ 1.2.0-hotfix2](https://modrinth.com/mod/timeless-and-classics-zero/version/ynVt8gti) and **[Sodium 0.8.13 for NeoForge](https://modrinth.com/mod/sodium/version/uMOpc5uV)** in the client's `mods` folder. Replace the old Sectorfall JAR when upgrading. Every client needs Sodium, including in singleplayer. Dedicated servers use Sectorfall and TaCZ without Sodium. Match any extra gunpacks and their support mods on both sides.
2. Choose **Sectorfall / Conquest** at the title screen. Keep 50 per side or click once for 100. Choose a class and select **Create new arena**.
3. Capture marked points with your teammates. After death, press **Respawn**, choose a class and press **Deploy**. At the result screen, choose **Rematch** or **Exit arena**. [Conquest guide](CONQUEST.md)

## Start a separate city campaign

1. Install the same dependencies listed above.
2. Create a new Creative Superflat world. Enable commands. The campaign limits new vanilla monster spawns inside the arena without changing world rules.
3. Stand on level ground, facing a clear area about 120 blocks across and 55 blocks deep. Stay near the field. Try nine chunks of render and simulation distance.
4. Run **`/og city 10 40`**. Troopers start on the left and droids on the right. With fallback graphics, look for iron and gold helmets respectively. Each army starts with an equal number of its own troops in reserve. To watch, fly up just behind the start line.
5. To fight, take `/og kit`, run `/og join` and switch to Survival or Adventure. Enlisted players count toward trooper control and attract droid fire. Leave with `/og leave`. You can take the kit and join before deployment.
6. Use `/og stats` for the score, `/og pause` to stop combat and `/og resume` to continue. After the match use `/og clear` before starting again.

## Campaign stamina

In `hold`, `front` and `city`, enlisted Survival and Adventure players use stamina within 72 blocks horizontally and 32 vertically of the middle point. Hunger and starvation stop there. The stamina bar replaces the food icons. Sprint for up to eight seconds at 20 TPS. Walking restores one point each tick and standing still restores two. After exhausting the bar, recover a quarter of it before sprinting again. Leaving and rejoining the same match keeps the reserve.

Outside Peaceful, if natural regeneration is enabled, stop sprinting and avoid damage for six seconds to regain half a heart, then another half every four seconds. Peaceful keeps its own healing. Leaving the area, withdrawing or ending the match restores normal food behavior. Open-field skirmishes use normal survival rules.

The arena blocks new vanilla monster spawns through the normal spawn checks, excluding conversions. Existing mobs remain in the world. Vanilla monsters cannot target or damage participants and fighters in the arena. Wildlife and Sectorfall reinforcements still spawn.

## Capturing a point

Each ring has a radius of six blocks. White means neutral, blue belongs to troopers and gold belongs to droids. The action bar shows the owner of each ring and the percentage captured by a challenger. The larger force inside a ring makes progress at a fixed rate. A tie or empty ring freezes progress. Changing the majority first undoes opposing progress. A capture from zero takes three seconds.

- **Hold** has one point 25 blocks ahead. After capturing it, accumulate ten seconds with a majority there to win. A change of owner resets the hold timer.
- **Front and City** begin with troopers at A, neutral B in the middle and droids at C. The bases are 16 blocks either side of B. You need B to attack the enemy base. Retaking your own base is always allowed. Control all three and maintain a majority at the enemy base for five seconds to win.
- The blue and gold plus signs show the remaining reserves. Every six seconds, each army can replace up to a quarter of its original force, rounded up, until its reserve is spent. Captures grant no extra units. If both armies run out and no NPCs remain, it is a draw.
- At five minutes, ownership decides the winner. Equal scores draw. In the original `battle` mode, the last NPC army standing wins even if a player survives.

## Save and resume

Objective matches save automatically with the world. Reopen the same dimension, use `/og sector` to locate the center and **`/og resume`** near the field. Ownership, progress, reserves, casualty totals and elapsed time persist. The surviving roster redeploys in fresh formation with full health and ammunition. Exact unit positions, injuries, individual shot histories, bodies, player enlistment and effect settings are session-only. Rejoin if needed. Leaving the loaded area suspends the match.

**Use a separate Superflat world for City.** City builds temporary towers, intersections and cover in air. Blocked plots cancel deployment. Clearing removes matching layout blocks and keeps different replacement blocks. An identical replacement cannot be distinguished from the original. Other terrain edits and loot are outside the cleanup system. Clear the match before uninstalling the mod.

## Commands

Commands require permission level 2. Run `/og` for a reminder.

| Command | Action |
| --- | --- |
| `/og hold 10 40` | Fight over a single ring. |
| `/og front 25 100` | Three connected sectors on your existing flat ground. |
| `/og city 25 100` | Three sectors with generated streets and cover. |
| `/og sector` | Locate the center and read sector status. Returns the center owner as 0 neutral, 1 troopers or 2 droids. |
| `/og result` | Return 0 while undecided, 1 for troopers, 2 for droids or 3 for a draw. |
| `/og battle 50 200` | Start a new battle with 50 troopers and 200 droids. The hard limit is 500 live NPCs per dimension. |
| `/og spawn humans 10` or `/og spawn droids 40` | Deploy a single side in an open battle. Change position to leave space for new ranks. |
| `/og kit` | Issue the trooper weapon and ammunition. Leave two inventory slots free. |
| `/og join` or `/og leave` | Enter or leave the trooper side. Creative and Spectator players remain safe from NPC fire. |
| `/og stats` | Show survivors, casualties, shots, distinct shooters, bodies, elapsed time and average server tick time. |
| `/og pause` or `/og resume` | Halt AI and discard NPC shots in flight, or restart combat. Minecraft and body cleanup keep running. |
| `/og clear` | Remove this dimension's battle units, bodies and tracked NPC projectiles. Reset the campaign, remove generated structures and clear enlistment. Keep issued items and effect settings. |
| `/og effects off` or `/og effects on` | Toggle new impact particles and limb separation. Default on. |
| `/og corpses 32` | Set the body cap from 0 to 100. Zero removes bodies immediately. |
| `/og lifetime 4` | Set body lifetime for future deaths from 1 to 30 seconds. Default 3.5 seconds. |
| `/og particles 24` | Limit impact groups per server tick from 0 to 64. Default 24. |

## Weapons and visuals

The mod uses TaCZ's own shooting, projectiles and hit handling. If installed, the optional [SWB v1.9alpha pack](https://www.curseforge.com/minecraft/customization/tacz-starwars-gunpack/files/9049693) supplies `swb2:dc15a` and `swb2:e5`. Use the TaCZ universal conversion of that pack in `tacz` with [LesRaisins Tactical Equipements 0.4.4](https://modrinth.com/mod/lr-tactical/version/8PKufdk5) and [Gunsmith Lib 7.5.1](https://www.curseforge.com/minecraft/mc-mods/gunsmith-lib/files/10660710). Do not load the original pack and its conversion together. Each missing rifle falls back to the AUG from the TaCZ default pack.

No character art, gunpacks or third-party mods are redistributed here. The [rig checklist](RIG-CHECKS.md) explains how the renderer loads optional models and what remains to verify. A client can use its own compatible rigid Bedrock cube rigs. Without them, the renderer uses vanilla humanoid and skeleton geometry. Troopers show red impact particles and droids shed sparks and metal particles. One limb separates visually on death and disappears with the body. There is no independent limb physics.

## Limits

One match per dimension. Start at 10 vs 40, then 25 vs 100. The 500-unit cap covers active NPCs and excludes undeployed reserves. Crowding, obstacles and low simulation distance can stop troops from reaching a point. Remain near the arena. Friendly-fire protection applies to Sectorfall units. Player shots can still hit unrelated mobs. Sector bonuses and vehicles are deferred. [Campaign results](RC4-RESULTS.md) distinguish server timings from client FPS.

## Build and test

Use GitHub-hosted Actions for all development, builds, tests, Minecraft runs, simulations, benchmarks and rendering. Use standard runners only. Use official pinned downloads, verify checksums and keep third-party files in temporary runner storage. Keep private files out of the repository, workflows, logs and artifacts. Never redistribute dependencies.

The [campaign workflow](https://github.com/anjo7778/Overgrowth/blob/49eecbd/.github/workflows/alpha.yml) verifies the packaged dependency declaration, runs a dedicated GameTest server without Sodium, then launches a client with the converted SWB pack and Sodium. The client task checks Sodium's SHA-512 before loading it. Only Sectorfall is included in the downloadable JAR.

The workflow generates two synthetic rigs in disposable storage before starting the field client. It samples the opening battle, exercises campaign recovery and runs four ten-second samples per map at 1920 × 1080. Each set runs baseline, tuned, tuned, baseline to reduce order effects. Baseline disables the candidate's distance filtering, longer retarget interval for large groups, path reuse and reduced impact particles. It still includes the current campaign rules and renderer. Both test harnesses are excluded from normal builds.

The client records frame times, simulation ticks and sampled Java heap usage. The model timer measures CPU submission time only. The bullet timer includes hit handling and can overlap the effect timer. Timings cannot be added to infer total frame time. The matched profiles use 100 troopers and 400 droids at deployment. The city mode has reserve waves and the open battle does not. Compare tuning within each map.

See the [roadmap](ROADMAP.md) for project milestones.
