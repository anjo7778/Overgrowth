package dev.overgrowth.battle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** Aggregate counts only. No per-tick world scans or retained references to dead entities. */
final class BattleStats {
    private final long started;
    private long ended = -1;
    private int evacuated;
    private final CompoundTag fireChecks = new CompoundTag();
    private final Side humans;
    private final Side plants;

    private static final class Side {
        final int initial;
        int deaths, arrivals, captures;

        Side(int initial) { this.initial = initial; }

        Side(CompoundTag tag) {
            initial = tag.getInt("initial");
            deaths = tag.getInt("deaths");
            arrivals = tag.getInt("arrivals");
            captures = tag.getInt("captures");
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("initial", initial);
            tag.putInt("deaths", deaths);
            tag.putInt("arrivals", arrivals);
            tag.putInt("captures", captures);
            return tag;
        }

        String line(String name) {
            return "\n" + name + " | Started " + initial + " | Deaths " + deaths
                    + " | Reinforced " + arrivals + " | Captures " + captures;
        }
    }

    BattleStats(long now, int soldiers, int bramblebacks) {
        started = now;
        humans = new Side(soldiers);
        plants = new Side(bramblebacks);
    }

    BattleStats(CompoundTag tag) {
        started = tag.getLong("started");
        ended = tag.getLong("ended");
        evacuated = tag.getInt("evacuated");
        fireChecks.merge(tag.getCompound("fireChecks"));
        humans = new Side(tag.getCompound("humans"));
        plants = new Side(tag.getCompound("plants"));
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("started", started);
        tag.putLong("ended", ended);
        tag.putInt("evacuated", evacuated);
        tag.put("fireChecks", fireChecks.copy());
        tag.put("humans", humans.save());
        tag.put("plants", plants.save());
        return tag;
    }

    void casualty(boolean human) {
        if (ended < 0) (human ? humans : plants).deaths++;
    }

    void evacuation() {
        if (ended < 0) evacuated++;
    }

    void fireCheck(String outcome) {
        if (ended < 0) fireChecks.putInt(outcome, fireChecks.getInt(outcome) + 1);
    }

    private String fireReport() {
        StringBuilder line = new StringBuilder("\nRifle fire | Accepted ").append(fireChecks.getInt("SUCCESS"));
        for (String key : new java.util.TreeSet<>(fireChecks.getAllKeys())) {
            if (!key.equals("SUCCESS")) line.append(" | ").append(key).append(' ').append(fireChecks.getInt(key));
        }
        return line.toString();
    }

    void wave(int soldiers, int bramblebacks) {
        humans.arrivals += soldiers;
        plants.arrivals += bramblebacks;
    }

    void capture(int shift) {
        if (shift > 0) humans.captures++;
        if (shift < 0) plants.captures++;
    }

    void finish(long now) { ended = now; }

    Component report(long now, String result) {
        long seconds = Math.max(0, (ended < 0 ? now : ended) - started) / 20;
        return Component.literal((result.isEmpty() ? "In progress" : result) + " | "
                + seconds / 60 + "m " + seconds % 60 + "s"
                + humans.line("Riflemen") + " | Evacuated " + evacuated + plants.line("Bramblebacks")
                + fireReport());
    }
}
