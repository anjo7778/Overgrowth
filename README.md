# Sectorfall · 0.1.0-alpha

**First Contact** is a staged infantry firefight for Minecraft Java 1.21.1. Watch two formations trade fire or join the troopers against a larger droid force. The focus is the number of individual fighters in the same battle. Sector capture comes in 0.2.

## Start a battle

1. Use **Java 21**, **NeoForge 21.1.262**, [TaCZ 1.2.0-hotfix2](https://modrinth.com/mod/timeless-and-classics-zero/version/ynVt8gti) and the Sectorfall JAR. Put both JARs in `mods`. For a server, use matching mods and packs on both sides.
2. Create a new Creative Superflat world. Enable commands and use Peaceful difficulty to avoid slimes. For a clean arena, turn off mob spawning in the world creation rules.
3. Stand on the ground facing an open area. Allow about 80 blocks across and 50 ahead for the larger battles. The formations line up to the left and right of your view. If a rank is blocked, reposition on clear ground.
4. Run `/og battle 10 40`. Iron helmets mark troopers and gold helmets mark droids. Fly up for a better view. The action bar shows survivors and elapsed time. The last army standing wins.
5. Run `/og clear`, then `/og battle 25 100` or **`/og battle 50 200`**. See [test results](RESULTS.md) for settings and measured performance.

To participate, start a battle, take `/og kit`, run `/og join` and switch to Survival or Adventure. You can also take the kit and enlist before deployment. Droids can target enlisted players. Use `/og leave` to withdraw. The match ends when an **NPC** army is eliminated, even if a player survives.

## Commands

Commands require permission level 2. Run `/og` for a reminder.

| Command | Action |
| --- | --- |
| `/og battle 50 200` | Start a new battle with 50 troopers and 200 droids. The hard limit is 500 live NPCs per dimension. |
| `/og spawn humans 10` or `/og spawn droids 40` | Deploy a single side. Change position to leave space for new ranks. |
| `/og kit` | Issue the trooper weapon and ammunition. Leave two inventory slots free. |
| `/og join` or `/og leave` | Enter or leave the trooper side. Creative and Spectator players remain safe from NPC fire. |
| `/og stats` | Show survivors, casualties, shots, distinct shooters, bodies, elapsed time and average server tick time. |
| `/og pause` or `/og resume` | Halt AI and discard NPC shots in flight, or restart combat. Minecraft and body cleanup keep running. |
| `/og clear` | Remove this dimension's battle units, bodies and tracked NPC projectiles. Reset counters and enlistment. Keep issued items and effect settings. |
| `/og effects off` or `/og effects on` | Toggle new impact particles and limb separation. Default on. |
| `/og corpses 32` | Set the body cap from 0 to 100. Zero removes bodies immediately. |
| `/og lifetime 4` | Set body lifetime for future deaths from 1 to 30 seconds. Default 3.5 seconds. |
| `/og particles 24` | Limit impact groups per server tick from 0 to 64. Default 24. |

## Weapons and visuals

The mod uses TaCZ's own shooting, projectiles and hit handling. If installed, the optional [SWB v1.9alpha pack](https://www.curseforge.com/minecraft/customization/tacz-starwars-gunpack/files/9049693) supplies `swb2:dc15a` and `swb2:e5`. Use the TaCZ universal conversion of that pack in `tacz` with [LesRaisins Tactical Equipements 0.4.4](https://modrinth.com/mod/lr-tactical/version/8PKufdk5) and [Gunsmith Lib 7.5.1](https://www.curseforge.com/minecraft/mc-mods/gunsmith-lib/files/10660710). Do not load the original pack and its conversion together. Each missing rifle falls back to the AUG from the TaCZ default pack.

No gunpacks or third-party mods are redistributed here. Units use vanilla humanoid and skeleton models. Troopers show red impact particles and droids shed sparks and metal particles. One limb separates visually on death and disappears with the body. There is no independent limb physics.

## Limits

Keep the arena loaded. Battles and settings are session-only, with one battle per dimension. Use open terrain. Buildings, unloaded chunks and very long distances can leave fighters unable to reach a target. Use `/og clear` before leaving the arena. Friendly-fire protection applies to Sectorfall units. Ordinary player shots can still hit unrelated mobs. This alpha has no campaign, capture points, custom character models or vehicles.

## Build and test

Use GitHub-hosted Actions for all builds, tests, Minecraft runs, simulations, benchmarks and rendering. Keep local work lightweight. Do not fall back to local or self-hosted execution. Use official pinned downloads, verify checksums and keep third-party files in temporary runner storage. Never publish private files or redistribute dependencies.

The [alpha workflow](.github/workflows/alpha.yml) builds with JDK 21, verifies the TaCZ SHA-256 and runs the packaged JAR on a GameTest server. It checks stock TaCZ, converts the optional pack on the runner and runs a second test with SWB. Download the Sectorfall artifact from a successful run and extract the JAR.

For an additional client trial on a hosted runner with a display, use the Gradle properties `-PfieldTest -Psizes=10,25,25,25,50,50,50,100` with the `runClient` task. This creates a new Superflat save under `run/client`, runs the battles, takes screenshots and exits. Check the log for `SFTEST PASS` or `SFTEST FAIL`. Both test harnesses are excluded from normal builds.

See the [roadmap](ROADMAP.md) for later releases.
