package dev.overgrowth.ai;

import dev.overgrowth.casualties.Balance;
import dev.overgrowth.casualties.Trauma;
import net.minecraft.world.entity.Mob;

/** Read the shared injury state. Damage, speed modifiers and recovery belong to Trauma. */
public final class Mobility {
    private Mobility() {}

    /** An actor can resume the same post after rising. Never clear its retreat while carried. */
    public static boolean canMove(Mob actor) {
        if (!actor.isAlive() || actor.isPassenger()) return false;
        return switch (Trauma.condition(actor)) {
            case FIT, BLEEDING -> switch (Trauma.balance(actor)) {
                case FALLEN, RISING -> false;
                default -> true;
            };
            default -> false;
        };
    }

    /** Bracing or stumbling actors can still follow orders and seek nearby cover. */
    static boolean canFlank(Mob actor) {
        return Trauma.balance(actor) == Balance.STEADY;
    }
}
