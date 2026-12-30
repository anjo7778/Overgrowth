# Factions v0.4 (parallel development)

This branch provides an opt-in Java core. The GitHub workflow compiles and exercises it without launching Minecraft. The current game still uses its existing classes.

## Modules

- `dev.sectorfall.factions`: standalone, Java base only.
- `dev.sectorfall.medical`: standalone v0.5 contract, not gameplay.
- `dev.sectorfall.SectorfallFactions`: the only bridge between them and `ConquestDefinition`.

## Pack format

UTF-8, one entry per line. Blank lines and lines starting with `#` are ignored. `pack` comes first.
IDs are lowercase `namespace:path`. Fields contain no spaces; `_` in `name` displays as a space.
`caps` is optional. Lists use commas, and amounts use `id*number`.

```
pack my:pack
requires example:core
treatment my:organic kind=injury recoverable=true
equipment my:rifle slot=primary
loadout my:basic items=my:rifle*1
role my:guard name=Guard caps=my:hold
unit my:guard role=my:guard loadout=my:basic treatment=my:organic
faction my:watch name=The_Watch size=8 limits=my:guard*8 roster=my:guard*1
squad my:patrol faction=my:watch units=my:guard*4
```

Faction `limits` are per role; `roster` values are bot weights per unit (0 is player-only).
Bot-usable roles must be able to fill `size`. Squads are validated data; no system spawns them yet.

Read files with `FactionPackParser.read`, then pass all available packs and the enabled pack IDs
to `FactionCatalog.load`. Packs are never discovered or enabled automatically.

## Host integration

1. Create one `FactionRoster` per side. Call `join`, `select`, `deploy`, `undeploy` and `leave`.
2. Remove `Result.displacedBot` from the world when present. Call `fillBots` to top up.
3. Pass a `Matchup` to `SectorfallFactions.resolve`; an empty one returns the legacy definition.
4. Keep `FactionRelations` separately. Swapping sides does not alter it.

Before enabling this in production:

- Supply a map from faction role IDs to the existing `Conquest.Role` names where legacy code expects
  them. Those names were not in the supplied context, so none are assumed. Mapped names must be unique.
- Legacy `Team.botRole` cycles roles evenly and ignores weights. Use `FactionRoster` for weighted bots.
- The examples use 12 per side. The test also scales their roster limits to 50 and 100.

## Medical contract

Tactical is the default. Casual accepts either care kind; Tactical and Simulation require a match and
currently behave alike. Create one `Life` per deployment. Final loss notifies the host once, even on
repeated or re-entrant calls. If the listener throws, the loss stands and is not redelivered.
