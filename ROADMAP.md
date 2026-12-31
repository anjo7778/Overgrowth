# Overgrowth roadmap

**Goal for 1.0** · Fight alongside human infantry to capture, lose and retake city sectors against much larger plant swarms.

**Current milestone** · Alpha 0.1, First Contact. All work below is planned. The immediate question is how many soldiers and plants can fight together while the player can still aim, move and reload smoothly.

## Path to 1.0

Only Alpha 0.1 has a detailed build plan. Use playtests to decide how much the later milestones need. Each release should leave a playable battle behind.

| Milestone | What the player gets | How we know it works |
| --- | --- | --- |
| **0.1 · First Contact** | Join or watch a large infantry battle on flat terrain. | Both sides can win. Battles can be cleared and repeated. Publish the largest tested stable formation. |
| **0.2 · Hold the Point** | Fight over one sector with one visible capture point. | Either side can capture and retake it. An empty or tied point stops progress. Ownership survives a reload. |
| **0.3 · Frontline** | Fight across three connected sectors. Nearby forces reinforce the contested boundary. | Taking the middle sector shifts the next attack. Losing it moves the fight back. Repeated recaptures cannot multiply reinforcements. |
| **0.4 · City Block** | Play the same three-sector fight through streets, intersections and cover. | Both armies reach the objectives by more than one approach. Test the same force sizes on open ground and in the city. |
| **Beta · Balance and stability** | Play a full battle from first contact to victory or defeat. | Test saves, restarts, repeated battles and a long session. Fix stuck units, broken captures and accumulating effects. |
| **1.0 · Sector Warfare** | A stable infantry campaign across connected city sectors. | A fresh world supports a complete campaign. Publish setup instructions, tested battle sizes, settings and known limits. |

## Alpha 0.1 · First Contact

One infantry type, one melee plant, one TaCZ assault rifle. Plants should fall quickly in the open and threaten the line through numbers while soldiers reload. A player should be able to watch the battle unfold without directing either army.

| Build | Work | Playtest before moving on |
| --- | --- | --- |
| **dev1** | Set up Minecraft 1.21.1, NeoForge, Java 21 and required TaCZ. Register both factions and a test command. | Start a clean client and dedicated server. Join the test world, check faction hostility and record the exact dependency versions. |
| **dev2** | Give the player and one soldier the same rifle. Implement sight checks, aiming, bursts, ammo use, reloads and friendly-fire prevention. | Both can hit a target and reload. The soldier holds fire behind cover or when an ally blocks the shot. No duplicate hits or sounds. |
| **dev3** | Add one fragile melee plant that finds humans, closes distance, attacks and switches targets. | One soldier wins at range. A plant can kill an exposed human up close. A dead target releases its attackers. |
| **dev4** | Spawn opposing formations, let the player join or spectate and track casualties. | Run 10 vs 40, then 25 vs 100. Check clustering, target selection, battle resolution and cleanup. Save a performance baseline before adding effects. |
| **dev5** | Add human blood, dismemberment and corpses, plus plant sap, severed stems, leaves and fragments. Cap debris and corpse lifetimes and counts. | Compare the same battle with effects on and off. Confirm dismemberment is visible, cleanup respects limits and each death counts once. |
| **dev6** | Finish battle controls, pause, statistics and repeatable resets. | Run three consecutive battles in one world. Reset removes only Overgrowth battle units and effects. Other mobs, blocks and players remain intact. |
| **dev7** | Profile targeting, movement, collisions, TaCZ fire and rendering. Optimize the largest measured cost first. | Repeat the scale tests below. Record the recommended formation and the first size that struggles. |

### Proposed battle commands

| Command | Expected result |
| --- | --- |
| `/og battle 50 200` | Start two opposing formations with 50 humans and 200 plants. |
| `/og spawn humans 50` or `/og spawn plants 200` | Add one side independently. |
| `/og stats` | Show living units, deaths by faction, elapsed time and server tick timing. |
| `/og pause` and `/og resume` | Stop and restart battle AI and new attacks without freezing the whole world. |
| `/og clear` | End the test and clear its units, remnants and counters. |

