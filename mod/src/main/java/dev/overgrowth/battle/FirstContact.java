package dev.overgrowth.battle;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.combat.Faction;
import dev.overgrowth.casualties.Balance;
import dev.overgrowth.casualties.Medicine;
import dev.overgrowth.casualties.Trauma;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.plant.Brambleback;
import dev.overgrowth.plant.PlantImpact;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Overgrowth.ID)
public final class FirstContact extends SavedData {
    private static final String KEY = "overgrowth_first_contact";
    private UUID active;
    private UUID participant;
    private GameType originalMode;
    private final Set<UUID> soldiers = new LinkedHashSet<>();
    private final Set<UUID> plants = new LinkedHashSet<>();
    private String result = "";
    private boolean tracked;
    private Breakthrough sectors;
    private BattleStats stats;
    private long pausedAt = -1;
    private long pausedTicks;

    private long encounterTime(ServerLevel level) {
        return (pausedAt >= 0 ? pausedAt : level.getGameTime()) - pausedTicks;
    }

    private static final SavedData.Factory<FirstContact> FACTORY =
            new SavedData.Factory<>(FirstContact::new, FirstContact::load, null);

    private static FirstContact state(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, KEY);
    }

    /** Count only scheduled fire checks from this encounter, including shots withheld for safety. */
    public static void recordFireCheck(Rifleman soldier, String outcome) {
        if (!(soldier.level() instanceof ServerLevel level) || !owned(soldier)) return;
        FirstContact encounter = state(level);
        if (encounter.stats == null || encounter.pausedAt >= 0 || !encounter.result.isEmpty()
                || !encounter.soldiers.contains(soldier.getUUID()) || !encounterId(soldier).equals(encounter.active)) return;
        encounter.stats.fireCheck(outcome);
        encounter.setDirty();
    }

    static SectorFormation.Order orderFor(Mob unit) {
        if (!(unit.level() instanceof ServerLevel level) || !owned(unit)) return null;
        FirstContact encounter = state(level);
        if (encounter.sectors == null || !encounter.result.isEmpty()) return null;
        return encounter.sectors.formation.get(unit.getUUID());
    }

    private static FirstContact load(CompoundTag tag, HolderLookup.Provider registries) {
        FirstContact state = new FirstContact();
        if (tag.hasUUID("active")) state.active = tag.getUUID("active");
        if (state.active != null && tag.contains("roster")) {
            state.tracked = true;
            if (tag.contains("pausedAt")) state.pausedAt = tag.getLong("pausedAt");
            state.pausedTicks = tag.getLong("pausedTicks");
            state.result = tag.getString("result");
            if (tag.contains("stats")) state.stats = new BattleStats(tag.getCompound("stats"));
            CompoundTag roster = tag.getCompound("roster");
            for (String id : roster.getAllKeys()) {
                (roster.getBoolean(id) ? state.soldiers : state.plants).add(UUID.fromString(id));
            }
            if (tag.contains("sectors")) {
                state.sectors = Breakthrough.load(tag.getCompound("sectors"), state.soldiers, state.plants);
            }
        }
        if (tag.hasUUID("participant") && tag.contains("originalMode")) {
            state.participant = tag.getUUID("participant");
            state.originalMode = GameType.byId(tag.getInt("originalMode"));
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (active != null) tag.putUUID("active", active);
        if (active != null && tracked) {
            CompoundTag roster = new CompoundTag();
            soldiers.forEach(id -> roster.putBoolean(id.toString(), true));
            plants.forEach(id -> roster.putBoolean(id.toString(), false));
            tag.put("roster", roster);
            tag.putString("result", result);
            if (pausedAt >= 0) tag.putLong("pausedAt", pausedAt);
            tag.putLong("pausedTicks", pausedTicks);
            if (stats != null) tag.put("stats", stats.save());
            if (sectors != null) tag.put("sectors", sectors.save());
        }
        if (participant != null) {
            tag.putUUID("participant", participant);
            tag.putInt("originalMode", originalMode.getId());
        }
        return tag;
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("overgrowth")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("stats").executes(ctx -> stats(ctx.getSource())))
                .then(Commands.literal("pause").executes(ctx -> pause(ctx.getSource(), true)))
                .then(Commands.literal("resume").executes(ctx -> pause(ctx.getSource(), false)))
                .then(Commands.literal("join").executes(ctx -> mode(ctx.getSource(), GameType.SURVIVAL)))
                .then(Commands.literal("watch").executes(ctx -> mode(ctx.getSource(), GameType.SPECTATOR)))
                .then(Commands.literal("restore").executes(ctx -> mode(ctx.getSource(), null)))
                .then(Commands.literal("duel").executes(ctx -> start(ctx.getSource(), 1, 1)))
                .then(Commands.literal("breakthrough").executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    if (start(source, SectorFormation.HUMAN_LIMIT, SectorFormation.PLANT_LIMIT) == 0) return 0;
                    FirstContact encounter = state(source.getLevel());
                    encounter.sectors = new Breakthrough(BlockPos.containing(source.getPosition()));
                    encounter.sectors.scheduleWave(encounter.encounterTime(source.getLevel()));
                    encounter.sectors.formation.deploy(encounter.soldiers, encounter.plants,
                            encounter.sectors.objective(), new CompoundTag());
                    encounter.setDirty();
                    source.sendSuccess(encounter::summary, false);
                    return 1;
                }))
                .then(Commands.literal("battle")
                        .then(Commands.literal("5v10").executes(ctx -> start(ctx.getSource(), 5, 10)))
                        .then(Commands.literal("50v100").executes(ctx -> start(ctx.getSource(), 50, 100)))
                        .then(Commands.literal("75v150").executes(ctx -> start(ctx.getSource(), 75, 150)))
                        .then(Commands.literal("100v200").executes(ctx -> start(ctx.getSource(), 100, 200))))
                .then(Commands.literal("clear").executes(ctx -> clear(ctx.getSource()))));
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private static int mode(CommandSourceStack source, GameType requested) {
        ServerLevel level = source.getLevel();
        FirstContact state = state(level);
        if (!(source.getEntity() instanceof ServerPlayer player) || player.serverLevel() != level) {
            return fail(source, "Run this command as a player in the encounter dimension.");
        }
        if (state.active == null) return fail(source, "Start a duel or battle first.");
        if (state.participant != null && !state.participant.equals(player.getUUID())) {
            return fail(source, "Another player owns this single-player encounter mode.");
        }
        boolean restore = requested == null;
        if (restore && state.participant == null) return fail(source, "No saved game mode.");
        GameType next = restore ? state.originalMode : requested;
        GameType current = player.gameMode.getGameModeForPlayer();
        if (current != next) {
            if (next != GameType.SPECTATOR && (player.isSpectator() || player.isCreative())) {
                var box = player.getDimensions(Pose.STANDING).makeBoundingBox(player.position());
                BlockPos floor = player.blockPosition().below();
                if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                        || level.getBlockCollisions(null, box).iterator().hasNext() || level.containsAnyLiquid(box)
                        || player.getY() - floor.getY() > 1.05) {
                    return fail(source, "Move to clear, dry ground before changing mode or clearing.");
                }
            }
            if (!player.setGameMode(next)) return fail(source, "Game mode change declined.");
        }
        if (restore) {
            state.participant = null;
            state.originalMode = null;
        } else if (state.participant == null) {
            state.participant = player.getUUID();
            state.originalMode = current;
        }
        state.setDirty();
        source.sendSuccess(() -> Component.literal("Encounter mode set to " + next.getName() + "."), false);
        return 1;
    }

    private static int pause(CommandSourceStack source, boolean requested) {
        ServerLevel level = source.getLevel();
        FirstContact state = state(level);
        if (!state.tracked || !state.result.isEmpty()) return fail(source, "No ongoing encounter.");
        if ((state.pausedAt >= 0) == requested) {
            return fail(source, requested ? "Already paused." : "Already running.");
        }
        if (requested) {
            state.pausedAt = level.getGameTime();
        } else {
            state.pausedTicks += Math.max(0L, level.getGameTime() - state.pausedAt);
            state.pausedAt = -1;
        }
        state.setDirty();
        source.sendSuccess(() -> Component.literal(requested
                ? "Encounter NPCs and clocks paused. The world remains active. Use /overgrowth resume."
                : "Encounter resumed."), false);
        return 1;
    }

    @SubscribeEvent
    public static void holdUnits(EntityTickEvent.Pre event) {
        Entity unit = event.getEntity();
        if (unit.isAlive() && paused(unit)) event.setCanceled(true);
    }

    public static boolean paused(Entity unit) {
        if (!(unit.level() instanceof ServerLevel level) || !owned(unit)) return false;
        FirstContact state = state(level);
        return state.pausedAt >= 0 && unit.getPersistentData().getUUID(KEY).equals(state.active)
                && (unit instanceof Rifleman ? state.soldiers : state.plants).contains(unit.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void holdTreatment(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof Rifleman soldier && paused(soldier)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void extraction(Medicine.ExtractionCheck event) {
        if (!owned(event.patient) || !(event.patient.level() instanceof ServerLevel level)) return;
        FirstContact state = state(level);
        if (state.pausedAt >= 0 || !encounterId(event.patient).equals(state.active)
                || !state.soldiers.contains(event.patient.getUUID())) {
            event.allowed = false;
        } else if (state.sectors != null) {
            event.allowed = state.result.isEmpty() && event.carrier.getUUID().equals(state.participant)
                    && event.carrier.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
                    && state.sectors.inExtractionZone(event.carrier);
        }
    }

    @SubscribeEvent
    public static void evacuated(Medicine.Evacuated event) {
        if (!owned(event.patient) || !(event.patient.level() instanceof ServerLevel level)) return;
        FirstContact state = state(level);
        if (state.stats == null || !state.result.isEmpty() || !encounterId(event.patient).equals(state.active)
                || !state.soldiers.contains(event.patient.getUUID())) return;
        state.stats.evacuation();
        state.setDirty();
    }

    private static int status(CommandSourceStack source) {
        FirstContact state = state(source.getLevel());
        if (state.active == null) return fail(source, "No active encounter.");
        if (!state.tracked) return fail(source, "Older encounter. Clear and restart to track units.");
        source.sendSuccess(() -> state.summary(), false);
        source.sendSuccess(() -> state.medicalReport(source.getLevel()), false);
        if (state.sectors != null && state.result.isEmpty()) {
            source.sendSuccess(() -> Component.literal("Human evacuation zone | "
                    + state.sectors.extraction().toShortString() + " | Radius 2"), false);
        }
        return 1;
    }

    private static int stats(CommandSourceStack source) {
        FirstContact state = state(source.getLevel());
        if (state.active == null) return fail(source, "No active encounter.");
        if (state.stats == null) return fail(source, "Statistics are available for new encounters only.");
        source.sendSuccess(() -> state.stats.report(state.encounterTime(source.getLevel()),
                state.pausedAt >= 0 ? "Paused" : state.result), false);
        return 1;
    }

    // Only inspect the encounter roster on explicit request. Unloaded patients are never guessed.
    private Component medicalReport(ServerLevel level) {
        int ready = 0, bleeding = 0, down = 0, stable = 0, recovering = 0, unavailable = 0;
        for (UUID id : soldiers) {
            if (!(level.getEntity(id) instanceof Rifleman soldier) || !soldier.isAlive()) {
                unavailable++;
                continue;
            }
            if (Trauma.canFire(soldier)) ready++;
            switch (Trauma.condition(soldier)) {
                case BLEEDING -> bleeding++;
                case DOWN -> down++;
                case STABLE -> stable++;
                case RECOVERING -> recovering++;
                default -> { }
            }
        }
        return Component.literal("Medically ready " + ready + " | Bleeding " + bleeding + " | Down " + down
                + " | Stable " + stable + " | Recovering " + recovering + " | Unavailable " + unavailable);
    }

    private Component summary() {
        String title = sectors == null ? "First Contact" : sectors.label();
        if (pausedAt >= 0) title = "Paused | " + title;
        if (sectors != null) {
            int retreating = sectors.formation.retreatCount();
            if (retreating > 0) title += " | Falling back " + retreating;
        }
        return Component.literal((result.isEmpty() ? title : result)
                + " | Riflemen " + soldiers.size() + " | Bramblebacks " + plants.size());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        Entity unit = event.getEntity();
        if (!(event.getLevel() instanceof ServerLevel level) || !owned(unit)) return;
        Entity.RemovalReason reason = unit.getRemovalReason();
        if (reason == null || (!reason.shouldDestroy() && reason != Entity.RemovalReason.CHANGED_DIMENSION)) return;
        FirstContact state = state(level);
        if (!state.tracked || !unit.getPersistentData().getUUID(KEY).equals(state.active)) return;
        if ((unit instanceof Rifleman ? state.soldiers : state.plants).remove(unit.getUUID())) {
            if (state.stats != null && reason == Entity.RemovalReason.KILLED) {
                state.stats.casualty(unit instanceof Rifleman);
            }
            if (state.sectors != null) state.sectors.formation.remove(unit.getUUID());
            state.setDirty();
        }
    }

    @SubscribeEvent
    public static void finish(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        FirstContact state = state(level);
        if (!state.tracked || !state.result.isEmpty() || state.pausedAt >= 0) return;
        if (state.sectors != null) {
            if (state.encounterTime(level) % 20 == 0) state.tickSectors(level);
            return;
        }
        // An all-downed force must not stall an unattended First Contact battle.
        if (!state.soldiers.isEmpty() && !state.plants.isEmpty() && state.encounterTime(level) % 20 != 0) return;
        boolean fighters = false;
        boolean waitingToRise = false;
        for (UUID id : state.soldiers) {
            Entity entity = level.getEntity(id);
            if (entity == null || entity instanceof Rifleman r && r.isAlive() && Trauma.canFire(r)) {
                fighters = true;
                break;
            }
            // canFire also closes during short knockdowns. Reassess after recovery before
            // declaring a defeat or draw, even if the last plant fell on this same tick.
            if (entity instanceof Rifleman soldier && Faction.operational(soldier)) {
                Balance balance = Trauma.balance(soldier);
                if (balance == Balance.FALLEN || balance == Balance.RISING) waitingToRise = true;
            }
        }
        if (!fighters && waitingToRise) return;
        if (fighters && !state.plants.isEmpty()) return;
        // Let dying units leave and record their deaths before freezing the statistics.
        if (state.soldiers.stream().map(level::getEntity).anyMatch(e -> e != null && !e.isAlive())
                || state.plants.stream().map(level::getEntity).anyMatch(e -> e != null && !e.isAlive())) return;
        state.result = fighters ? "Human victory" : state.plants.isEmpty() ? "Draw" : "Plant victory";
        if (state.stats != null) state.stats.finish(state.encounterTime(level));
        state.setDirty();
        level.players().forEach(player -> player.sendSystemMessage(state.summary()));
    }

    private void tickSectors(ServerLevel level) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.hasChunkAt(sectors.objective())) return;
        int before = sectors.front();
        var presence = sectors.presence(level, soldiers, plants, participant);
        if (sectors.advance(presence)) {
            result = sectors.winner();
            setDirty();
        }
        int shift = sectors.front() - before;
        if (stats != null && shift != 0) {
            stats.capture(shift);
            if (!result.isEmpty()) stats.finish(encounterTime(level));
        }
        if (result.isEmpty()) {
            // Issue fallback orders only to survivors, before any new arrivals this second.
            if (sectors.formation.update(level, sectors.objective(), soldiers, participant, shift,
                    encounterTime(level))) setDirty();
            sectors.markExtraction(level, participant);
            reinforceIfDue(level);
            // Recount the new point for display without awarding progress twice.
            if (shift != 0) presence = sectors.presence(level, soldiers, plants, participant);
            if (level.hasChunkAt(sectors.objective())) sectors.mark(level, presence);
        }
        Component message = result.isEmpty()
                ? Component.literal(sectors.label() + " | " + presence.label()
                        + " | Wave " + sectors.secondsToWave(encounterTime(level)) + "s")
                : summary();
        level.players().forEach(player -> player.displayClientMessage(message, shift == 0));
    }

    private void reinforceIfDue(ServerLevel level) {
        long now = encounterTime(level);
        if (sectors.waveDue(now)) {
            // Schedule from now, never replay missed waves after an unload or sector flip.
            sectors.scheduleWave(now);
            setDirty();
            int humans = reinforce(level, true, 2);
            int bramblebacks = reinforce(level, false, 4);
            if (stats != null) stats.wave(humans, bramblebacks);
            if (humans + bramblebacks > 0) {
                Component arrival = Component.literal("Reinforcements | Riflemen +" + humans
                        + " | Bramblebacks +" + bramblebacks);
                level.players().forEach(player -> player.sendSystemMessage(arrival));
            }
        } else if (!sectors.waveScheduled()) {
            // Saves from before reinforcement support start with a fresh interval.
            sectors.scheduleWave(now);
            setDirty();
        }
    }

    private int reinforce(ServerLevel level, boolean human, int allowance) {
        Set<UUID> side = human ? soldiers : plants;
        int limit = human ? SectorFormation.HUMAN_LIMIT : SectorFormation.PLANT_LIMIT;
        int added = 0;
        for (int slot = 0; slot < limit && added < allowance && side.size() < limit; slot++) {
            if (sectors.formation.occupied(side, slot)) continue;
            BlockPos feet = sectors.objective().offset(2 * (slot % 5) - 4, 0,
                    (human ? -1 : 1) * (12 + 2 * (slot / 5)));
            if (!level.hasChunkAt(feet)) continue;
            Mob unit = human ? Overgrowth.RIFLEMAN.get().create(level)
                    : Overgrowth.BRAMBLEBACK.get().create(level);
            if (unit == null || !place(level, unit, feet, human ? 0 : 180)) continue;
            if (!level.getEntitiesOfClass(LivingEntity.class, unit.getBoundingBox().inflate(5),
                    other -> other.isAlive() && Faction.enemies(unit, other)).isEmpty()) continue;
            if (!enlist(level, unit)) continue;
            side.add(unit.getUUID());
            sectors.formation.add(unit.getUUID(), human, slot, sectors.objective());
            added++;
        }
        return added;
    }

    private boolean enlist(ServerLevel level, Mob unit) {
        unit.getPersistentData().putUUID(KEY, active);
        unit.setPersistenceRequired();
        return level.addFreshEntity(unit) && !unit.isRemoved();
    }

    private static int start(CommandSourceStack source, int humans, int plants) {
        ServerLevel level = source.getLevel();
        FirstContact state = state(level);
        if (state.active != null) return fail(source, "Run /overgrowth clear before another encounter.");
        if (level.getDifficulty() == Difficulty.PEACEFUL) return fail(source, "Plants require non-Peaceful difficulty.");
        BlockPos center = BlockPos.containing(source.getPosition());
        List<Mob> roster = new ArrayList<>(humans + plants);
        int columns = Math.min(25, humans);
        // Plan both sides before inserting any entity. All slots are two blocks apart.
        for (int i = 0; i < humans + plants; i++) {
            boolean human = i < humans;
            int slot = human ? i : i - humans;
            int x = 2 * (slot % columns) - (columns - 1);
            int depth = 8 + 2 * (slot / columns);
            BlockPos feet = center.offset(x, 0, human ? -depth : depth);
            Mob unit = human ? Overgrowth.RIFLEMAN.get().create(level)
                    : Overgrowth.BRAMBLEBACK.get().create(level);
            if (unit == null || !place(level, unit, feet, human ? 0 : 180)) {
                return fail(source, "Cannot place formation at " + feet.toShortString()
                        + ". Use clear, dry, loaded flat ground. No units spawned.");
            }
            roster.add(unit);
        }

        state.active = UUID.randomUUID();
        state.setDirty();
        for (Mob mob : roster) {
            if (!state.enlist(level, mob)) {
                state.active = null;
                state.setDirty();
                roster.forEach(Entity::discard);
                return fail(source, "Encounter spawn rejected. Formation removed.");
            }
        }
        for (Mob mob : roster) {
            (mob instanceof Rifleman ? state.soldiers : state.plants).add(mob.getUUID());
        }
        state.tracked = true;
        state.stats = new BattleStats(state.encounterTime(level), humans, plants);
        source.sendSuccess(() -> Component.literal("First Contact started with " + humans
                + " riflemen and " + plants + " plants. Use /overgrowth clear to reset."), false);
        return 1;
    }

    private static boolean place(ServerLevel level, Mob mob, BlockPos feet, float yaw) {
        mob.moveTo(feet.getX() + .5, feet.getY(), feet.getZ() + .5, yaw, 0);
        return level.hasChunkAt(feet) && level.getWorldBorder().isWithinBounds(feet)
                && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                && !level.containsAnyLiquid(mob.getBoundingBox()) && level.noCollision(mob)
                && level.getEntities(mob, mob.getBoundingBox(), Entity::isAlive).isEmpty();
    }

    private static boolean owned(Entity entity) {
        return (entity instanceof Rifleman || entity instanceof Brambleback)
                && entity.getPersistentData().hasUUID(KEY);
    }

    public static UUID encounterId(Entity entity) {
        return owned(entity) ? entity.getPersistentData().getUUID(KEY) : new UUID(0, 0);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel() instanceof ServerLevel level && owned(entity)
                && !entity.getPersistentData().getUUID(KEY).equals(state(level).active)) {
            event.setCanceled(true);
        }
    }

    private static int clear(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        FirstContact state = state(level);
        if (state.participant != null && mode(source, null) == 0) return 0;
        if (state.active != null) PlantImpact.clear(level, state.active);
        state.tracked = false;
        state.stats = null;
        state.pausedAt = -1;
        state.pausedTicks = 0;
        state.sectors = null;
        state.result = "";
        state.soldiers.clear();
        state.plants.clear();
        state.active = null;
        state.setDirty();
        // Retire the ID first. Units in unloaded chunks are rejected on their next join.
        var retiring = new java.util.ArrayList<Entity>();
        for (Entity entity : level.getAllEntities()) {
            if (owned(entity)) retiring.add(entity);
        }
        retiring.forEach(Entity::discard);
        source.sendSuccess(() -> Component.literal("First Contact cleared in this dimension."), false);
        return 1;
    }
}
