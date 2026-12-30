# V6 artist handoff and geometry contract

The two roles share a client renderer. This page specifies the public interface. Use original geometry and textures. Keep finished art, personal skins, exports and visual inspection files private. Hosted tests generate colored boxes and simple texture patterns from scratch.

## NPC and player appearance

All trooper NPCs share one custom clone base skin. Put that skin on the body UVs, with a complete face and limbs underneath the separately visible unmarked Phase II helmet and armor. Do not use a player's profile texture as the NPC base. Player characters retain their own Minecraft renderer and skin. The droid role uses an independent mechanical atlas.

Use the V6 marker and tag helmet and plate cubes explicitly. The default NPC appearance enables all three layers. A missing optional skin falls back to the atlas body colors. A missing geometry file or a failed required asset load instead selects the vanilla renderer path. Conquest empties ordinary head and chest item slots to equalize bot combat stats. On that fallback path, a trooper can therefore appear as an unarmored vanilla humanoid. An untagged legacy rig keeps its original baked appearance. Registration alone cannot verify a specific paint scheme.

## Deliverables

For each role, supply a Bedrock geometry JSON, one PNG texture atlas and one animation JSON with a reference pose. Use the existing role stems `trooper` and `droid`. An optional fourth file `<role>.skin.png` provides a normal 64 × 64 wide-arm base skin. No player profile lookup or network download is involved. Private visual acceptance is separate.

- Set `minecraft:geometry[0].description.sectorfall_format` to the number `6`. Omit it to retain legacy rendering. Set `texture_width` and `texture_height` to actual atlas dimensions. Each dimension is at most 4096. Use an atlas at least 128 × 64 when combining a skin and gear.
- Leave the upper-left 64 × 64 area for normal skin UVs. Paint a usable body there as the default. A valid optional skin replaces just that square on load. Keep helmet and armor UVs outside it. A mechanical body can use its own base texture without a skin override.
- Put parents before children. Provide unique names and numeric three-component pivots. Geometry has at most 128 bones and 2,048 cubes. Both JSON inputs must each fit within 8 MiB. The first animation entry supplies a static reference pose. Matching joint rotations use XYZ degrees. The runtime generates motion.
- Use per-face `uv` and `uv_size` arrays in atlas pixels for north, south, east, west, up and down. Unspecified faces are absent. Cubes have `origin`, positive `size`, optional `pivot` and `rotation`. Use explicit size and positioning for outer plates. Avoid coplanar surfaces.
- Each cube accepts `sectorfall_layer` with exactly one of `body`, `helmet` or `armor`. Unmarked cubes use body. Build a complete base including the scalp and limbs. Gear must never be the only geometry covering a joint. The body remains drawn under equipment. A missing or invalid required rig uses the existing vanilla fallback.
- Set `sectorfall_keep` to true on silhouette, damage, finger and contact surfaces that must remain at every distance. Use it sparingly. For detailed rigs over 100 cubes the ordinary minimum face area is 0 below 24 blocks, 0.045 from 24 to under 48, and 0.14 at 48 and beyond, in squared model units. The tiers change face submission only. Avoid using small unprotected faces to seal a limb.

## Joint and attachment checklist

The public solver expects a root with `pelvis`, `torso` and `head`. A neck between torso and head is optional. For both left and right supply `_arm`, `_forearm`, `_hand`, `_leg`, `_shin` and `_foot` chains with nonzero segment lengths. Use the side prefix, for example `left_forearm`. Provide `weapon_socket` under the right hand. Keep structural bones present even if a layer is hidden. Rigid armor plates can use cubes on the bone they follow.

| Role | Artist checks |
| --- | --- |
| Trooper | Check base skin coverage with helmet off, collar and shoulder clearance on aim, plate overlap while sprinting, knee bend and boot contact. Keep helmet shells on the head and body plates on their respective joints. |
| Droid | Check neck articulation, all three digits with the grip closed and open, unobstructed left-hand support and valid mechanical surfaces under detachable plates. Keep thin silhouette parts visible across tiers. |

## Inspection

1. Check body only, helmet only over the body, armor only over the body and full gear. Alternate equipped and unequipped actors in one frame. Confirm correct tint, UVs, no holes and no inherited visibility. The operator commands `/og gear troopers full|helmet|armor|body` and `/og gear droids full|helmet|armor|body` select cosmetic layers. Pick one option. This affects current NPCs and their reinforcements until clear. Inventory, protection and player armor are unchanged.
2. Check idle, walking, running, aim, recoil, service, hit, intact death and each detached limb. Inspect both hands, muzzle direction, shoulder clearance, foot contact and ground contact. Repeat across the two cutoffs. Continue the [full motion checklist](RIG-CHECKS.md).
3. The hosted field test compares reference filtering with preselected ordered faces for each of three distance tiers and four equipment states. It checks face identity and order, skin application, finite matrices, weapon origin and independent ground contact. The fixed-camera comparison uses one paused 200-unit formation. It measures rendering separately from live combat AI.
4. A synthetic pass cannot approve final art, real-model performance or the full wearable equipment system. Keep these gates open in the [release checklist](RELEASE.md).

## B1 optimization brief for Claude

Work only from original, authorized mechanical geometry. Keep the neck, articulated hands with three digits, weapon socket, limb hierarchy, damage groups and silhouette identical across tiers. Treat 150, 75, 35 and 15 cubes at 0–12, 12–32, 32–64 and 64–128 blocks as starting budgets. Remove small relief before changing structural pieces. Bake cosmetic detail into the atlas where appropriate. Exceed a budget when an articulated or damaged surface would disappear. Never combine geometry across independently moving joints. Ease detail out near each boundary and review the reverse transition too. Check idle, aim, recoil, hand contact, movement and damaged poses before recommending a tier. Report cube counts, submitted quads and measured frame tails alongside the matching humanoid trial. Keep all private material out of hosted tests and public evidence.
