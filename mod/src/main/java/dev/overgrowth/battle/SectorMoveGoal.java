package dev.overgrowth.battle;

import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.ai.SectorNavigation;
import dev.overgrowth.combat.Combatant;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Owns navigation during an objective order. The rifle goal can still aim while moving. */
public final class SectorMoveGoal extends Goal {
    private final PathfinderMob unit;
    private final Combatant combatant;
    private final SectorNavigation steering = new SectorNavigation();

    public <T extends PathfinderMob & Combatant> SectorMoveGoal(T unit) {
        this.unit = unit;
        this.combatant = unit;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public static boolean ordered(Rifleman soldier) {
        return FirstContact.orderFor(soldier) != null;
    }

    public static boolean withdrawing(Rifleman soldier) {
        var order = FirstContact.orderFor(soldier);
        return order != null && order.retreating();
    }

    @Override
    public boolean canUse() {
        var order = FirstContact.orderFor(unit);
        if (order == null) return false;
        if (order.retreating() || unit instanceof Rifleman) return true;
        LivingEntity enemy = unit.getTarget();
        if (enemy == null || !enemy.isAlive() || !unit.canAttack(enemy)) return true;
        // Permit a short melee pursuit at the point and self-defence on the way there.
        if (unit.distanceToSqr(enemy) <= 2.5 * 2.5) return false;
        BlockPos post = order.destination();
        return !post.closerToCenterThan(unit.position(), 7)
                || !post.closerToCenterThan(enemy.position(), 8);
    }

    @Override
    public boolean canContinueToUse() { return canUse(); }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        var order = FirstContact.orderFor(unit);
        if (order == null) return;
        steering.tick(unit, combatant.mind(), order.plan(), order.destination(),
                order.retreating(), order.arrived(unit));
    }

    @Override
    public void stop() {
        steering.stop(unit);
    }
}
