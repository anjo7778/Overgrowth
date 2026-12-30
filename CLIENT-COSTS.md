# Client rendering isolation

This is a development-only extension to the hosted field client. It leaves the RC9 gameplay and packaged renderer unchanged. The [earlier tier cache experiment](V6-RESULTS.md) is not part of this comparison.

## Matched scene

Use generated opaque, layered box fixtures on a fixed 100 + 100 formation, full gear, spectator camera, no AI or incoming fire. Use the existing permitted runner weapon dependencies with the synthetic actors. Keep the same 1920 × 1080 Fast configuration, six chunks for view and simulation, VSync off and a 120 FPS limit. Each window discards 20 frames and measures 80. The team counts and absence of server shots are checked again before cleanup.

Use mirrored samples to isolate body submission, both weapons, each faction’s weapons and impacts. Check the same pose count and the expected submitted quads and armed count each time.

| Mode | Change from full scene | What remains |
| --- | --- | --- |
| FULL | None | Poses, layered body geometry, held weapons and synthetic impacts |
| NO_BODY | Skip body vertex submission | Pose evaluation, weapon transforms, held items, shadows and impacts |
| NO_HAND | Temporarily empty the paused client's main-hand display copies | Original server loadout, poses, body and effects |
| NO_FX | Skip synthetic block and spark particles | Poses, body and weapons |

The effect stream models four nonfatal hit groups per client tick using a fixed schedule, velocities and 12-tick lifetime. It measures client particles, excluding server dispatch and bullet simulation. Totals vary with the time needed to render 80 frames. The work uses generated skin and model fixtures. Submitted quads refer only to body geometry, excluding weapon and particle geometry. The timings include downstream rendering and draw ordering, so isolated differences cannot be added together.

The held-blaster controls bracket each both-off window with both-on windows. Separate NO_TROOPER and NO_DROID windows remove only that faction's main-hand item. Counts are armed right-hand transform submissions from the NPC item layer, not hardware draw calls. Only the test client changes display copies. The world clock stays at noon. Report the FPS cost as OFF minus ON, divided by OFF for the percentage. Report frame cost in milliseconds as ON minus OFF.

## Conditional distant weapon trial

If the two bracketed comparisons each show a median frame cost of at least 2 ms for held items, compare full / proxy / proxy / full. At 32 blocks and farther the test renders a three-box original prop using the same weapon transform. It is a performance probe with an intentionally generic silhouette. It has no effect on playable weapons.

## Progressive geometry in live matches

Test the reference against simplified layered geometry at 50 and 100 per side in dispersed and concentrated battles. Both sizes include player slots. Restore the player to spectator mode and fill the roster before timing. Use the same camera, two seconds of paused deployment and ten seconds of active simulation. Alternate control order between layouts. Counts include the mean live population, minimum, count at tick 60 and ticks at or above 90% of deployment.

The test targets 110 / 55 / 25 / 12 humanoid cubes and 150 / 75 / 35 / 15 mechanical cubes across boundaries at 12, 32 and 64 blocks. Structural geometry overrides the budget. Scale small relief smoothly over the last eighth of each band. Remove enclosed base cubes only where a six-face, fully opaque generated shell on the same bone strictly encloses every corner. Do not infer opacity from arbitrary user textures. If the shell is removed, restore the underlying body. Keep joint transforms, tint, item origin, all three digits and independent damaged limb contact. The numerical transition check cannot establish the absence of visible popping in finished art.

The experimental code runs in the field harness only. A reduction in submitted geometry alone is insufficient to change gameplay defaults. Review median and tail times, FPS, tick rates, memory and visual checks together.

## Hosted workflow status

Claude Code workflow on the campaign branch — absent.
