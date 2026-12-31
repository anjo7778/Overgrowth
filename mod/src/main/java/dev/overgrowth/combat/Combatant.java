package dev.overgrowth.combat;

import dev.overgrowth.ai.CombatMind;

/** Movement, fire control and incoming fire share one transient mind per unit. */
public interface Combatant {
    CombatMind mind();
}