### Battle size and performance

Count living, individually simulated combatants fighting in the same loaded area. Record the player separately. A thousand enemies spawned over several waves does not count as a thousand fighting at once.

| Test | Soldiers | Plants | Total |
| --- | ---: | ---: | ---: |
| First formation | 10 | 40 | 50 |
| Minimum goal | 25 | 100 | 125 |
| **Primary goal** | **50** | **200** | **250** |
| Stretch | 100 | 400 | 500 |
| Experimental | 200 | 800 | 1,000 |

These are targets. No capacity has been measured yet.

1. Use the same flat map, spawn spacing, camera position, render distance and graphics settings. Warm up the world first. Record hardware, versions and settings.
2. Run each size three times with TaCZ and default gore enabled. Log how many units actually engage, plus the time spent near the starting count. Measure the opening clash separately from cleanup.
3. Aim for **20 TPS and 60 FPS** during combat on the reference PC. Record average FPS, 1% lows and 95th-percentile server tick time. Flag sustained ticks over 50 ms or visible stalls during firing and reloading.
4. Use spark to identify expensive work. Compare gore on and off, then compare the client with and without Sodium. Change one variable per comparison.
5. Repeat the largest stable fight after clearing the field. Check for leftover entities, memory growth and worsening frame times. Publish the results even if the 250-unit goal needs more work.

**Release decision** · Ship the smallest complete battle that meets the minimum goal consistently. Recommend the largest formation that passed three runs with default effects. If 125 falls short, prioritize the measured bottleneck before adding sector logic. The 500- and 1,000-unit tests do not block release.

## Reuse before rebuilding

| Candidate | First check | Keep it if… |
| --- | --- | --- |
| Afterfall TaCZ soldier firing and reload tests | Reproduce one NPC firing, consuming ammunition and reloading in isolation. | The behavior works without Afterfall's settlement or zombie logic and scales to several shooters. |
| Gore and dismemberment from existing projects | Locate the source and verify reuse rights, rig compatibility and cleanup behavior. | Human and plant effects can be limited independently. Otherwise build the smallest effects needed for dev5. |
| Faction checks, targeting, models and animation | Inspect existing projects when a specific need arises. | A small, permitted component saves work and passes the same battle tests. |

Keep Overgrowth independently installable. Record the source, version, license and required credits for anything reused. Do not redistribute third-party mod files with the project.

## Scope through 1.0

- Sector ownership determines where the fighting happens. All sectors use the same capture rules. No production, resource bonuses or economy.
- Keep one soldier and one plant until playtests identify a specific gap. Extra classes and weapons are optional ideas.
- **Vehicles are strictly post-1.0.** No vehicle dependencies, implementation, integration or testing before release.
- Revisit vehicles and sector benefits separately after 1.0. Neither has a scheduled update.

## Civilian roadmap

Civilian behavior stays separate from combatant AI. Civilians never count toward capture strength or reinforcement tickets. The first infantry prototype keeps its current scope.

| Proposed milestone | Civilian gameplay |
| --- | --- |
| 0.3 | Prepare neutral AI with threat detection, fleeing and shelter selection. Keep civilians out of standard matches until City Warfare. |
| 1.4 City Warfare | Introduce city residents, shelters, evacuation routes and rescue objectives. Reroute when streets collapse. |
| 1.6 Living Bases | Receive evacuees at aid stations and camps. |
| 1.7 Regional Warfare | Track displacement, safe destinations and regional survival. |
| 2.0 War for Earth | Persist survivors, returns and reconstruction between battles. |

An isolated GitHub compatibility check may load Superb Warfare with official TaCZ before 1.0. Vehicle gameplay stays post-1.0.