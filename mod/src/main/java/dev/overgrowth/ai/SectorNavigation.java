package dev.overgrowth.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;

/** One per SectorMoveGoal. The caller still arbitrates MOVE versus melee and floating. */
public final class SectorNavigation {
    private BlockPos last;
    private boolean retreat;
    private long retry, blockedUntil, earliestPath;
    private SquadOrders.Order blockedOrder;

    public void tick(PathfinderMob unit, CombatMind mind, SquadOrders.Order order,
                     boolean formationArrived) {
        tick(unit, mind, order, order.post(), order.mission() == SquadOrders.Mission.FALL_BACK,
                formationArrived);
    }

    /** The live formation always wins, even before its first planner pulse. */
    public void tick(PathfinderMob unit, CombatMind mind, SquadOrders.Order plan,
                     BlockPos livePost, boolean withdrawing, boolean formationArrived) {
        if (!Mobility.canMove(unit)) {
            stop(unit);
            return;
        }
        long now = mind.activeTicks();
        boolean current = plan != null && livePost.equals(plan.post())
                && withdrawing == (plan.mission() == SquadOrders.Mission.FALL_BACK);
        BlockPos target = livePost;
        if (current && !withdrawing && (now >= blockedUntil || !plan.equals(blockedOrder))) {
            target = mind.decide(unit, plan).destination();
        }
        boolean tactical = !target.equals(livePost);
        var navigation = unit.getNavigation();
        if ((withdrawing || !current) ? formationArrived : close(unit, target)) {
            if (!navigation.isDone()) navigation.stop();
            last = null;
            return;
        }
        if (target.equals(last) && retreat == withdrawing && now < retry) return;
        // A moving escort can change posts every tick. Never throttle a new fallback.
        if (!withdrawing && !retreat && now < earliestPath) return;
        earliestPath = now + 5;
        if (!target.equals(last) || retreat != withdrawing) navigation.stop();
        last = target;
        retreat = withdrawing;
        retry = now + 12 + Math.floorMod(unit.getId(), 5);
        if (!unit.level().hasChunkAt(target)) {
            navigation.stop();
            if (tactical) block(plan, now);
            return;
        }
        if (tactical) {
            var path = navigation.createPath(target, 0);
            if (path == null || !path.canReach() || !navigation.moveTo(path, 1.0)) {
                navigation.stop();
                block(plan, now);
            }
        } else {
            navigation.moveTo(target.getX() + .5, target.getY(), target.getZ() + .5,
                    withdrawing ? 1.25 : 1.0);
        }
    }

    private void block(SquadOrders.Order order, long now) {
        blockedOrder = order;
        blockedUntil = now + 60;
    }

    private static boolean close(PathfinderMob unit, BlockPos pos) {
        double dx = unit.getX() - pos.getX() - .5;
        double dz = unit.getZ() - pos.getZ() - .5;
        return dx * dx + dz * dz <= .49 && Math.abs(unit.getY() - pos.getY()) <= 1;
    }

    public void stop(PathfinderMob unit) {
        last = null;
        unit.getNavigation().stop();
    }
}
