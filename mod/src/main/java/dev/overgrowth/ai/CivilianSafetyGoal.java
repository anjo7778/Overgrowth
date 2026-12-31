package dev.overgrowth.ai;

import dev.overgrowth.combat.Faction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Register only on neutral civilians. Feed nearby danger events from the server. */
public final class CivilianSafetyGoal extends Goal {
    public enum State { CALM, FLEEING, SHELTERING }
    private final PathfinderMob civilian;
    private Vec3 danger;
    private long expires, nextPlan, observed;
    private long sampledThrough = Long.MIN_VALUE;
    private int rotation;
    private State state = State.CALM;
    private BlockPos destination;

    public CivilianSafetyGoal(PathfinderMob civilian) {
        this.civilian = civilian;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Call every server AI tick even when this goal is idle. */
    public void sample(CivilianThreats threats) {
        long now = civilian.level().getGameTime();
        if (now == sampledThrough || Math.floorMod(now - civilian.getId(), 5L) != 0) return;
        Vec3 source = threats.nearest(civilian, sampledThrough, now);
        sampledThrough = now;
        if (source != null) alert(source);
    }

    /** Use the threat position, e.g. attacker eyes or a nearby impact. */
    public void alert(Vec3 source) {
        if (Faction.of(civilian) != Faction.NEUTRAL) return;
        long now = civilian.level().getGameTime();
        double distance = civilian.position().distanceToSqr(source);
        if (!(distance <= 16 * 16)) return;
        if (danger == null || now >= expires) {
            nextPlan = now + Math.floorMod(civilian.getId(), 5);
            rotation = 0;
        } else if (now - observed < 10 && distance >= civilian.position().distanceToSqr(danger)) {
            expires = now + 100;
            return;
        }
        danger = source;
        observed = now;
        expires = now + 100;
    }

    public State state() { return state; }

    @Override public boolean canUse() {
        return danger != null && civilian.level().getGameTime() < expires
                && Faction.of(civilian) == Faction.NEUTRAL && Mobility.canMove(civilian);
    }

    @Override public boolean canContinueToUse() { return canUse(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void start() {
        civilian.getNavigation().stop();
        state = State.FLEEING;
    }

    @Override public void tick() {
        long now = civilian.level().getGameTime();
        if (now < nextPlan || !canUse()) return;
        nextPlan = now + 20;
        var navigation = civilian.getNavigation();
        BlockPos here = civilian.blockPosition();
        double distance = civilian.position().distanceToSqr(danger);
        if (distance >= 36 && Terrain.screened(civilian, here, danger)) {
            navigation.stop();
            destination = null;
            state = State.SHELTERING;
            return;
        }
        state = State.FLEEING;
        if (destination != null && !navigation.isDone()
                && Vec3.atBottomCenterOf(destination).distanceToSqr(danger) > distance) return;
        navigation.stop();
        destination = null;
        double dx = civilian.getX() - danger.x, dz = civilian.getZ() - danger.z;
        double away = dx == 0 && dz == 0 ? civilian.getId() * 2.4 : Math.atan2(dz, dx);
        double best = Double.NEGATIVE_INFINITY;
        // Alternate distances and headings after failed routes. One path request per plan.
        int attempt = rotation++ % 6;
        for (int i = -1; i <= 1; i++) {
            double angle = away + .8 * i + (attempt % 3 - 1) * .28;
            int stride = attempt < 3 ? 6 : 3;
            BlockPos pos = here.offset((int) Math.round(Math.cos(angle) * stride), 0,
                                      (int) Math.round(Math.sin(angle) * stride));
            if (!Terrain.open(civilian, pos)) {
                if (Terrain.open(civilian, pos.above())) pos = pos.above();
                else if (Terrain.open(civilian, pos.below())) pos = pos.below();
                else continue;
            }
            double separation = Vec3.atBottomCenterOf(pos).distanceToSqr(danger);
            if (separation <= distance) continue;
            double score = Math.sqrt(separation) + (Terrain.screened(civilian, pos, danger) ? 8 : 0);
            if (score > best) {
                destination = pos;
                best = score;
            }
        }
        if (destination != null) {
            var path = navigation.createPath(destination, 0);
            if (path == null || !path.canReach() || !navigation.moveTo(path, 1.25)) destination = null;
        }
    }

    @Override public void stop() {
        civilian.getNavigation().stop();
        destination = null;
        state = State.CALM;
        if (civilian.level().getGameTime() >= expires) danger = null;
    }
}
