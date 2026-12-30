# Squad and individual control

The [original parity pilot](https://github.com/anjo7778/Overgrowth/actions/runs/52835773206) is frozen. Its COORDINATED legs are legacy commander-enabled comparisons. Its RC12 legs are reference only. Neither validates the two-level AI.

The separate squad-only matrix uses SF_PARITY_SQUAD_ONLY=1. COORDINATED selects the existing cover and route infrastructure before the disposable field build replaces the command loop. Loss processing is empty. Commander assessment and global assignment fail the trial if called. Every 20 ticks and on urgent events, groups of at most four life ordinals choose an objective independently using ownership, distance, persistence, member contacts, visible threats and stable lane preferences. One in six groups favors local defense. No team allocation, ticket signal or team-wide loss history feeds the choice. The observer logs team totals for analysis only. Squad contacts, bracing, movement, capture rules, waves and individual cover remain active. This is a test implementation only.

Eight fresh Standard legs, seed 831729, cross W/E with first 0/1 at both sizes. Apply the [pilot checks](README.md) within this matrix. Also require two SQUAD_ONLY records, zero assessments, no recorded allocations or losses in commander memory, and observed guard, advance, squad targeting and cover calls. A call is an opportunity. Inspect actual shelter, covering, shared target, capture and reinforcement counts separately. coverEndedInside counts exits from the cover state inside an assigned ring. It does not establish that the bot previously left that ring.

The eight matched legs use the exact same asymmetric 50-block layout as the original pilot. Cross-mode descriptions require matching actual geometry, seed, order, size and starts. The old commander runs are historical research only. Conquest uses squad and individual AI exclusively. Strategic commanders are reserved for Operations v1.1 onward.

A separately named 50v50 cover drill crosses starting ends and first order in four additional legs. Only the drill adds two three-wide two-high walls at x ±3 around D, bringing occupied blocks to 62. This puts shelter within GuardCover search range. Keep drill evidence separate. Do not attribute differences between fixtures to AI.

Schedule the matched 50 first-0 pair first, then only remaining keys after verification. All share one concurrency group with the original pilot.
