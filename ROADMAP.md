# Sectorfall roadmap through 2.0

**Conquest first.** RC11 provides a playable standalone infantry match. The next gameplay check is pacing across full rounds. Finish the 1.0 foundations alongside the 1.1 Conquest preview. Future versions describe the proposed order of work. A working preview does not close the [release checklist](RELEASE.md).

[Play Conquest](CONQUEST.md) · [Architecture review](ARCHITECTURE.md) · [Campaign evidence](RC4-RESULTS.md) · [Conquest evidence](CONQUEST-RESULTS.md) · [Early field notes](RESULTS.md)

## Verified on hosted runners

- **1.0 foundations** · Open-field infantry, TaCZ combat, effects, capture and recapture, reinforcements, two campaign reloads, connected fronts, city victories, cleanup and synthetic animation tests. [RC4](https://github.com/anjo7778/Overgrowth/actions/runs/52763727586) includes 100 vs 400 open and city comparisons. [RC5](https://github.com/anjo7778/Overgrowth/actions/runs/52774188381) added checks for hostile filtering, wildlife, food-independent healing, stamina and restoration.
- **1.1 preview** · [RC6](https://github.com/anjo7778/Overgrowth/actions/runs/52776172366) exercised an 8 vs 8 match, player replacement, respawn roles, contested sectors, ticket outcomes, cleanup, rematches, the title setup and two 100 vs 100 openings. Profiled with synthetic rigs and a software renderer. The team cap includes players.

- **1.1 rules** · [RC7](https://github.com/anjo7778/Overgrowth/actions/runs/52778588722) passed settings, scoring and save compatibility checks. See the [comparison](CONQUEST-RESULTS.md) for the slower synthetic frame times on a different CPU.

- **Reusable Conquest** · [RC9](https://github.com/anjo7778/Overgrowth/actions/runs/52784215889) verified an [independent three-point match](CONQUEST-CORE.md) and the seven-point Sectorfall adapter. [V6 synthetic results](V6-RESULTS.md) cover skin and armor layers, contact and renderer comparisons.

- **Conquest presets and profiling** · [Hosted run 52795156988](https://github.com/anjo7778/Overgrowth/actions/runs/52795156988) verified the 50-per-team default and selectable 100. [RC10 measurements](CLIENT-COSTS.md#rc10-results) separate NPC weapon rendering, body geometry and effects. The simplified geometry and props remain experiments.

- **Distance trials** · The [combined experiment](DISTANCE-RESULTS.md) improved both frame tails across four matched blocks on generated rigs. Keep the packaged renderer unchanged pending visual review and representative measurements.

- **Setup and stamina** · [Hosted transition check](https://github.com/anjo7778/Overgrowth/actions/runs/52803727915) verified the setup controls at five logical sizes and exhausted stamina on arena exit and return. See the [checklist](RELEASE.md) for input and visual checks that remain open.

- **RC11 playable Conquest** · [Hosted gameplay evidence](PLAY-RESULTS.md) covers a full default round, respawn, result, rematch, exit, saved arena reopen and the selectable 100-per-side opening. Five neutral sectors now separate the home bases in title-created matches.

- **RC12 Conquest orders** · [Ten mirrored checks and a full match](AI-RESULTS.md) verified actual point entry, capture, contested holds, reinforcements with guards left behind and return under fire. The 47.15-second sample still spent 95% of tickets on casualties.

## In progress

| Milestone | Playable scope | Remaining evidence |
| --- | --- | --- |
| **1.0 · Infantry foundation** | Keep the existing open, hold, front and city modes. Scope stamina, hunger removal and vanilla hostile filtering to the arena. Maintain animation, damage and weapon alignment. | [V6 artist handoff](V6-ART.md), full movement and combat transitions, grounded feet and bodies, both hands on weapons, armor clearance, real-model appearance and sustained performance. Check private visuals separately from hosted synthetic tests. |
| **1.1 · Standalone Conquest** | Lightweight Sectorfall title entry, one large field, seven spread objectives, safe reinforcements, modular rules, 50 per team by default with 100 selectable, including players. | Tune casualty-heavy rounds. Check repeated matches, safe deployment queues, both result screens, multiplayer joins and disconnects, role balance and menu accessibility. Target sustained 60 FPS at 1080p with 100 per side, real models and the target RTX 3070. Software-rendered results cannot close that goal. |

**Instant Action** means quick setup for an isolated skirmish without persistent career progression. The current open-field command is its starting point. **Conquest** has its own seven-point ownership, ticket economy, class deployment, victory and rematch rules. Standalone play remains available independently of later campaign work.

## Proposed sequence

| Version | Focus | First useful playtest |
| --- | --- | --- |
| 1.2 | Squads and expanded classes, removable armor over normal skins, helmet HUD | Change roles and remove the helmet without losing the underlying skin or retaining its display. |
| 1.3 | Tactical AI, forward operating bases, logistics, medical outcomes and ragdolls | Reinforce a contested base and handle a casualty without charging tickets twice. |
| 1.4 | ARF recon, limited earned ARC reinforcement, CIS counterparts and specialized infantry | Compare scouting and earned reinforcement access on both sides. |
| 1.5 | Ground vehicles | Verify passengers, infantry counterplay, dismounts and cleanup. |
| 1.6 | Aviation and LAAT transport | Pick up infantry, fly to a contested zone and land safely. |
| 1.7 | Jedi, CIS leaders and heroes | Check encounter limits and infantry viability. |
| 1.8 | Planetary battlefields | Change terrain and objectives without changing core match rules. |
| 1.9 | Kamino, Venator life, persistent soldiers and careers | Save a soldier's history across training, deployment and return. |
| 2.0 | Living Clone Wars campaign, regiment deployments and a seamless transit goal | Follow a regiment through connected deployments and return to a persistent front. |

## Open decisions

- Decide whether the seven points and current ticket, spawn safety and bleed values suit sustained multiplayer. Team size is selectable today. The other settings are internal.
- Choose squad command depth, class limits, armor inventory rules and helmet information after infantry playtests. V6 rendering support and removable layers can be prototyped before the full equipment system.
- Sector bonuses, equipment-dependent block destruction, specialized career progression, planet scale and seamless transit feasibility remain open. No delivery dates are assigned.
