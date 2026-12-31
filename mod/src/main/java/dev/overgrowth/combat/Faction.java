package dev.overgrowth.combat;

import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.casualties.Trauma;
import dev.overgrowth.plant.Brambleback;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

public enum Faction {
    HUMAN, PLANT, NEUTRAL;

    public static Faction of(LivingEntity entity) {
        if (entity instanceof Player player) {
            return player.isCreative() || player.isSpectator() ? NEUTRAL : HUMAN;
        }
        if (entity instanceof Rifleman) return HUMAN;
        if (entity instanceof Brambleback) return PLANT;
        return NEUTRAL;
    }

    public static boolean enemies(LivingEntity a, LivingEntity b) {
        Faction left = of(a), right = of(b);
        return left != NEUTRAL && right != NEUTRAL && left != right;
    }

    /** Incapacitated soldiers retain their affiliation and roster slot during rescue. */
    public static boolean operational(LivingEntity unit) {
        if (!unit.isAlive()) return false;
        if (!(unit instanceof Rifleman soldier)) return true;
        return switch (Trauma.condition(soldier)) {
            case FIT, BLEEDING -> true;
            default -> false;
        };
    }

    public static NearestAttackableTargetGoal<LivingEntity> targetGoal(Mob mob) {
        return new NearestAttackableTargetGoal<>(mob, LivingEntity.class, 5, true, false,
                candidate -> enemies(mob, candidate) && operational(candidate));
    }
}
