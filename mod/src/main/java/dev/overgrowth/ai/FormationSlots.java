package dev.overgrowth.ai;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;

/** Resolve one side at deployment/load only. No entity or chunk lookups. */
public final class FormationSlots {
    private FormationSlots() {}

    public record Assignment(int slot, boolean retreating) {}

    /**
     * A null lookup result means a new member. Use slot -1 for damaged entries
     * whose retreat bit is still readable. The roster includes unloaded owners.
     */
    public static Map<UUID, Assignment> resolve(Set<UUID> roster, int limit,
                                               Function<UUID, Assignment> saved) {
        if (limit < 0) throw new IllegalArgumentException("Negative side capacity");
        if (limit == 0 || roster.isEmpty()) return Map.of();
        UUID[] owners = new UUID[limit];
        boolean[] retreat = new boolean[limit];
        TreeMap<UUID, Boolean> pending = new TreeMap<>();
        for (UUID id : roster) {
            Assignment claim = saved.apply(id);
            int slot = claim == null ? -1 : claim.slot();
            boolean fallingBack = claim != null && claim.retreating();
            if (slot >= 0 && slot < limit) {
                UUID incumbent = owners[slot];
                if (incumbent == null || id.compareTo(incumbent) < 0) {
                    if (incumbent != null) pending.put(incumbent, retreat[slot]);
                    owners[slot] = id;
                    retreat[slot] = fallingBack;
                } else {
                    pending.put(id, fallingBack);
                }
            } else {
                pending.put(id, fallingBack);
            }
            // Even a malformed oversized roster cannot fill more than limit holes.
            if (pending.size() > limit) pending.pollLastEntry();
        }
        Map<UUID, Assignment> result = new LinkedHashMap<>();
        for (int slot = 0; slot < limit; slot++) {
            if (owners[slot] == null) {
                var next = pending.pollFirstEntry();
                if (next == null) continue;
                owners[slot] = next.getKey();
                retreat[slot] = next.getValue();
            }
            result.put(owners[slot], new Assignment(slot, retreat[slot]));
        }
        return result;
    }
}
