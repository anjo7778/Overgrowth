# Overgrowth

Human infantry fight for control of a city against swarms of fragile, fast-moving plants. A rifleman can cut down a handful of attackers. The real test comes when the whole firing line needs to reload.

**Status — planning.** This repository contains the [development roadmap](ROADMAP.md). There is no playable build yet.

## First playable build

**Alpha 0.1 · First Contact** starts on a flat battlefield with one soldier, one melee plant and one TaCZ rifle. Players can join the human side or watch two armies fight. The first large battle we want to test is **50 soldiers against 200 plants**, with gore and dismemberment enabled. That count is a test target, not a benchmark result.

The next step is a single capture point. Once that works, neighboring sectors will let the frontline move through city streets. Vehicles and sector bonuses stay outside the 1.0 plan.

## Planned setup

| Component | Role |
| --- | --- |
| Minecraft Java Edition 1.21.1 · NeoForge · Java 21 | Development platform |
| Overgrowth | Soldiers, plants, combat behavior, destruction effects and battle controls |
| TaCZ | Required for both player and NPC firearms |
| Sodium | Optional client rendering comparison |
| spark | Development profiling |

Overgrowth will run independently of Afterfall. We will check compatibility and reuse rights before bringing in code or assets from other projects.

[See the build order, battle tests and release goals →](ROADMAP.md)
