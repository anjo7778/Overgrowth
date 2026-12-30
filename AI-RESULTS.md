# RC12 Conquest AI field report

[Hosted run](https://github.com/anjo7778/Overgrowth/actions/runs/52815708835) · [Implementation](https://github.com/anjo7778/Overgrowth/tree/deaa3b1151971bae1b9f8fd251f11723c3196b98/src/main/java/dev/sectorfall) · [Mirrored tests](https://github.com/anjo7778/Overgrowth/blob/deaa3b1151971bae1b9f8fd251f11723c3196b98/src/field/java/dev/sectorfall/PressureCheck.java) · [Temporary download](https://github.com/anjo7778/Overgrowth/actions/runs/52815708835/artifacts/18267498760) · [Play guide](CONQUEST.md)

Both factions passed all five pressure cases. The two advance cases test the same requirement on different ownership states. The independent score, role and ticket rules are unchanged. All 40 production class files matched the playable JAR byte for byte. No test harness, private art or third-party mods are included.

## Observed behavior

| Requirement | Troopers | Droids |
| --- | --- | --- |
| Advance under fire and remain through capture | **Pass** · D entered on tick 147, captured 206. Hostile E entered 140, captured 199. | **Pass** · D entered 143, captured 202. Hostile B entered 143, captured 202. |
| Hold a contested friendly point | **Pass** · A held, 130/130 ticks inside under contest | **Pass** · G held, 130/130 ticks inside under contest |
| Reinforce while protecting donors | **Pass** · 2 sent, 2 arrived, first on tick 205. Minimum 2 guards each at B and C. | **Pass** · 2 sent, 2 arrived, first on tick 204. Minimum 2 guards each at E and F. |
| Break pursuit, return and defend | **Pass** · Break on tick 1, back inside A on 51. Took a hit on 115 and fired on 116. Opponent lost 372.6 HP. | **Pass** · Break on tick 1, back inside G on 48. Fired on 125 and took a hit on 129. Opponent lost 324 HP. |

The attackers started 25 blocks out, took hits before entering the six-block radius and remained inside for all 60 capture ticks and another 20 ticks. Neither starting ownership nor a destination order counted as capture. Each support pair began at least 32.3 blocks from its target. Both original soldiers reached the intended ring and both fired in each scenario. The threatened point never had fewer than two defenders inside. Each return case started with an outbound path to a point 37 blocks away. The measured soldier broke off at 12.07 blocks and stayed in the ring after returning. A live challenger moved into range at tick 110.

### Sampled positions and fire

Times are ticks since each setup. On order counts ticks with the requested point as destination. Entry and inside counts come from actual positions. In the reinforcement case the tracked subject below is an original home guard. The arrivals above track the two mobile reinforcements separately. Incoming shot is the first shot from the opposing shooter. A dash means the tracked individual took no hit. Outgoing fire can precede incoming fire. Health lost by the opposing shooter includes all participating allies.

| Side | Case | Verdict | On order / ticks | Start → end, blocks | Entry | Inside, ticks | First shot in / hit in | First outgoing shot | Opponent HP lost |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| troopers | NEUTRAL | PASS | 226/226 | 25 → 0.2 | 147 | 80 | 53 / 70 | 27 | 455.4 |
| droids | NEUTRAL | PASS | 222/222 | 25 → 3.72 | 143 | 80 | 51 / 60 | 45 | 792 |
| troopers | HOSTILE | PASS | 219/219 | 25 → 2.29 | 140 | 80 | 42 / 43 | 37 | 455.4 |
| droids | HOSTILE | PASS | 222/222 | 25 → 1.1 | 143 | 80 | 51 / 52 | 38 | 540 |
| troopers | HOLD | PASS | 130/130 | 0 → 0.92 | 1 | 130 | 38 / 39 | 26 | 455.4 |
| droids | HOLD | PASS | 130/130 | 0 → 0.83 | 1 | 130 | 37 / 38 | 25 | 360 |
| troopers | REINFORCE | PASS | 235/235 | 1.5 → 1.89 | 1 | 235 | 29 / — | 51 | 1044.9 |
| droids | REINFORCE | PASS | 234/234 | 1.5 → 1.82 | 1 | 234 | 36 / 45 | 33 | 1204.2 |
| troopers | RETURN | PASS | 210/210 | 12 → 2.8 | 51 | 160 | 114 / 115 | 116 | 372.6 |
| droids | RETURN | PASS | 210/210 | 12 → 0.78 | 48 | 163 | 128 / 129 | 125 | 324 |

## Full 50 per side

The menu driver chose Heavy and entered the standard match with 49 friendly bots and 50 opponents. Each roster began in 13 groups across four orders. The driver steered toward B and D, used the normal respawn buttons and switched to Marksman. It did not shoot for the player. The 50-per-side route had no injected death, health, sector ownership, score or outcome. All seven objectives had simultaneous occupants at least once. The capture timeline below uses nominal game seconds at 20 ticks per second. T/D means troopers / droids.

| Tick | Seconds | Point | New owner | Tickets T/D | NPC losses T/D | Live bots T/D |
| --- | --- | --- | --- | --- | --- | --- |
| 191 | 9.55 | C | Troopers | 148/149 | 2/1 | 47/50 |
| 201 | 10.05 | E | Droids | 146/144 | 4/5 | 45/46 |
| 204 | 10.20 | B | Troopers | 146/144 | 4/5 | 45/46 |
| 226 | 11.30 | F | Droids | 143/144 | 7/5 | 42/46 |
| 444 | 22.20 | D | Droids | 105/111 | 43/38 | 33/38 |

**Droid win, 0–40 after 943 ticks (47.15 game seconds).** The first capture came with 148 and 149 tickets remaining and the fifth with 105 and 111. The match recorded 1,724 NPC shots, 133 trooper bot losses, 109 droid losses and five player deaths. Troopers spent 12 tickets on sector bleed and droids spent one. Casualties accounted for 247 of 260 spent tickets, or **95%**. A point mattered to the score before depletion, but the round still ended quickly. The earlier [RC11 sample](PLAY-RESULTS.md) took 46 seconds. Single matches cannot establish a reliable pacing or balance change. No ticket or damage retuning was applied.

The normal match ended in defeat for the player. The result screen, fresh rematch, exit, clean arena reopen, retained kit, legacy campaign save fixtures, controlled 8-per-side wins for both sides, draw, recapture, reset and selectable 100-per-side opening passed. The larger match used a scripted casualty for exit coverage. No complete 100-per-side or multiplayer balance result is claimed.

## What the pressure tests exercise

These are separate interventions after the ordinary title match. Each faction takes the same five tests at mirrored coordinates in a disposable seven-sector field. Tests start from the command layout so both teams have home sectors to defend and donate from. The live roster is reduced to the participants needed for that case. No reinforcement wave can supply an extra body during a test.

Participants have 1,000 health and knockback resistance to isolate decisions under fire. The opposing shooter has zero movement speed and uses real TaCZ targeting, cooldowns, ammunition, hit detection and damage. Only the reinforcement shooter receives a health refill below 500 HP to keep the threat present through the whole approach. Recorded damage includes any restored health. The measured infantry move under their own navigation. Fixtures set starting positions, then sample actual positions every server tick. They never move a subject into a ring, give a side capture credit or set an outcome. The field checks remain outside the playable JAR.

- **Advance** starts a soldier 25 blocks away from D or an enemy-owned flank. Incoming fire must begin before entry. The subject must take damage, retain the order, reach the six-block ring and stay through capture and at least 20 sampled ticks from the capture tick onward. The two advance cases must both pass.
- **Hold** starts a guard in a friendly sector with an intruder. The guard must stay inside through the full observation, keep ownership, face at least 110 contested ticks, take damage and deal damage.
- **Reinforce** puts two defenders at the threatened home and four at each of two donor points. The test follows the identities dispatched from the donors. Success requires every dispatched soldier to keep the order and arrive, with at least two guards physically inside each donor ring on every tick. The test uses the 28-slot guard budget and ten live friendly units.
- **Break and return** starts a defender 12 blocks from home with an injected stale enemy lock and a real outbound navigation path. The route must reverse within five ticks, the soldier must return before tick 110 and remain in the ring. At tick 110 only the opposing shooter moves, to nine blocks from the point. The defender must take a hit, fire and damage that shooter. This checks recovery from an existing chase. It does not claim an ordinary match spontaneously produced the seeded route.

## Development evidence

The [first implementation](https://github.com/anjo7778/Overgrowth/commit/971c5ff69ae1e5c0740326ebbde7d7363bf9fc0a) separated field tactics from the setting-neutral score and slot rules. The [first route](https://github.com/anjo7778/Overgrowth/actions/runs/52812485776) resolved in 1,022 ticks, then lost the command-test field during a separate regression after save reopen. [Centering the observer before testing](https://github.com/anjo7778/Overgrowth/commit/f11bc88fe23b3065b96b0a80ed7d6700907e844d) let the harness finish all ten interventions.

The [next run](https://github.com/anjo7778/Overgrowth/actions/runs/52813940139) showed why an order is insufficient evidence. Both sides kept all 300 advance ticks on target in both tests but never stepped inside. They ended 6.82–8.38 blocks from the center. Both holds passed. Reinforcement pressure ended when the test shooter died, and the chase setup had no outbound path. None of those eight failures counted as a pass.

[The navigation correction](https://github.com/anjo7778/Overgrowth/commit/deaa3b1151971bae1b9f8fd251f11723c3196b98) keeps movement yaw available to Minecraft's path controller while aiming the head and sending explicit shot angles to TaCZ. Repeatedly resetting travel yaw toward a shooter behind the unit could prevent the turn into a ring. The fixtures now validate solid ground before starting a route, require a real active path heading outward and maintain the reinforcement stimulus. No fixture health or placement changes apply to gameplay.

## Build

The GitHub-hosted job ran a clean build, the independent rules consumer, packaged server checks with stock TaCZ, pinned optional pack conversion and the 1080p Minecraft field client with Sodium and software rendering. See the [install guide](README.md#install-and-play-conquest). The Actions archive is scheduled to expire January 6, 2027. Extract `sectorfall-1.0.0-rc12.jar` and replace the previous Sectorfall JAR.

JAR SHA-256 `3d5214697487e05a052169d477c14d27e704658ab65f783192f17b13ee653808`.
