# Client rendering isolation

This is a development-only extension to the hosted field client. It leaves the RC9 gameplay and packaged renderer unchanged. The [earlier tier cache experiment](V6-RESULTS.md) is not part of this comparison.

## Matched scene

Use generated opaque, layered box fixtures on a fixed 100 + 100 formation, full gear, spectator camera, no AI or incoming fire. Use the existing permitted runner weapon dependencies with the synthetic actors. Keep the same 1920 × 1080 Fast configuration, six chunks for view and simulation, VSync off and a 120 FPS limit. Each window discards 20 frames and measures 80. The team counts and absence of server shots are checked again before cleanup.

Measure the full scene, then remove body submission, held weapons and impact effects individually. Repeat in reverse order. Check the same pose count and the expected submitted quads and armed count each time.

| Mode | Change from full scene | What remains |
| --- | --- | --- |
| FULL | None | Poses, layered body geometry, held weapons and synthetic impacts |
| NO_BODY | Skip body vertex submission | Pose evaluation, weapon transforms, held items, shadows and impacts |
| NO_HAND | Temporarily empty the paused client's main-hand display copies | Original server loadout, poses, body and effects |
| NO_FX | Skip synthetic block and spark particles | Poses, body and weapons |

The effect stream models four nonfatal hit groups per client tick using a fixed schedule, velocities and 12-tick lifetime. It measures client particles, excluding server dispatch and bullet simulation. Totals vary with the time needed to render 80 frames. The work uses generated skin and model fixtures. Submitted quads refer only to body geometry, excluding weapon and particle geometry. The timings include downstream rendering and draw ordering, so isolated differences cannot be added together.

## Conditional trial

Only trial an optimization if each paired removal of body geometry saves at least 2 ms at the median and measured body submission costs at least 2 ms per frame in both controls. Then compare full, candidate, candidate and full under the same settings. Skip only the six faces of a base cube strictly inside an opaque, always-present six-face shell on the same bone while that layer is equipped. The generated RGB fixture supplies the opacity guarantee. Losing a helmet or plate makes the underlying cube eligible again. Validate the shell planes, visibility masks, socket alignment and damaged limb contact across all tiers. This proof does not apply to arbitrary artist textures or transparent equipment.

The experimental code runs in the field harness only. A reduction in submitted geometry alone is insufficient to change gameplay defaults. Review median and tail times, FPS, tick rates, memory and visual checks together.

## Hosted workflow status

Claude Code workflow on the campaign branch — absent.
