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
    private BlockPos lastPost;
    private int nextPath;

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
        var plan = order.plan();
        if (plan != null) {
            lastPost = null;
            steering.tick(unit, combatant.mind(), plan, order.arrived(unit));
            return;
        }
        // Newly spawned units and restored saves can precede the next planning pulse.
        BlockPos post = order.destination();
        var navigation = unit.getNavigation();
        if (order.arrived(unit)) {
            if (!navigation.isDone()) navigation.stop();
            lastPost = null;
            return;
        }
        if (!post.equals(lastPost) || unit.tickCount >= nextPath) {
            lastPost = post;
            nextPath = unit.tickCount + 12 + Math.floorMod(unit.getId(), 5);
            if (unit.level().hasChunkAt(post)) {
                navigation.moveTo(post.getX() + .5, post.getY(), post.getZ() + .5,
                        order.retreating() ? 1.25 : 1.0);
            } else {
                navigation.stop();
            }
        }
    }

    @Override
    public void stop() {
        lastPost = null;
        steering.stop(unit);
    }
}
