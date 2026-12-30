# Reusing the Conquest rules

Sectorfall remains the default implementation and ships as one JAR. The three Java 21 files below are the entire shared boundary. They retain their original package so no loader or registry migration is needed.

- [ConquestDefinition](src/main/java/dev/sectorfall/ConquestDefinition.java) holds two unique team IDs, permitted roles and player limits per role, bot role rotation, and one to 31 named objective offsets with initial ownership.
- [ConquestSettings](src/main/java/dev/sectorfall/ConquestSettings.java) validates team size, initial tickets, time limits, capture, bleed, reinforcement and clearance values.
- [ConquestRules](src/main/java/dev/sectorfall/ConquestRules.java) owns point progress and ownership, spawn eligibility, player seats, tickets, results and rematch creation. It needs only the Java base module. Side indices are zero and one. Owner codes are zero for neutral, one for the first side and two for the second. Outcome three means a draw.

## Adapter responsibilities

1. Choose definitions and settings. [SectorfallField](src/main/java/dev/sectorfall/SectorfallField.java) supplies the default seven points, two faction IDs and the existing three roles. The field layout, spawn grid, entity types, weapon selection, graphics, kit and messages stay in Sectorfall. The shared classes have no mod imports.
2. Send two nonnegative occupancy arrays in objective order once per running server tick. The changed-point bitmask supports 31 objectives. Pause by withholding round ticks. Call `canDeploy` for point eligibility and use the game world to verify terrain, clearance and collisions.
3. Claim a role only after locating a safe position. Reject a duplicate active player, mixed-team reservation or over-limit role. Use `botOpenings` for replacement waves. A death keeps the player's team seat while releasing the role until redeployment. One `playerLost` spends one ticket. A repeated event cannot spend it again. Use `casualty` separately for bot deaths. The host controls physical bot removal, equipped items and any cooldown.
4. Obtain the winning ID with `winner`. Use `rematch` for independent state with the same immutable settings and definition. Clear physical entities through the host. No Conquest state is written into legacy campaign saves.

## Independent consumer

[CanalMatch](src/coreCheck/java/fictional/CanalMatch.java) runs Reed against Slate at a wharf, lock and mill. Their four role IDs differ from the default roster. The build compiles only the three production files above and this consumer with an empty dependency classpath. The test JVM loads the isolated output and only the Java base module. Gradle's check task requires the match to pass. This test is excluded from the installed mod.

The [architecture review](ARCHITECTURE.md) describes the existing adapters. [Hosted match evidence](CONQUEST-RESULTS.md) separates synthetic rendering from gameplay checks.

[RC9 source](https://github.com/anjo7778/Overgrowth/commit/73fbd23b2f20cb7271e8a36118483189c4952b42) · [Hosted run](https://github.com/anjo7778/Overgrowth/actions/runs/52784215889). CanalMatch passed with a Slate victory and a clean rematch. The full Sectorfall suite also passed on this commit.
