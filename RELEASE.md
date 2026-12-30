# 1.0 release checklist

Status **unverified**. A candidate version number does not indicate a verified release.

- [ ] Capture and recapture, empty and tied points, linked front, bounded reinforcements, two-sided victories, city safety, pause and recovery across world restarts.
- [ ] Load both approved private models with their original textures and pose files. Keep all private art and location details outside source control, builds, uploads, logs and artifacts.
- [ ] Inspect blended idle, walk, run, aim, fire and recoil, cooling or reload, hit reactions and death for both models in Minecraft.
- [ ] Check planted feet, two-handed TaCZ contact, head tracking, articulated neck, three-digit grip and armor clearance from multiple angles.
- [ ] Profile CPU and memory across targeting, pathfinding, projectiles, impact effects, rendering and repeated cleanup.
- [ ] Benchmark 100 vs 400 on open ground and in the city before and after tuning under matched conditions. Record renderer, resolution, force counts, FPS, frame-time percentiles, TPS, tick timings and memory.
- [ ] Inspect gameplay and rendering regressions in the real setup. Keep proxy client and headless results separate.

Only GitHub-hosted runners may run Minecraft. Private art cannot be uploaded. Real-model runtime and visual signoff remain blocked under those constraints.
