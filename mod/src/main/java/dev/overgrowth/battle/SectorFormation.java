package dev.overgrowth.battle;

import dev.overgrowth.ai.SquadOrders;
import dev.overgrowth.ai.FormationSlots;
import dev.overgrowth.ai.Mobility;
import dev.overgrowth.combat.Faction;
import net.minecraft.world.entity.Mob;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Posts belong to existing roster members. An unloaded unit still owns its slot. */
final class SectorFormation {
    static final int HUMAN_LIMIT = 5;
    static final int PLANT_LIMIT = 10;
    private final Map<UUID, Order> orders = new HashMap<>();
    private final SquadOrders planner = new SquadOrders();

    static final class Order {
        private final int slot;
        private boolean retreating;
        private BlockPos destination;
        private SquadOrders.Order plan;
        private boolean escort;

        Order(int slot, boolean retreating) {
            this.slot = slot;
            this.retreating = retreating;
        }

        boolean retreating() { return retreating; }
        BlockPos destination() { return destination; }
        SquadOrders.Order plan() {
            if (plan == null || !plan.post().equals(destination)) return null;
            if (retreating != (plan.mission() == SquadOrders.Mission.FALL_BACK)
                    || escort != (plan.mission() == SquadOrders.Mission.ESCORT)) return null;
            return plan;
        }

        boolean arrived(Entity unit) {
            double dx = unit.getX() - destination.getX() - .5;
            double dz = unit.getZ() - destination.getZ() - .5;
            return dx * dx + dz * dz <= 1.44 && Math.abs(unit.getY() - destination.getY()) <= 1.5;
        }
    }

    Order get(UUID id) { return orders.get(id); }

    void remove(UUID id) { orders.remove(id); }

    boolean occupied(Set<UUID> side, int slot) {
        for (UUID id : side) {
            Order order = orders.get(id);
            if (order != null && order.slot == slot) return true;
        }
        return false;
    }

    int retreatCount() {
        int total = 0;
        for (Order order : orders.values()) if (order.retreating) total++;
        return total;
    }

    // Rebuild only from the authoritative roster. Older encounters have no saved assignments.
    void deploy(Set<UUID> humans, Set<UUID> plants, BlockPos point, CompoundTag saved) {
        assign(humans, HUMAN_LIMIT, true, point, saved);
        assign(plants, PLANT_LIMIT, false, point, saved);
    }

    private void assign(Set<UUID> roster, int limit, boolean human, BlockPos point, CompoundTag saved) {
        FormationSlots.resolve(roster, limit, id -> {
            String key = id.toString();
            if (!saved.contains(key)) return null;
            CompoundTag entry = saved.getCompound(key);
            int slot = entry.contains("slot", net.minecraft.nbt.Tag.TAG_INT) ? entry.getInt("slot") : -1;
            return new FormationSlots.Assignment(slot, entry.getBoolean("retreat"));
        }).forEach((id, claim) -> {
            Order order = new Order(claim.slot(), claim.retreating());
            order.destination = post(point, human, claim.slot());
            orders.put(id, order);
        });
    }

    void add(UUID id, boolean human, int slot, BlockPos point) {
        Order order = new Order(slot, false);
        order.destination = post(point, human, slot);
        orders.put(id, order);
    }

    private static BlockPos post(BlockPos point, boolean human, int slot) {
        // Keep all three ranks inside the six-block capture circle.
        return point.offset(2 * (slot % 5) - 4, 0, human ? -2 : 1 + 2 * (slot / 5));
    }

    boolean update(ServerLevel level, BlockPos point, Set<UUID> humans, UUID participant, int shift,
                   long encounterTick) {
        Player leader = participant != null && level.getEntity(participant) instanceof Player player
                && player.isAlive() && !player.isCreative() && !player.isSpectator()
                && point.closerToCenterThan(player.position(), 12) ? player : null;
        boolean changed = false;
        for (var entry : orders.entrySet()) {
            UUID id = entry.getKey();
            Order order = entry.getValue();
            boolean human = humans.contains(id);
            order.escort = false;
            if (shift != 0) {
                // Never recycle a survivor. Even unloaded defenders owe the same fallback.
                order.retreating = human ? shift < 0 : shift > 0;
                changed = true;
            }
            order.destination = post(point, human, order.slot);
            if (order.retreating) {
                Entity unit = level.getEntity(id);
                // A shove into the post cannot complete a fallback while its owner is down.
                if (!(unit instanceof Mob mob) || !Faction.operational(mob)
                        || !Mobility.canMove(mob) || !order.arrived(unit)) continue;
                order.retreating = false;
                changed = true;
            }
            if (human && leader != null && (order.slot == 0 || order.slot == 4)) {
                // Two flankers follow a nearby joined player. Three riflemen hold the point.
                order.escort = true;
                order.destination = leader.blockPosition().offset(order.slot == 0 ? -2 : 2, 0, -1);
            }
        }
        // Quorum is calculated once for the whole formation, before any new orders are issued.
        planner.begin(point);
        orders.forEach((id, order) -> {
            if (!order.retreating && !order.escort && level.getEntity(id) instanceof Mob mob
                    && Faction.operational(mob)) {
                planner.sample(humans.contains(id) ? Faction.HUMAN : Faction.PLANT, order.slot, mob);
            }
        });
        planner.commit(encounterTick);
        orders.forEach((id, order) -> order.plan = planner.order(
                humans.contains(id) ? Faction.HUMAN : Faction.PLANT,
                order.slot, order.destination, order.retreating, order.escort));
        return changed;
    }

    CompoundTag save() {
        CompoundTag saved = new CompoundTag();
        orders.forEach((id, order) -> {
            CompoundTag entry = new CompoundTag();
            entry.putInt("slot", order.slot);
            entry.putBoolean("retreat", order.retreating);
            saved.put(id.toString(), entry);
        });
        return saved;
    }
}
