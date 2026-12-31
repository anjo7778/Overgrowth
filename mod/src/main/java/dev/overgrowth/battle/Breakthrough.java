package dev.overgrowth.battle;

import dev.overgrowth.ai.Mobility;
import dev.overgrowth.combat.Faction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;
import java.util.Set;
import java.util.UUID;

/** Sectors north of the front belong to humans, those south belong to plants. */
final class Breakthrough {
    private static final int HOLD_SECONDS = 10;
    private static final double RADIUS = 6;
    private static final int MARKERS = 24;
    private static final DustParticleOptions NEUTRAL = new DustParticleOptions(new Vector3f(1F, .93F, .75F), 2F);
    private static final DustParticleOptions HUMAN = new DustParticleOptions(new Vector3f(.15F, .65F, 1F), 2F);
    private static final DustParticleOptions PLANT = new DustParticleOptions(new Vector3f(.55F, 1F, .12F), 2F);
    private static final DustParticleOptions TIED = new DustParticleOptions(new Vector3f(1F, .46F, .06F), 2F);
    private static final DustParticleOptions MEDICAL = new DustParticleOptions(new Vector3f(.18F, 1F, .9F), 2F);
    private static final int WAVE_INTERVAL = 15 * 20;
    private long nextWave;
    private final BlockPos origin;
    private int front = 3;
    private int pressure;
    final SectorFormation formation = new SectorFormation();

    Breakthrough(BlockPos origin) {
        this.origin = origin;
    }

    BlockPos objective() {
        return origin.south((front - 3) * 16);
    }

    int front() { return front; }

    // Fixed eight blocks behind the northernmost sector. The marker never edits terrain.
    BlockPos extraction() { return origin.north(40); }

    boolean inExtractionZone(Player player) {
        BlockPos center = extraction();
        double x = player.getX() - center.getX() - .5;
        double z = player.getZ() - center.getZ() - .5;
        return x * x + z * z <= 4 && Math.abs(player.getY() - center.getY()) <= 1;
    }

    void markExtraction(ServerLevel level, UUID participant) {
        BlockPos center = extraction();
        if (participant == null || !(level.getEntity(participant) instanceof Player p)
                || p.isSpectator() || !center.closerToCenterThan(p.position(), 24)
                || !level.hasChunkAt(center)) return;
        for (int i = -2; i <= 2; i++) {
            level.sendParticles(MEDICAL, center.getX() + .5 + i, center.getY() + .2,
                    center.getZ() + .5, 1, 0, 0, 0, 0);
            if (i != 0) level.sendParticles(MEDICAL, center.getX() + .5, center.getY() + .2,
                    center.getZ() + .5 + i, 1, 0, 0, 0, 0);
        }
    }

    void scheduleWave(long now) { nextWave = now + WAVE_INTERVAL; }

    boolean waveScheduled() { return nextWave > 0; }
    boolean waveDue(long now) { return waveScheduled() && now >= nextWave; }

    int secondsToWave(long now) {
        return (int) ((Math.max(0L, nextWave - now) + 19) / 20);
    }

    private boolean inside(Entity unit) {
        if (!(unit instanceof LivingEntity living) || !Faction.operational(living) || unit.isSpectator()) return false;
        if (unit instanceof Mob mob && !Mobility.canMove(mob)) return false;
        BlockPos point = objective();
        double dx = unit.getX() - point.getX() - .5;
        double dz = unit.getZ() - point.getZ() - .5;
        return dx * dx + dz * dz <= RADIUS * RADIUS && Math.abs(unit.getY() - point.getY()) <= 3;
    }

    private int count(ServerLevel level, Set<UUID> roster) {
        int total = 0;
        for (UUID id : roster) if (inside(level.getEntity(id))) total++;
        return total;
    }

    record Presence(int humans, int plants) {
        int direction() { return Integer.compare(humans, plants); }

        String label() {
            if (humans + plants == 0) return "Empty";
            return (humans == plants ? "Tied " : "On point ") + humans + " vs " + plants;
        }
    }

    Presence presence(ServerLevel level, Set<UUID> soldiers, Set<UUID> plants, UUID participant) {
        int humans = count(level, soldiers);
        if (participant != null && level.getEntity(participant) instanceof Player player
                && !player.isCreative() && inside(player)) humans++;
        return new Presence(humans, count(level, plants));
    }

    // One pulse per objective second, independent of army size. No blocks or marker entities.
    void mark(ServerLevel level, Presence presence) {
        DustParticleOptions dust = switch (presence.direction()) {
            case 1 -> HUMAN;
            case -1 -> PLANT;
            default -> presence.humans() == 0 ? NEUTRAL : TIED;
        };
        BlockPos point = objective();
        for (int i = 0; i < MARKERS; i++) {
            double angle = i * (2 * Math.PI / MARKERS);
            level.sendParticles(dust, point.getX() + .5 + RADIUS * Math.cos(angle),
                    point.getY() + .18, point.getZ() + .5 + RADIUS * Math.sin(angle),
                    1, 0, 0, 0, 0);
        }
    }

    boolean advance(Presence presence) {
        if (!winner().isEmpty()) return false;
        int direction = presence.direction();
        if (direction == 0) return false;
        pressure += direction;
        if (Math.abs(pressure) == HOLD_SECONDS) {
            front += direction;
            pressure = 0;
        }
        return true;
    }

    String winner() {
        return front == 6 ? "Human victory" : front == 0 ? "Plant victory" : "";
    }

    String label() {
        if (!winner().isEmpty()) return winner();
        String side = pressure > 0 ? "Humans" : pressure < 0 ? "Plants" : "Neutral";
        return "Sector " + front + "/5 at " + objective().toShortString()
                + " | " + side + " " + Math.abs(pressure) * 100 / HOLD_SECONDS + "%";
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("origin", origin.asLong());
        tag.putInt("front", front);
        tag.putInt("pressure", pressure);
        tag.put("formation", formation.save());
        tag.putLong("nextWave", nextWave);
        return tag;
    }

    static Breakthrough load(CompoundTag tag, Set<UUID> humans, Set<UUID> plants) {
        Breakthrough battle = new Breakthrough(BlockPos.of(tag.getLong("origin")));
        battle.front = Math.clamp(tag.getInt("front"), 0, 6);
        battle.pressure = Math.clamp(tag.getInt("pressure"), 1 - HOLD_SECONDS, HOLD_SECONDS - 1);
        battle.formation.deploy(humans, plants, battle.objective(), tag.getCompound("formation"));
        battle.nextWave = tag.getLong("nextWave");
        return battle;
    }
}
