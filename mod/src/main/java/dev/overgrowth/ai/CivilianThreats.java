package dev.overgrowth.ai;

import java.util.LinkedHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** One transient instance per server level. Publish once per event, never once per listener. */
public final class CivilianThreats {
    private static final int MAX_CELLS = 512;
    private static final int PER_CELL = 4;
    private static final int MAX_AGE = 10;

    private static final class Cell {
        final Vec3[] sources = new Vec3[PER_CELL];
        final long[] ticks = new long[PER_CELL];
        int next;

        void add(Vec3 source, long now) {
            sources[next] = source;
            ticks[next] = now;
            next = (next + 1) % PER_CELL;
        }
    }

    private final ServerLevel level;
    private final LinkedHashMap<Long, Cell> cells = new LinkedHashMap<>();

    public CivilianThreats(ServerLevel level) {
        this.level = level;
    }

    public void publish(Vec3 source) {
        if (!Double.isFinite(source.x) || !Double.isFinite(source.y) || !Double.isFinite(source.z)) return;
        int x = (int) Math.floor(source.x) >> 4;
        int z = (int) Math.floor(source.z) >> 4;
        long key = ChunkPos.asLong(x, z);
        Cell cell = cells.get(key);
        if (cell == null) {
            if (cells.size() == MAX_CELLS) cells.pollFirstEntry();
            cell = new Cell();
        }
        cells.putLast(key, cell);
        cell.add(source, level.getGameTime());
    }

    /** Read completed ticks only, so event order within a server tick cannot lose an alert. */
    Vec3 nearest(PathfinderMob mob, long since, long now) {
        if (mob.level() != level) return null;
        long first = Math.max(since, now - MAX_AGE);
        ChunkPos center = mob.chunkPosition();
        Vec3 origin = mob.position();
        Vec3 best = null;
        double range = 16 * 16;
        long newest = Long.MIN_VALUE;
        for (int x = center.x - 1; x <= center.x + 1; x++) {
            for (int z = center.z - 1; z <= center.z + 1; z++) {
                Cell cell = cells.get(ChunkPos.asLong(x, z));
                if (cell == null) continue;
                for (int i = 0; i < PER_CELL; i++) {
                    Vec3 source = cell.sources[i];
                    long tick = cell.ticks[i];
                    if (source == null || tick < first || tick >= now) continue;
                    double distance = origin.distanceToSqr(source);
                    if (distance < range || (distance == range && tick > newest)) {
                        best = source;
                        range = distance;
                        newest = tick;
                    }
                }
            }
        }
        return best;
    }
}
