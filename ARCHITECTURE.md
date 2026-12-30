# Sectorfall architecture review

Reviewed [RC6](https://github.com/anjo7778/Overgrowth/tree/5bb8a15996bbc2c9489df275a55d33763c00fd8a) on the campaign branch. Keep one NeoForge mod, one installable JAR and the current commands. The deployment and rendering dependencies stay external. The field client and server harness are development sources.

## What the source showed

- [Conquest.java](https://github.com/anjo7778/Overgrowth/blob/5bb8a15996bbc2c9489df275a55d33763c00fd8a/src/main/java/dev/sectorfall/Conquest.java) owned seven points, deployment checks, AI orders, player events, role damage, scoring and display. The field harness wrote its ticket and ownership arrays directly. The team limit lived in Brigadier, with no equivalent check at the match constructor. Capture time depended on Campaign and the rematch command retained only team size.
- [Battle.java](src/main/java/dev/sectorfall/Battle.java) manages one roster per ServerLevel, counts deaths, keeps projectile and body handles, pauses and clears both persistent campaigns and transient Conquest rounds. A respawning player also occupies a roster slot. Treating deployment as a free spawn would exceed the cap. The level-unload path differs between modes.
- [Fighter.java](src/main/java/dev/sectorfall/Fighter.java) combines TaCZ draw, reload, cooling, fire cadence, targeting, navigation, death presentation and client pose interpolation. Battle.nearest scans the other roster. Fighter checks line of sight and scans the firing lane separately. Sampling all three as a single AI number would hide which part changed.
- [CampaignRules.java](src/main/java/dev/sectorfall/CampaignRules.java) handles arena eligibility, vanilla food snapshots, stamina, hostile filters and a clientbound display payload. Server and client temporarily substitute food during a player tick. Inspect death, logout and dimension transitions whenever that ordering changes.
- [Campaign.java](src/main/java/dev/sectorfall/Campaign.java) writes the existing three-point NBT directly under `sectorfall_campaign`. It reads arrays without an explicit schema version or length check. Conquest is transient. Sharing this save as-is would mix three-point and seven-point data.
- [ConquestMenu.java](src/main/java/dev/sectorfall/ConquestMenu.java) originally contained server startup logic as well as rendering and input. [FieldRenderer.java](src/main/java/dev/sectorfall/FieldRenderer.java) uses shared poses. [Rig.java](src/main/java/dev/sectorfall/Rig.java) bakes geometry and [Motion.java](src/main/java/dev/sectorfall/Motion.java) solves limb and weapon poses. Tests must check between-entity state and transitions, including when a model cannot load.

## Implemented in RC7

Files below are under [src/main/java/dev/sectorfall](src/main/java/dev/sectorfall).

| File | Responsibility | Invariant |
| --- | --- | --- |
| ConquestSettings.java | Immutable, validated settings per round | 4–100 per side. Default tickets are the larger of 40 or three per slot. Capture takes 60 ticks, bleed runs every 40, and up to 16 bots return per side every 80. Clearance is 16 blocks. Timeout is 12,000 ticks. |
| ConquestRules.java | Java-only ownership, pressure, contests, ticket loss, spawn eligibility and outcomes | Private arrays. Read occupancy for one tick, report changed points as bits, apply bleed after capture, then latch the result. Reject repeated ticks, malformed counts and negative occupancy. A side with zero tickets cannot deploy. |
| Conquest.java | Server roster, positions, world checks, attendance, orders and effects | Collect counts on active server ticks. External actions cannot set scores. Keep units in the world adapter. |
| Orders.java and Battle.java | Host controls, rematch, world lifecycle, combat deaths | Reuse the full settings value on rematch and create new scoring state. No score or roster sharing. Keep command bounds consistent with validation. |
| ConquestDisplay.java | Chat, status, clock, map and particles | Read server state and format output. No score mutation. |
| ConquestMenu.java and ConquestLaunch.java | Setup UI and single-use integrated server request | The server checks the newly named world, player count, terrain and settings. This shortcut has no multiplayer control packet. |

The default rules remain the same. Changing settings currently requires code. No new config file, player settings screen, save migration, extra mod or external framework is required. The legacy campaign still owns its own capture time and victory paths.

## Next changes in order

These are proposals. Each row can ship independently after its checks pass.

| Priority | Boundary | First verification |
| --- | --- | --- |
| 1 | Keep authoritative inputs in Orders and roster handling in Conquest. Isolate player join, death, respawn and disconnect bookkeeping before any new client controls. For future synchronization send a round ID and revision with read-only scores, validate player, permission, round and eligibility on the server for every action. | Two clients, a late join, stale role choice, end during respawn, leave and dimension transfer. Never exceed the team limit. |
| 2 | Move TaCZ operation out of Fighter behind a small combat helper. Separate damage and final casualty accounting from body visuals in Battle.killed. Reserve one terminal event for ticket debit. Any future medical outcome would be decided before it. | Check canceled damage, team protection, player and AI deaths, simultaneous final losses and a second event for one casualty. |
| 3 | Separate Battle.nearest and Fighter lane checks from Conquest.assign and path requests. Profile candidate counts, repeated paths and stuck units before considering spatial indexing. | Compare distributed and concentrated combat at matching live counts. Keep defense coverage and shots, record tick tails and allocation. |
| 4 | Consolidate role and equipment values in Armory before exposing data-driven definitions. Validate gun IDs, quantities, team, role and fallback pack at reload. Keep physical armor and body state separate from appearance. | Both supported weapon paths, missing entries, no extra kit on rejoin, identical damage at role thresholds. |
| 5 | Retain Rig for baked geometry, Motion for animation and FieldRenderer for drawing. Keep any later collision or physics state distinct from pose interpolation. Measure visible units, model submission and held-item work separately. | Synthetic joint, contact, recoil and socket tests plus private visual acceptance. Check that distance optimizations preserve aim and silhouettes. |
| 6 | Split player food and stamina lifecycle from spawn filtering. Keep StaminaHud and ConquestDisplay as views. Test focus, narration and scaled layouts before extending the menu. | Zero hunger, full exhaustion, logout, respawn, return to unrelated worlds, accessibility controls and no stale HUD. |
| 7 | Introduce a versioned Campaign reader only when a schema change is needed. Retain unversioned reads, validate point counts before applying state and preserve unknown data on failure. | Generated old-schema fixtures, malformed inputs, save/reopen, two victory paths and migration idempotence. |
| 8 | Keep Meter disabled during normal play. Move timing aggregation out of FieldTest as sample types grow. | Track frame and tick percentiles, heap, alive counts, shots, renderer and world cleanup. Compare equivalent runs. |

## Verification

[RC5](https://github.com/anjo7778/Overgrowth/actions/runs/52774188381) covered campaign health, stamina sync and removal, spawn and damage isolation, armed combat, campaign reloads and synthetic rendering. The [RC6 run](https://github.com/anjo7778/Overgrowth/actions/runs/52776172366) is the Conquest comparison.

[RuleCheck.java](src/field/java/dev/sectorfall/RuleCheck.java) exercises valid and invalid settings, exact capture timing, outnumbered contests, ticket order, outcomes, round isolation and generated NBT round trips. [ConquestCheck.java](src/field/java/dev/sectorfall/ConquestCheck.java) exercises the actual server and client, including player replacement, death, deployment, rematches, two 200-unit profiles and the fresh-world title shortcut. The development tests run on GitHub-hosted infrastructure. Historical [release checks](RELEASE.md) remain in force. Synthetic rig results cannot establish final model quality or hardware performance.

[RC7 verification passed](https://github.com/anjo7778/Overgrowth/actions/runs/52778588722). The [comparison](CONQUEST-RESULTS.md) records the slower client timings, different runner CPU, deployed and remaining counts, heap and tick percentiles. [V6 artist handoff](V6-ART.md) covers the independent appearance layers and distance comparison.

## RC9 update

The [reusable Conquest boundary](CONQUEST-CORE.md) adds independent team, role and objective definitions to the existing rules. [RC8 renderer measurements](V6-RESULTS.md) support keeping the cache experiment in development sources only.
