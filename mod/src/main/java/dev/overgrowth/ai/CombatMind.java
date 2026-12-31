package dev.overgrowth.ai;

import dev.overgrowth.combat.Faction;
import dev.overgrowth.ai.SquadOrders.Mission;
import dev.overgrowth.ai.SquadOrders.Order;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/** Per combatant. The mob clock stops when the encounter cancels its tick. */
public final class CombatMind {
    public enum Action { POST, COVER, FLANK }
    public record Move(Action action, BlockPos destination) {}

    private PathfinderMob owner;
    private int lastPressure;
    private long nextThink;
    private int stress;
    private boolean pinned;
    private Vec3 incoming;
    private Order previous;
    private Move cached;

    public void pressure(PathfinderMob unit, LivingEntity shooter, boolean hit) {
        if (!Faction.enemies(unit, shooter) || unit.level() != shooter.level()) return;
        int remaining = residual(unit.tickCount);
        stress = Math.min(100, remaining + (hit ? 60 : 25));
        pinned = stress >= 60 || (pinned && remaining > 20);
        owner = unit;
        lastPressure = unit.tickCount;
        incoming = shooter.getEyePosition();
    }

    private int residual(int tick) {
        // Repeated aim and movement queries in one tick must not apply decay twice.
        long elapsed = Integer.toUnsignedLong(tick - lastPressure);
        return (int) Math.max(0L, stress - Math.max(0L, elapsed - 20));
    }

    /** Compatibility for RifleGoal's world-time call. Recovery always uses active mob ticks. */
    public boolean suppressed(long ignoredWorldTime) {
        return owner != null && suppressed(owner);
    }

    public boolean suppressed(PathfinderMob unit) {
        if (pinned && residual(unit.tickCount) <= 20) pinned = false;
        return pinned;
    }

    public Move decide(PathfinderMob unit, Order order) {
        long now = unit.tickCount;
        boolean underFire = suppressed(unit);
        BlockPos post = order.post();
        if (!order.equals(previous)) {
            previous = order;
            cached = new Move(Action.POST, post);
            nextThink = now + Math.floorMod(unit.getId() - unit.level().getGameTime(), 20L);
        }
        if (order.mission() == Mission.FALL_BACK || order.mission() == Mission.ESCORT
                || !post.closerToCenterThan(unit.position(), 5)
                || !SquadOrders.inside(order.objective(), unit.getX(), unit.getY(), unit.getZ())) {
            return home(post);
        }
        LivingEntity enemy = unit.getTarget();
        boolean flank = !underFire && order.mission() == Mission.HOLD
                && (order.file() == 0 || order.file() == 4)
                && enemy != null && enemy.isAlive() && unit.canAttack(enemy)
                && unit.distanceToSqr(enemy) <= 24 * 24 && Mobility.canFlank(unit);
        if (!underFire && !flank) return home(post);
        if (now < nextThink) {
            if (cached.action() == Action.COVER && !underFire
                    || cached.action() == Action.FLANK && !flank) return home(post);
            return cached;
        }
        nextThink = now + 20;
        if (underFire) {
            if (Terrain.screened(unit, post, incoming) && Terrain.open(unit, post)) return home(post);
            // Stay in the assigned file and avoid the adjacent plant rank's post.
            boolean human = order.squad().side() == Faction.HUMAN;
            int rear = human ? -1 : 1;
            for (int dz : new int[] {rear, -rear}) {
                // Only the front plant rank uses the space between ranks.
                if (!human && order.squad().rank() > 0 && dz < 0) continue;
                BlockPos candidate = post.offset(0, 0, dz);
                if (usable(unit, order, candidate) && Terrain.screened(unit, candidate, incoming))
                    return cached = new Move(Action.COVER, candidate);
            }
        } else {
            int outward = order.file() == 0 ? -1 : 1;
            int forward = Integer.compare(enemy.blockPosition().getZ(), post.getZ());
            if (order.squad().rank() > 0) forward = 0;
            BlockPos candidate = post.offset(outward, 0, forward);
            if (usable(unit, order, candidate)
                    && !Terrain.screened(unit, candidate, enemy.getEyePosition()))
                return cached = new Move(Action.FLANK, candidate);
        }
        return home(post);
    }

    private Move home(BlockPos post) {
        if (cached.action() != Action.POST) cached = new Move(Action.POST, post);
        return cached;
    }

    private static boolean usable(PathfinderMob unit, Order order, BlockPos pos) {
        return SquadOrders.inside(order.objective(), pos.getX() + .5, pos.getY(), pos.getZ() + .5)
                && Terrain.open(unit, pos);
    }
}
