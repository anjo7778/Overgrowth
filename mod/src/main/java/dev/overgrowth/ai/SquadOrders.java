package dev.overgrowth.ai;

import dev.overgrowth.combat.Faction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import java.util.HashMap;
import java.util.Map;

/** One server-thread instance per formation. Persistent slots belong to SectorFormation. */
public final class SquadOrders {
    public enum Mission { ADVANCE, HOLD, FALL_BACK, ESCORT }
    public record Squad(Faction side, int rank) {}
    public record Order(Squad squad, int file, Mission mission, BlockPos objective, BlockPos post) {}

    private static final class Rank {
        int active, ready;
        boolean holding;
        long lockedUntil;
    }

    private final Map<Squad, Rank> ranks = new HashMap<>();
    private BlockPos objective;

    private static Squad key(Faction side, int slot) {
        if (side == null || side == Faction.NEUTRAL || slot < 0)
            throw new IllegalArgumentException("Expected combat formation slot");
        return new Squad(side, slot / 5);
    }

    public void begin(BlockPos point) {
        if (!point.equals(objective)) {
            objective = point.immutable();
            ranks.clear();
        }
        for (Rank rank : ranks.values()) rank.active = rank.ready = 0;
    }

    public void sample(Faction side, int slot, Mob mob) {
        if (side == Faction.NEUTRAL || mob == null || mob.isSpectator() || !Mobility.canMove(mob)
                || Faction.of(mob) != side) return;
        Rank rank = ranks.computeIfAbsent(key(side, slot), ignored -> new Rank());
        rank.active++;
        if (inside(objective, mob.getX(), mob.getY(), mob.getZ())) rank.ready++;
    }

    /** Use the pause-adjusted encounter clock shared by both sides. */
    public void commit(long now) {
        ranks.values().removeIf(rank -> rank.active == 0);
        for (Rank rank : ranks.values()) {
            if (now < rank.lockedUntil) continue;
            boolean hold = rank.holding ? rank.ready * 3 >= rank.active : rank.ready * 2 > rank.active;
            if (hold != rank.holding) {
                rank.holding = hold;
                rank.lockedUntil = now + 40;
            }
        }
    }

    public Order order(Faction side, int slot, BlockPos post, boolean retreating, boolean escort) {
        if (objective == null) throw new IllegalStateException("Call begin before issuing orders");
        Squad squad = key(side, slot);
        Rank rank = ranks.get(squad);
        Mission mission = retreating ? Mission.FALL_BACK : escort ? Mission.ESCORT
                : rank != null && rank.holding ? Mission.HOLD : Mission.ADVANCE;
        return new Order(squad, slot % 5, mission, objective, post.immutable());
    }

    static boolean inside(BlockPos point, double x, double y, double z) {
        double dx = x - point.getX() - .5, dz = z - point.getZ() - .5;
        return dx * dx + dz * dz <= 36 && Math.abs(y - point.getY()) <= 3;
    }
}
