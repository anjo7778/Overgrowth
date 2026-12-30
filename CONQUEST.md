# Standalone Conquest

Install the [required client mods](README.md#install-and-play-conquest) first. From the title screen choose **Sectorfall / Conquest**. Choose the team size, class, AI and approximate round length, then choose **Create new arena**. This makes a new flat Survival world with commands and keep inventory enabled. It does not update another world's rules. The title shortcut uses standard widgets above the existing Minecraft menu. The setup screen draws a static diagram. Use Back or Escape to return.

**50 vs 50 is the temporary default.** One player joins 49 friendly bots against 50 opponents. Click the size once for 100 vs 100. Smaller 8 and 25 presets remain available. The host fights alongside the troopers. Additional players also replace friendly bots.

## Choosing match length

**Standard** is selected in a new title setup. Click its button to cycle through Extended, Marathon, Quick and Legacy RC12. Changing team size updates the estimate in the same button.

| Length | 50 per side | 100 per side |
| --- | ---: | ---: |
| Quick | 5 min | 10 min |
| Standard | 15 min | 25 min |
| Extended | 30 min | 45 min |
| Marathon | 60 min | 90 min |

These are target game minutes at 20 ticks per second. They set the initial ticket pool. Strong territorial leads can shorten play, while deadlocks or fewer casualties can extend it. The four new presets have no time limit. See the [hosted measurements](CONQUEST-STUDY.md) for actual pacing and test conditions. The smaller practice rosters use the 50-player targets with adjusted rates.

## Play a round without commands

1. Select **Create new arena**. You start with a rifle at a friendly point. Move into a six-block ring to capture it. Read A–G on the action bar for ownership, progress, tickets and the selected length. Legacy rounds display the remaining time. Blue is friendly, orange is hostile, and white is neutral.
2. After a death, press Minecraft's **Respawn** button. Click your class to cycle through the choices and press **Deploy**. Your slot stays reserved during selection. If no owned sector offers a safe spot, the host can deploy in a rear staging lane. When all positions are unsafe the server retries every 20 game ticks. The match keeps running while you choose or wait.
3. At the result screen, select a class and press **Rematch** to start a fresh round on the same field with the same team size, AI and length. Tickets, ownership, progress and hold times reset. The host takes one friendly slot automatically. **Exit arena** returns to the title screen. During live play, use Minecraft's pause menu to save and quit.
4. Reopening an arena save returns to the flat world with its inventory and world settings. The match and bots are temporary. Launch another new arena from the title screen or use the hosting commands below.

The round screens are for the host of a title-created world. Command-started rounds and other players retain the commands below.

## The field

The field needs a clear, loaded area extending 54 blocks east and west and 40 blocks north and south from its center. A title-created match holds those chunks in memory through death, respawn and the result screen. Cleanup releases the tickets. They are never written to the world's forced-chunk list. The seven objectives use existing ground. There are no block edits, fixed world spawns or saved round entities. The first layout prioritizes infantry routes and spawn separation on flat terrain. Buildings and authored scenery are outside this pass.

```
         B                 E

A                 D                 G

         C                 F
```

- From the title menu, blue deploys at A and orange deploys at G. B, C, D, E and F begin neutral. The same opening applies on rematch. In existing worlds, the command setup still gives blue A, B and C and orange E, F and G with D neutral. Use `/sf points` for exact coordinates and current ownership.
- Stand within the six-block ring to capture in three seconds at 20 TPS. An enemy in the ring freezes progress, even when outnumbered. Empty points keep partial progress. Reverse opposing progress before claiming the point. The HUD marks a contest with a red exclamation point.
- Quick, Standard, Extended and Marathon award pressure for every sector after two seconds of ownership. Both teams pay for enemy-held ground. Holding more points increases the opposing loss, capped at the cost of a full sweep. Casualties also cost tickets. The round ends on depletion, with a draw for simultaneous depletion.
- **Legacy RC12** remains selectable for comparison. Each side starts with three tickets per slot, with a minimum of 40. A casualty spends one. Every two seconds the side with fewer sectors loses the difference in tickets. Zero ends the match. At ten minutes, more tickets wins, followed by more sectors, then a draw.
- Bots form temporary groups of up to four. Local guards protect friendly points. Nearby attackers get a shared destination and spread across the remaining points. The server reviews orders once per second, on captures and on reinforcement waves. These groups have no persistent roster or player command menu. Title-created matches return up to 16 bots per side every four seconds at 50 per side, or 32 at 100. Command rounds keep their 16-bot limit. An owned point must be uncontested with no pending capture progress. Spawn checks require free standing room, solid ground and at least 16 blocks of enemy clearance. Title arenas have two rear entry lanes on each side. Only when all regular spawns fail can a team with tickets enter there. Both lanes stay outside scoring rings and use the same ground and clearance checks. This distance does not guarantee cover from ranged fire.

### How squads choose a sector

Both factions reserve guards already in friendly rings before sending help elsewhere. The normal minimum is three guards per held sector at 50 per side and seven at 100, reduced when too few soldiers remain. Enemies within 14 blocks trigger support from the remaining mobile infantry. Soldiers inside an unfinished objective stay to capture it, including while contested.

An enemy within 18 blocks can draw defensive fire. Troops also engage threats near their assigned point from up to 32 blocks and can answer a recent attacker for two seconds within the normal 52-block limit. The point remains the movement target. A path that leads away from the objective is cancelled. [Hosted pressure tests and match timeline](AI-RESULTS.md) distinguish orders from observed movement.

### Squad and individual AI

Conquest uses local squad orders and individual decisions. A defender can take shelter behind a solid obstacle, step out and fire. Nearby teammates share contacts and one squad member can provide covering fire while others move into a ring. A point under threat can receive help from nearby friendly sectors. Match tickets and casualty history do not issue orders. The server staggers local reviews and caps new navigation requests per tick.

RC12 is the test reference. The [registered study](FACTION-STUDY.md) keeps the original commander-enabled version isolated for historical comparison. No strategic commander is part of playable Conquest.

## Infantry

Both teams use the same three roles. They share their faction's existing rifle. Changes apply only in Conquest combat.

| Class | Effect |
| --- | --- |
| Assault | 15% more damage |
| Heavy | 25% less incoming damage |
| Marksman | 40% more damage at 24 blocks or farther, with tighter aim for bots |

Use `/sf class assault`, `/sf class heavy` or `/sf class marksman` to deploy or queue the next life. In a command-started round, select a class or use `/sf join` to return after a Minecraft respawn. Retry after a point clears if all friendly spawns are blocked. Use `/sf leave` to withdraw. Leaving does not renew stamina, issue another weapon or change class mid-life. A new player without a TaCZ gun gets a kit once per round. Existing worlds keep their own inventory and death rules.

## Hosting

The existing command opening and scoring use Legacy RC12. Earlier AI command suffixes are accepted for compatibility and use squad gameplay. The title menu offers all round lengths.

On clear, level ground use `/og conquest` for the default or specify 4 through 100 per team, for example `/og conquest 100`. Join with `/sf join` in Survival or Adventure. Start at the field center with adequate simulation and view distances. Keep the whole field loaded. Leaving the world ends the transient round. For command-started matches, unloading the field can also end the round. `/og pause`, `/og resume`, `/og stats` and `/og clear` apply. Use `/og rematch` after a result for a new round in the same place, then rejoin. Existing open-field, hold, front and city commands remain available separately.

See the [RC11 player path](PLAY-RESULTS.md) for the earlier menu-to-exit checks. Earlier rendering checks used a fresh world and synthetic rigs. They exercise a controlled 8 vs 8 opening, a player taking one slot in the 50 and 100 presets and both preset sizes under spectator observation. The concentrated sample moves the formations close together for the opening only. Both profiles allow real combat losses, movement and reinforcements. Report populations with timing. A menu test opens setup, goes back and starts a separate fresh arena. Final private model appearance, player endurance, multiplayer balance and hardware performance need separate evidence.

See the [RC10 preset and rendering measurements](CLIENT-COSTS.md#rc10-results) for live populations, frame times, server load and the limits of the synthetic trials.
