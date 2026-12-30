# Sectorfall roadmap through v2.0

**Conquest comes first.** This is the current milestone order for Sectorfall. It supersedes the earlier plan that put standalone Conquest at v1.1. RC numbers identify builds. Keep existing tags, save formats and artifact names independent of these planning milestones.

**Single-player is the release target.** One human plays alongside AI allies against AI opponents. Include the player in team limits. Every required role, rescue, transport and mission must work without another human or a dedicated server. Test the integrated server, pause, save, reload and safe exit. Keep existing compatibility where practical. Multiplayer work does not gate release. Bot-only balance trials supplement the solo player flow.

**Current focus — v0.3.** The v0.2 match loop is playable in RC13. Keep the AI, pacing and faction studies below on the main branch. Develop the v0.4 faction and class system and prepare v0.5 medical interfaces in parallel on an isolated branch. Integrate after the v0.3 checks. Keep existing models and weapons for these tests. Weapon redesign, standalone rendering experiments and career work are deferred.

[Play Conquest](CONQUEST.md) · [Release checks](RELEASE.md) · [Architecture review](ARCHITECTURE.md) · [Faction study](FACTION-STUDY.md)

## Conquest through v1.0

| Milestone | Scope | What to verify |
| --- | --- | --- |
| **v0.2 · Playable Conquest** | Title menu, setup, classes, seven objectives, tickets, respawns, arena stamina and hunger removal, hostile filtering, results and rematches. Default 50v50, selectable 100v100, four lengths. | Finish a round, redeploy, rematch, exit and reopen safely. Keep testing preset balance in v0.3. |
| **v0.3 · Tactical AI and balance** | Squad coordination, individual cover and self-defense, objective orders, reinforcement and pacing. | Complete the studies below for both factions, including sustained performance and playable build checks. |
| **v0.4 · Classes and equipment** | [Faction interface](#factions-module-requirements), Rifleman, Heavy, Medic, Engineer, Recon, squad leaders, loadouts, military inventory, removable Phase II armor over normal skins and a helmet HUD. | Switch roles, retain the underlying skin and clear the HUD when the helmet comes off. |
| **v0.5 · Medical and combat systems** | Independent Medical module, three realism presets, casualty carries, dragging with sidearm fire, treatment, revives, gore, ragdolls, droid repairs and corpse management. | Separate recoverable and fatal damage, charge tickets once and bound cleanup costs. |
| **v0.6 · Vehicles** | Ground vehicles, walkers, crews, passengers, vehicle AI, anti-vehicle equipment, LAAT transport, medical evacuation and the independent Destruction module foundations. | Board, transport and dismount players and NPCs safely, including the [LAAT survival checks](#laat-transport-and-survival) and round cleanup. |
| **v0.7 · Battlefields** | Larger planetary maps, trenches, bunkers, fortifications, forward bases, logistics, resupply, structural collapse, debris and dynamic routes. | Verify routes, spawn safety, supply access and reset on multiple layouts. |
| **v0.8 · Elite units and immersion** | [Faction selection](#modular-factions-and-rollout), ARC, ARF, CIS specialists, model and animation improvements, visor damage, weather, EMP effects, night vision and communications. | Check role balance, weapon contact, armor clearance, movement transitions and readability. See the [artist handoff](V6-ART.md). |
| **v0.9 · Optimization and polish** | AI and rendering at scale, distance detail, vehicle performance, single-player stability and balance. | Target sustained 60 FPS at 1080p with real models on the RTX 3070 in 100v100. Report crowded and dispersed frame times, tick costs and memory. |
| **v1.0 · Stable Conquest** | Polished standalone tactical warfare with reusable rules in one mod. | Pass clean-install, save, solo gameplay, AI teammate and performance checks. Review outstanding [release evidence](RELEASE.md) before release. |

Keep the [independent rules](CONQUEST-CORE.md), fictional test match and default Sectorfall adapter working together. Protect existing commands, open-field, hold, front and city modes, saves and [connected campaign regressions](RC4-RESULTS.md). Record campaign evidence separately from Conquest. A hosted pass with synthetic actors cannot verify final visuals or real GPU performance.

## v0.3 acceptance checks

1. **AI** — Target squad and individual intelligence only. Conquest uses no strategic commander at any milestone. Squad leaders make local decisions and individual soldiers execute them. Keep commander logic out of Conquest setup, deployment, scoring, targeting and reinforcement. The registered commander-enabled comparison is research only. Keep RC12 as a reference. Verify that the active gameplay path runs without commander decisions. Test both factions under pressure. Measure movement through capture, garrisons, reinforcements arriving without stripping donors, pursuit breaks, returns, self-defense, covering fire, squad decisions and actual cover use. Compare warmed, alternating AI trials with scoring fixed, matched seeds, camera, settings and comparable live counts. Report full rounds and sustained load separately, including pathfinding, TPS, mean and p95 tick time, FPS and slow frames.
2. **Scoring** — Keep AI fixed when comparing ticket rules. Standard is the default at both sizes. Verify menu choices, rematch selection, fresh tickets, reset ownership and cleanup. Use gameplay-driven depletion with slower drain near parity and faster drain near total control. Aim for 65–75% of losses from sector control and 25–35% from casualties. Check comebacks, stalemates, uninterrupted fighting and territory wins despite a kill deficit.
3. **Faction balance** — Follow the [registered study](FACTION-STUDY.md), Standard first. Each size, preset and AI combination needs 15 mirrored seed pairs, at least 30 valid gameplay matches per combination and 480 overall. Target 45–55% wins for each faction without forcing outcomes. Report draws, exclusions, uncertainty, spawn effects, kills, sector holds and reinforcements. Diagnose bias before changing gameplay and validate fixes on fresh seeds. Keep simulations and calibration runs outside the sample. Preserve the registered AI versions. Label commander-enabled results as historical comparisons and test the two-level gameplay mode separately without pooling results.

| Preset | 50v50 target | 100v100 target |
| --- | --- | --- |
| Quick | 5 min | 10 min |
| **Standard** | **15 min** (10–20) | **25 min** (15–30) |
| Extended | 30 min | 45 min |
| Marathon | 60 min | 90 min |

These are pacing targets. Report median and range for completed rounds and investigate misses. Keep [calibration results](CONQUEST-STUDY.md) separate from the registered study.

## Modular factions and rollout

**Conquest remains the priority.** Finish the registered v0.3 Republic–CIS trials with unchanged definitions and scoring. Introduce the faction interface with v0.4 role and loadout work. Keep Republic versus CIS as the default. Start additional playable matchups in v0.8. Later campaign factions do not gate v1.0.

| First milestone | Faction or group | Gameplay |
| --- | --- | --- |
| v0.8 · Conquest | Organic Separatist infantry | Fight independently or alongside droids. Verify organic injuries and mechanical repairs in one mixed army. |
| v0.8 · Conquest | Geonosians | Flying infantry and underground defenses. Test navigation and fair access to objectives. |
| v1.2 · Operations | Pirates | Raid settlements, ambush convoys and use stolen vehicles. |
| v1.3 · Operations | Local planetary militias | Defend towns, stage ambushes and support different sides by region. |
| v1.4 · Operations | Mandalorian Death Watch | Elite jetpack infantry and fortified strongholds. |
| v1.5 · Soldier career | Trandoshan hunters | Tracking, concealment, traps and rescue missions. |
| v1.6 · Venator life | Criminal syndicates | Smuggling, sabotage, assassination plots and weapons depots. |
| v1.8 · Planetary war | Shadow Collective | Coordinate multiple criminal groups while retaining their individual identities. |
| v1.9 · Sector campaign | Rogue Republic forces | Face opponents with comparable equipment and tactics. Use affiliation to distinguish allies from enemies. |

**v0.8 match selection.** Offer the Republic against the CIS, organic Separatists, Geonosians or mixed Separatist forces. AI must fill all required roles for a solo player. A mixed roster can fight on a single team with one ticket pool.

**v1.8–v2.0 diplomacy.** Support neutral, allied and hostile relationships that can change with events or player actions. Pirates may attack either army, militias can switch allegiance and syndicates can supply both sides. Save relationships and update targeting, assistance and spawn safety when they change. Introduce three-way encounters through a separate multi-party encounter layer. Preserve the existing two-team Conquest scoring contract.

**Optional future content.** Permit original non-Star Wars factions as opt-in packs for custom matches and other mods. No specific outside faction is approved for production. Keep them out of default Sectorfall campaigns and presets.

### Factions module requirements

- Create a reusable faction catalog and relationship rules independent of Conquest, Medical, Destruction, Minecraft and any specific setting. Ship one Sectorfall mod with built-in definitions and optional data packs. A host can use factions outside a match, and Conquest must still accept its existing two-team definition without the catalog.
- Use stable namespaced IDs for factions, unit profiles, roles, equipment, vehicles and presentation. Define roster weights, limits, AI preferences and capabilities in data. Keep faction identity separate from match side, starting position and biology. Individual profiles select injury or repair behavior, including mixed squads.
- Let the Sectorfall adapter resolve content references, visuals and weapon integrations. Let the encounter assign factions to teams and supply relationships to targeting, friendly fire, rescue, supply and reinforcement logic. Keep objective ownership, tickets and victory in Conquest. Adding a roster with existing capabilities should require no changes to those systems. A new mechanic such as flight still needs implementation.
- Validate missing references, duplicate IDs, impossible rosters and invalid relationships before deployment. Preserve existing saves and commands. If an optional pack disappears, explain what is missing and protect the save from silent substitutions.
- Test a fictional non-Star Wars pair in isolation and through the Conquest adapter. Verify swapped starts, a mixed roster, AI-only allies, a neutral party turning hostile, rematch cleanup and save round-trips. Confirm that disabling optional packs restores the default choices. Keep these fixtures outside the registered faction study.

## Independent medical and destruction systems

**Approved design for v0.5–v0.7.** Follow the [Conquest core pattern](CONQUEST-CORE.md). Keep one installable Sectorfall mod. Build four independently reusable rule modules for Conquest, Factions, Medical and Destruction. Each must work without the others, including outside a match. These are implementation requirements for the milestones below.

- Keep game rules separate from Minecraft world access, rendering, TaCZ, faction names, classes and content packs. Each module owns its settings, state and lifecycle. Use generic identifiers and data definitions. Keep Sectorfall equipment, droids, vehicles, effects and UI in adapters.
- Route events through the host. Destruction reports impacts and changed terrain. The host can apply ordinary damage or pass impacts to Medical, then update AI navigation and cover. Medical reports incapacitation, recovery and final loss. The Conquest adapter applies the configured casualty cost once per final loss. A rescue, a revive or a repeated event cannot spend an extra ticket.
- Allow independent enablement. With Medical disabled, keep ordinary damage and respawn. With Destruction disabled, keep the battlefield intact. Without Conquest, neither module expects teams, sectors or tickets. The server owns outcomes and synchronizes only relevant changes to clients.
- At each milestone, test the new core in isolation with fictional content. By v0.7 exercise all eight Conquest, Medical and Destruction on/off combinations, including all disabled for regression comparison. Verify save/reload, reconnect, duplicate events, cleanup and rematches. Preserve existing saves and commands. Document the smallest example needed to reuse each module in another mod.

### Build or integrate

This is a documentation review for Minecraft 1.21.1 on NeoForge. No third-party mod has been added or benchmarked. Keep the independent cores in charge of outcomes. Prefer a small optional adapter only when it saves work without introducing a second authority for damage, death or world changes.

| Candidate | Published capabilities and license | Decision for Sectorfall |
| --- | --- | --- |
| [First Aid New](https://www.curseforge.com/minecraft/mc-mods/first-aid-new) | GPLv3. Lists a NeoForge 1.21.1 build, downed players and an extension API for custom treatments. | First candidate for optional treatment compatibility. Verify NPC support, TaCZ hit locations and whether its own damage handling can be isolated before integrating. |
| [First Aid Reborn](https://www.curseforge.com/minecraft/mc-mods/first-aid-reborn) | GPLv3 with an LGPL 2.1 API. Intercepts player damage and offers PlayerRevive compatibility. | Alternative if the first candidate falls short. Check for duplicate damage handling. Do not stack health replacements. |
| [PlayerRevive](https://www.curseforge.com/minecraft/mc-mods/playerrevive/files/7454042) | LGPL 2.1. Team-restricted player revival is available. | Consider only for compatibility with existing servers. NPC rescue and exactly-once ticket handling still need independent tests. |
| [Carry On](https://www.curseforge.com/minecraft/mc-mods/carry-on) ([1.21.1 build](https://www.curseforge.com/minecraft/mc-mods/carry-on/files/7393892)) | LGPLv3. Pickup requires two empty hands and other actions are restricted during carrying. | Build casualty dragging in-house. Reuse movement, weapon-state and interaction checks so a sidearm can stay active. |
| [Block Collapse](https://www.curseforge.com/minecraft/mc-mods/block-collapse) | All rights reserved. Server-side Overworld support checks have search limits. The project excludes falling-block impacts and notes chunk boundary limitations. | Use as a comparison for localized checks. Favor our own support and debris rules for designated structures, multiple dimensions, impact damage and reversible arena changes. |

Before adopting a dependency, verify the specific release, license, distribution terms and supported API. Pin the permitted build and verify its hash. Test with and without the adapter on isolated GitHub runners. Compare against existing systems on the same scenarios, including NPCs, TaCZ, cleanup, synchronization and performance at both sizes. If integration requires invasive patches or parallel state tracking, implement the missing behavior using existing damage, AI, weapon, spawning and round lifecycle systems instead.

## v0.5 medical gameplay

Select medical complexity independently of AI, team size and match length. **Tactical is the default.** Apply the same injury and rescue rules to players and NPCs.

| Feature | Casual | Tactical | Simulation |
| --- | --- | --- | --- |
| Revival, dragging and one-handed fire while dragging | Yes | Yes | Yes |
| Local wounds, bleeding and fractures | Off | On | On |
| Blood volume | Off | Simplified | Detailed |
| Heart rate, blood pressure and surgery | Off | Off | On |
| Evacuation once v0.6 is available | Optional | Useful | Required for severe recoverable cases |

- Track head, torso, arm and leg damage, armor penetration, blood loss, pain, shock, movement impairment and unconsciousness according to the selected preset. Distinguish walking wounded, incapacitated, stabilized, recovered and dead. A severe limb loss may be survivable. Fatal injuries prevent revival.
- Provide bacta injectors and dressings, tourniquets, splints, blood substitutes, surgical kits and medical droids through Sectorfall content. Keep v0.5 treatment playable at ground level before transports arrive.
- Use gore and ragdolls for injury feedback. Keep the casualty state authoritative while bodies move. Droids use component damage, dismemberment, sparks, repair and destruction. Limit persistent bodies and effects during large battles.
- NPCs call medics, provide covering fire and move casualties behind cover. Verify that rescuers can interrupt a carry safely if hit, disconnected or blocked. Avoid duplicate bodies, stuck passengers and repeated ticket charges.

| Rescue action | Rescuer firing rules |
| --- | --- |
| Drag a wounded soldier | One-handed weapons only |
| Shoulder carry | No firing |
| Two-person carry | Neither carrier can fire |
| Support a walking casualty | Limited firing |
| Load or unload a vehicle | No firing during the transfer |

Test a rescue under fire from injury through dragging, sidearm use, stabilization and revival. Verify weapon restrictions for each carry type, fatal outcomes, droid repairs and exactly-once loss accounting.

## v0.6 evacuation and structural damage

- Extend vehicle boarding to wounded passengers. Add LAAT medical evacuation, mobile medical stations, field hospitals, transport to rear bases and rescue missions. Verify pickup, interrupted loading, in-flight casualty state, safe unloading, treatment and vehicle loss. Preserve casualty identity through every transfer.
- Start Destruction with designated destructible structures, local wall and floor damage, breaching charges and vehicle weapon penetration. Define structural supports and material resistance independently of the weapon or vehicle delivering the impact. Track only affected regions and bound work per tick. Verify that protected terrain and unrelated builds remain intact.

## v0.7 battlefield destruction

- Evaluate affected supports after damage. Allow a local breach, partial collapse or complete collapse depending on remaining support. Use temporary debris with bounded physics and cleanup. Debris can injure nearby soldiers through the host damage interface.
- Open new infantry routes, invalidate destroyed cover and let squads replan. Test loss of cover during a firefight, a blocked rescue path and an opened breach. Check safe spawning after the terrain changes.
- Restore match-owned changes on reset without overwriting unrelated player edits. Check interrupted rounds, chunk reloads and repeated rematches. Compare enabled and disabled runs under matched 50v50 and 100v100 load. Report tick costs, slow frames, memory, active debris and cleanup time. Maintain separate evidence for hosted and real GPU measurements.

## LAAT transport and survival

Build the flight and passenger foundations in **v0.6**. Exercise them in single-player Conquest first. Operations adds persistent consequences and rescue missions after v1.0.

- AI pilots, escorts and ground crews must handle the entire trip without a second human. The player can board as an ordinary passenger. Apply the same aircraft damage and occupant survival rules to player and NPC transports. No guaranteed landing, scripted loss or special player immunity.
- Resolve risk from active anti-air defenses, escort support, pilot skill, terrain, altitude, available countermeasures, engine condition and flight controls. An AI pilot can evade, use countermeasures, abort, retry, divert to another landing zone, withdraw or attempt an emergency landing. Show the pilot's decision and the new rally point to the passenger.
- Possible outcomes range from a safe landing to landing with damage requiring repairs, an emergency diversion, a crash with survivors or total destruction that can kill everyone aboard. A disabled engine need not mean a fatal crash. Determine injury per occupant from actual impact and damage.
- On a survivable crash, dismount survivors safely, account for casualties, regroup at the wreck or nearby cover, stabilize wounded and request extraction or reinforcements. Friendly AI must be able to rescue the lone player. Let survivors resume the mission if able. Conquest uses its existing loss and redeployment rules. Operations also tracks lost aircraft, personnel, diverted squads and rescue objectives across saves.
- Test all five outcomes, including a flight beside another transport that gets hit. Verify that clearing anti-air threats improves the approach, pilots can abandon unsafe routes, and a downed or dead player cannot strand the game. Check blocked exits, squad reassignment, save/reload, wreck cleanup, no duplicated passengers and exactly-once casualty costs.

## After v1.0 — Operations

Keep Conquest available as a standalone mode. **Commander AI starts in Operations (v1.1) and is reserved for Operations and larger campaigns.** The operation commander allocates reserves and sets regional priorities across battles. Squads and individuals handle local decisions. The shared Conquest rules must work without a commander. **Operations** links battles across one planetary region, with an initial target of 2–6 hours of play across save sessions. This is a pacing goal, not a timer. Treat 200–500 active troops as an experiment subject to performance evidence. Simulate distant battles in aggregate and reconcile units, territory and supplies when the player approaches. Never require the whole region to stay loaded.

| Milestone | Playable addition | Single-player acceptance check |
| --- | --- | --- |
| v1.1 · Beachhead | Start a regional operation with limited reserves, a contested LAAT insertion, air defenses and a forward base. | Secure a foothold or regroup after a diversion. Save and resume with the same roster, reserves and objective state. |
| v1.2 · Supply lines | Capture roads and crossings, escort convoys, manage ammunition and fuel, request artillery and evacuate casualties. | Cut a route and observe the effect on resupply. Reopen it with AI support. |
| v1.3 · Counteroffensive | AI commanders move the front, attack exposed bases and simulate distant engagements. Add day/night transitions, urban breaches, medical posts and persistent destruction. | Lose an assault, defend a fallback position and retake it. Reload without resetting damage or counting distant losses twice. |
| v1.4 · Complete Operations | Link the phases into a replayable regional campaign with attack, defense, rescue, withdrawal and alternative endings. | Finish an operation from insertion to victory or defeat, including a mid-operation save and a failed phase that changes the next mission. |

**Example operation — Iron Tempest.** Land under fire, suppress air defenses and build a beachhead. Escort armor inland through villages and secure crossings. Breach the city and establish a medical station. Assault the command facility and prevent an evacuation. If the city assault fails, the enemy can counterattack supply routes and forward bases. An isolated squad may need extraction before the next push.

## Proposed playable steps from Operations to v2.0

These are proposed stages for playtesting. Each adds a playable experience using existing systems. Keep standalone Conquest and Operations selectable. No delivery dates are assigned.

| Milestone | New experience | What carries forward |
| --- | --- | --- |
| v1.5 · Soldier career | Train on Kamino, choose a regiment and serve across linked Operations. Earn ranks and qualifications through objectives, rescues and service. | Named squadmates, service records, memorials and [career death presets](#career-death-presets) across deployments. |
| v1.6 · Life aboard a Venator | Return to a ship between deployments. Attend briefings, train, refit and respond to boarding alarms or rescue calls. | Ship readiness, roster, equipment and the consequences of the last operation affect the next mission. |
| v1.7 · Orbital campaigns | Play escort, interception, boarding and blockade missions. Connect space battles to ground insertions. | Orbital control affects escorts, supplies and landing options. Aim for seamless atmospheric transit with a cockpit transition fallback if required. |
| v1.8 · Planetary war | Fight across several regions on one planet. Add limited Jedi and CIS leader encounters, including Grievous, Dooku and Ventress, while keeping infantry decisive. | Regional victories open new fronts. Evacuations, damaged bases and lost territory change the planetary campaign. |
| v1.9 · Sector campaign | Link a small group of planets through fleet movement, strategic supply routes and AI-led offensives. Serve where the regiment is deployed. | Off-screen fronts advance during play. Save and resume the same strategic situation without requiring an always-on server. |
| **v2.0 · Living Clone Wars** | Follow a regiment through a persistent galactic war from training to deployments, recovery and redeployment. | Soldiers, ships, resources, planetary control and front lines evolve across missions, even when the player is fighting elsewhere. |

## Death, replacement and career continuity

**Losing a soldier never resets the war.** These are planned rules. Keep the current single-player Conquest work first. Medical complexity controls how injuries are treated. The death preset separately controls what happens after a confirmed fatality.

| Mode | After a fatal injury |
| --- | --- |
| Conquest through v1.0 | Apply the match casualty cost once, return to deployment and allow a class change. No career loss. |
| Operations v1.1–v1.4 | Keep the operation running. Offer control of a surviving squadmate, deployment as a replacement or waiting for the next reinforcement wave, subject to availability. Preserve casualties, depleted reserves, supplies, destruction and territorial control. If nobody can deploy, resolve withdrawal or defeat without trapping the solo player. |
| Career v1.5 through v2.0 | Choose a death preset when starting a career. Carry it across linked Operations and later campaigns. The preset governs the player's identity after death. Regiment history and the strategic save persist in every preset. |

### Career death presets

| Preset | Who returns | Personal progression | Training |
| --- | --- | --- | --- |
| Casual | The same clone returns at the next valid deployment. | Keep personal rank, qualifications, decorations and relationships. | No retraining |
| **Immersive (default)** | The fallen clone dies permanently. Continue as a different soldier in the same regiment. | The successor uses their own record and rank. A new replacement starts fresh. | No mandatory retraining |
| Hardcore | The fallen clone dies permanently. Continue as a new shiny recruit. | Start at entry rank without inherited qualifications, honors or relationships. | Complete recruit training again before active duty |

- Allow medical rescue before death in every preset. Once an injury is fatal, the casualty cannot be revived in the field. Casual returns through redeployment. Apply losses only once across crashes, evacuation, respawn and reload.
- Track clone number, nickname, regiment, rank, qualifications, deployments, service time, medals, squad relationships and personal armor markings by soldier identity. Record permanent deaths as killed in action, archive the service record and add the soldier to the regiment memorial.
- Vacate the fallen soldier's post and let the regiment replace or promote someone. Recover equipment where possible. Keep markings and decorations associated with the original soldier. Surviving squadmates remember their history with the fallen clone and can meet the successor without automatically transferring friendships.
- Preserve current objectives, troop and aircraft losses, supplies, damage, fleet positions and planetary control wherever those systems exist. A replacement rejoins the ongoing conflict. Do not rewind the campaign to undo a death.
- Test all presets with a rescue, fatal ground injury and fatal LAAT loss. Save and reload during replacement, verify one casualty record per permanent loss, and check that only Hardcore requires retraining. Test solo recovery when no squadmate survives and reserves are exhausted.

## Jedi and opposing leaders

**v1.8 · Planetary war** introduces limited Jedi and opposing leader encounters. They remain part of sector and galactic campaigns in v1.9–v2.0. Keep the player’s clone career and infantry objectives central. Earlier Conquest and Operations milestones remain playable without these encounters.

## Open design decisions

Playtests will guide squad command depth, role limits, equipment rules, helmet information, sector bonuses, destruction limits and planet scale. Seamless transit still needs technical verification.

## Hosted evidence by build

- **RC13** · [Package and gameplay checks](https://github.com/anjo7778/Overgrowth/actions/runs/52825197180/job/163520675928) passed 16 AI drills and the player flow. Larger balance and performance studies remain open.

- **Infantry foundations** · Open-field infantry, TaCZ combat, effects, capture and recapture, reinforcements, two campaign reloads, connected fronts, city victories, cleanup and synthetic animation tests. [RC4](https://github.com/anjo7778/Overgrowth/actions/runs/52763727586) includes 100 vs 400 open and city comparisons. [RC5](https://github.com/anjo7778/Overgrowth/actions/runs/52774188381) added checks for hostile filtering, wildlife, food-independent healing, stamina and restoration.
- **Early Conquest preview** · [RC6](https://github.com/anjo7778/Overgrowth/actions/runs/52776172366) exercised an 8 vs 8 match, player replacement, respawn roles, contested sectors, ticket outcomes, cleanup, rematches, the title setup and two 100 vs 100 openings. Profiled with synthetic rigs and a software renderer. The team cap includes players.

- **Conquest rules** · [RC7](https://github.com/anjo7778/Overgrowth/actions/runs/52778588722) passed settings, scoring and save compatibility checks. See the [comparison](CONQUEST-RESULTS.md) for the slower synthetic frame times on a different CPU.

- **Reusable Conquest** · [RC9](https://github.com/anjo7778/Overgrowth/actions/runs/52784215889) verified an [independent three-point match](CONQUEST-CORE.md) and the seven-point Sectorfall adapter. [V6 synthetic results](V6-RESULTS.md) cover skin and armor layers, contact and renderer comparisons.

- **Conquest presets and profiling** · [Hosted run 52795156988](https://github.com/anjo7778/Overgrowth/actions/runs/52795156988) verified the 50-per-team default and selectable 100. [RC10 measurements](CLIENT-COSTS.md#rc10-results) separate NPC weapon rendering, body geometry and effects. The simplified geometry and props remain experiments.

- **Distance trials** · The [combined experiment](DISTANCE-RESULTS.md) improved both frame tails across four matched blocks on generated rigs. Keep the packaged renderer unchanged pending visual review and representative measurements.

- **Setup and stamina** · [Hosted transition check](https://github.com/anjo7778/Overgrowth/actions/runs/52803727915) verified the setup controls at five logical sizes and exhausted stamina on arena exit and return. See the [checklist](RELEASE.md) for input and visual checks that remain open.

- **RC11 playable Conquest** · [Hosted gameplay evidence](PLAY-RESULTS.md) covers a full default round, respawn, result, rematch, exit, saved arena reopen and the selectable 100-per-side opening. Five neutral sectors now separate the home bases in title-created matches.

- **RC12 Conquest orders** · [Ten mirrored checks and a full match](AI-RESULTS.md) verified actual point entry, capture, contested holds, reinforcements with guards left behind and return under fire. The 47.15-second sample still spent 95% of tickets on casualties.
