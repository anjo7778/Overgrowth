# Character verification for 1.0

The client reads optional rigid Bedrock models at renderer initialization. Model data stays on each client. The server synchronizes action and injury state. No model data travels with those updates.

## Loading

The two generic file stems are `trooper` and `droid`. In the game directory, the client looks under `config/sectorfall/rigs` for each stem with the extensions `.geo.json`, `.png` and `.animation.json`. The PNG must match the declared texture dimensions. Use the expected skeleton and per-face cube UVs. The first animation entry supplies a reference pose. Movement and combat use procedural motion.

Missing geometry selects the vanilla fallback. Invalid data can also trigger fallback with a warning. A visible fallback, incorrect texture or static pose fails the art check.

## Inspection protocol

These are outstanding checks for the approved private models. Use only an authorized runtime that satisfies the project's privacy and hosted-runner rules. Keep private art, file locations, recordings and screenshots out of public reports and uploads.

| View or action | Acceptance criteria |
| --- | --- |
| Front, back and both sides at rest | Correct role and texture, intact surfaces, breathing, no mirrored equipment, missing faces or floating joints. |
| Start, stop, walk, run, reverse and strafe | Feet stay fixed through stance on flat ground. Stride follows travel. No knee flips, persistent sliding or sudden jumps at transitions. |
| Track targets above, below and to either side | Head follows aim without twisting through the chest. Inspect the articulated neck, helmet and shoulder clearance. |
| Raise each equipped TaCZ rifle, fire a burst and recover | Barrel follows aim, trigger hand stays on the grip, support hand stays on the handguard. Check each of the three digits on both mechanical hands. |
| Overheat or reload as appropriate | Weapon lowers and recovers smoothly. Witness the actual weapon event, including a return to firing. |
| Take damage while running and aiming | Upper body reacts without losing wrist contact or snapping the legs. Check armor overlap at the knees and shoulders. |
| Death with effects on and off | Confirm fall, attachment of unaffected limbs, bounded particles, body removal and no pose leakage into a living neighbor. |
| Cross 24 and 48 blocks in both directions | Check silhouette and visible surface continuity at both distance thresholds. Inspect nearby smoke, sparks and debris only where implemented. |
| Save, resume and clear a city campaign | A restored roster has clean poses. Both sides can finish. No lingering bodies or projectiles after clearing. |

Record the candidate commit, weapon versions, scene, camera, motion and outcome for each model. Repeat the open and city performance protocol with approved art before making any real-model performance claim. Synthetic joints only establish mathematical continuity in the sampled poses. They cannot establish contact with a particular rifle mesh or armor clearance.
