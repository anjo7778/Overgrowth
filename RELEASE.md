# 1.0 release checklist

**RC12 passed the [hosted Conquest route and AI checks](AI-RESULTS.md). Final 1.0 acceptance remains open.** Earlier [campaign evidence](RC4-RESULTS.md) remains available.

## Completed on GitHub-hosted runners

- [x] Exercise a fresh world, player kit, enlistment, spectator view, targeting and damage filters with TaCZ.
- [x] Test capture and recapture, empty and tied points, linked front, bounded reinforcements, two-sided victories, city placement safety, pause and two world reloads.
- [x] Test a five-minute simulated deadlock, repeated resets and removal of tracked campaign entities.
- [x] Sample joint continuity and held-item origin across 96 poses on each synthetic rig.
- [x] Profile targeting, navigation requests, lines of fire, bullets, impact dispatch, synthetic geometry submission, heap use and campaign cleanup.
- [x] Benchmark 100 vs 400 on open ground and in the city with baseline and tuned settings using software rendering. Record populations, renderer, resolution, FPS, frame-time percentiles, TPS, tick times and heap use.
- [x] Check fractional pose changes, wrapped aiming directions, flat-floor contact for intact bodies and displaced limbs, and packaged version consistency.

## RC5 campaign rules

[Hosted RC5 run](https://github.com/anjo7778/Overgrowth/actions/runs/52774188381) passed on the packaged server and synthetic client.

- [x] Verify monster spawn filtering, target and hit protection, wildlife and fighter exemptions, hunger isolation, food-independent healing, stamina sync, exhaustion, recovery, withdrawal, rejoining and cleanup on a hosted runner.
- [x] [Hosted transition check](https://github.com/anjo7778/Overgrowth/actions/runs/52803727915) with stock TaCZ and Sodium used the [disposable client](https://github.com/anjo7778/Overgrowth/commit/d23c7879d1ccd80468113c10c2e342940287a2a3). The server simulated 160 moving sprint ticks at zero food in a paused arena. It verified the horizontal and vertical limits, then moved the player across the vertical boundary for five ticks. The exhausted reserve persisted. Walking or resting unlocked sprint by the check at 22 ticks after return. The client HUD state switched on, off, on and off. Food changed to 9 outside the arena and remained 9 after cleanup.
- [ ] Inspect the bar visually. Exercise continuous player input through the horizontal boundary and check reserve, HUD and food through death, reconnect and dimension changes.

## RC6 standalone Conquest

[RC6 hosted evidence](CONQUEST-RESULTS.md) includes the synthetic 1080p comparison.

- [x] Check title setup and return, fresh arena and kit, player replacement, class change on respawn, invasion and recapture, ticket outcomes, rematch and cleanup.
- [x] Profile distributed and concentrated 100 vs 100 infantry formations at 1080p using synthetic rigs.
- [x] [Hosted transition check](https://github.com/anjo7778/Overgrowth/actions/runs/52803727915) resized the actual Conquest setup screen to 320 × 240, 480 × 270, 640 × 360, 960 × 540 and 1920 × 1080 logical pixels. At each size the four buttons stayed in bounds without overlap. All four team presets and three role labels fit and cycled. Back returned to the same title screen.
- [ ] Check visual layout, descriptive text and accessibility at different UI scales. Verify multiplayer joins and disconnects, full-length round balance and prolonged frame pacing.

## RC11 standalone player route

- [x] [Hosted route](https://github.com/anjo7778/Overgrowth/actions/runs/52809195952) completed a 50-per-side match through defeat, redeployment, rematch, quit, inventory retention and clean save reopen. The 100-per-side opening and exit passed separately. Both winning sides and the draw passed in controlled rules tests.
- [ ] Check a natural victory screen, prolonged safe-spawn retry and repeated full rounds. Tune the 46-second sample's casualty-heavy pacing. Exercise manual player shooting, multiplayer and the larger match through completion.

## RC12 Conquest behavior

- [x] Both sides passed five [mirrored field cases](AI-RESULTS.md) covering neutral and hostile capture, contested defense, actual support arrivals, remaining guards, chase cancellation, return and live self-defense.
- [x] The 50-per-side route captured five sectors before ticket depletion. The last change occurred with 105/111 tickets remaining. The round ended after 47.15 game seconds.
- [ ] Assess pacing and sector influence over repeated matches. In this sample casualty costs were 95% of tickets spent. The pressure fixtures have extra durability and cannot stand in for a balance test.

## Modular rules and rendering

- [x] [RC7](https://github.com/anjo7778/Overgrowth/actions/runs/52778588722) ran validated scoring and synthetic legacy NBT checks with the complete field suite.
- [x] [RC8 synthetic evidence](V6-RESULTS.md) covered the V6 [appearance contract](V6-ART.md), skin and equipment combinations, socket continuity, damage contact and same-run tier comparison.
- [ ] Inspect private artwork and wearable layers separately before final acceptance.

## Reusable Conquest

- [x] The [independent consumer](CONQUEST-CORE.md) and [RC9 hosted regressions](CONQUEST-RESULTS.md) passed.

## Conquest presets

- [x] [RC10](CLIENT-COSTS.md#rc10-results) verified 50 per team by default, explicit overrides including 100, player replacement, rematch and both field layouts on [Hosted run 52795156988](https://github.com/anjo7778/Overgrowth/actions/runs/52795156988).
- [x] [Joint body and weapon trial](DISTANCE-RESULTS.md) covered four repeated blocks, both live preset sizes, layered transforms and server regression checks using synthetic fixtures.
- [ ] Confirm final geometry and weapon detail transitions visually before adopting the experimental tiers.
- [ ] Demonstrate sustained 60 FPS at 1920 × 1080 with real models on RTX 3070 hardware at 100 per team. Include sustained live counts and frame tails.

## Still required

- [ ] Load both approved private models with their original textures and pose files in the packaged client. Keep all private art and location details outside source control, builds, uploads, logs and artifacts.
- [ ] Inspect blended idle, walk, run, aim, recoil, cooling or reload, hit and death for both models in Minecraft. Check planted feet, two-handed TaCZ contact, head tracking, articulated neck, three-digit grip and armor clearance. Follow the [inspection protocol](RIG-CHECKS.md).
- [ ] Check appearance, prolonged play, player participation and campaign regressions with the actual models and weapons. Verify effects, deaths and cleanup from several angles.
- [ ] Repeat matched profiles with the real models, including distant geometry and particle rendering. Verify the 1080p target on authorized representative graphics hardware.

Only GitHub-hosted runners may run Minecraft. The private art must remain local and may not be uploaded. These constraints prevent the outstanding real-model checks. Keep the candidate label until they pass.
