package dev.overgrowth.battle;

import com.tacz.guns.api.item.IGun;
import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.plant.Brambleback;
import dev.overgrowth.plant.PlantEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;

@GameTestHolder("overgrowth")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid="overgrowth")
public class Integration {
    private static int bullets, hits;
    @SubscribeEvent
    public static void projectile(EntityJoinLevelEvent event) {
        Entity e = event.getEntity();
        if (e.getClass().getName().startsWith("com.tacz.") && e.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains("bullet")) {
            if (++bullets == 1) log("projectile " + e.getClass().getName());
        }
    }
    @SubscribeEvent
    public static void hit(PlantEvent.Hit e) {
        if (e.source.getEntity() instanceof Rifleman && e.healthLost > 0 && ++hits == 1)
            log("rifle damage " + e.healthLost + " direct=" + e.source.getDirectEntity());
    }
    static void log(String s) { System.out.println("OGQA " + s); }

    @GameTest(templateNamespace="minecraft", template="village/plains/streets/corner_01", timeoutTicks=8200)
    public static void integration(GameTestHelper h) { new Lane(h).prepare(); }

    static class Lane {
        final GameTestHelper h;
        final ServerLevel level;
        final BlockPos center;
        final Set<net.minecraft.world.level.ChunkPos> tickets = new HashSet<>();
        Lane(GameTestHelper helper) {
            h = helper;
            level = h.getLevel();
            center = h.absolutePos(BlockPos.ZERO).above(14);
        }
        void prepare() {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            for (int x=-1;x<=1;x++) for (int z=-4;z<=4;z++) {
                var chunk = new net.minecraft.world.level.ChunkPos(center.offset(x*16,0,z*16));
                if (level.setChunkForced(chunk.x,chunk.z,true)) tickets.add(chunk);
            }
            h.runAfterDelay(30, () -> {
                for (int x=-12;x<=12;x++) for (int z=-52;z<=52;z++)
                    level.setBlock(center.offset(x,-1,z), Blocks.STONE.defaultBlockState(), 2);
                command("duel");
                bullets = hits = 0;
                h.runAfterDelay(1, this::duel);
            });
        }
        void command(String action) {
            var server = level.getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack()
                .withLevel(level).withPosition(Vec3.atBottomCenterOf(center)), "overgrowth " + action);
        }
        CompoundTag state() {
            FirstContact data = level.getDataStorage().get(new net.minecraft.world.level.saveddata.SavedData.Factory<>(
                FirstContact::new, (tag, registries) -> { throw new AssertionError("state was not loaded"); }, null),
                "overgrowth_first_contact");
            h.assertTrue(data != null, "Missing FirstContact SavedData");
            return data.save(new CompoundTag(),level.registryAccess());
        }
        void clear() {
            command("clear");
            h.assertTrue(!state().hasUUID("active"), "Active encounter after clear");
            for (Entity e : level.getAllEntities())
                h.assertTrue(FirstContact.encounterId(e).equals(new UUID(0,0)), "Owned survivor after clear");
        }
        void finish() {
            tickets.forEach(c -> level.setChunkForced(c.x,c.z,false));
            h.succeed();
        }
        int ticks;
        boolean equipped;
        void duel() {
            var s = state();
            if (ticks++ == 0) h.assertTrue(s.getCompound("roster").size()==2, "Duel did not deploy");
            for (Entity e : level.getAllEntities()) if (e instanceof Rifleman r && r.getMainHandItem().getItem() instanceof IGun g)
                equipped |= g.getGunId(r.getMainHandItem()).toString().equals("tacz:m4a1");
            if (ticks%100==0) log("duel tick="+ticks+" gun="+equipped+" bullets="+bullets+" hits="+hits);
            if (s.getString("result").isEmpty() && ticks<900) {
                h.runAfterDelay(1,this::duel);
                return;
            }
            log("duel " + s + " bullets=" + bullets + " hits=" + hits);
            h.assertTrue(equipped && bullets>0 && hits>0 && s.getString("result").endsWith("victory"), "Duel weapon or victory failure");
            clear();
            log("PASS duel");
            h.runAfterDelay(30,this::startBattle);
        }
        final Set<UUID> seen = new HashSet<>();
        final Map<UUID,Vec3> retreatStart = new HashMap<>();
        boolean humanAdvance, plantAdvance, retreatMoved, retreatArrived, reload;
        int lastFront = 3, captures, lastHumanWave, lastPlantWave;
        UUID battleId;
        void startBattle() {
            command("breakthrough");
            var s = state();
            battleId = s.getUUID("active");
            h.assertTrue(s.getCompound("roster").size()==15 && s.getCompound("sectors").getInt("front")==3,
                    "Missing five-sector opening");
            ticks = bullets = hits = 0;
            log("START breakthrough " + battleId);
            battle();
        }
        void roundTrip(CompoundTag snapshot) {
            try {
                var loader = FirstContact.class.getDeclaredMethod("load",CompoundTag.class,
                        net.minecraft.core.HolderLookup.Provider.class);
                loader.setAccessible(true);
                var copy = (FirstContact)loader.invoke(null,snapshot.copy(),level.registryAccess());
                h.assertTrue(snapshot.equals(copy.save(new CompoundTag(),level.registryAccess())), "SavedData round trip changed state");
                reload = true;
                log("PASS encounter NBT round trip at tick " + ticks);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
        void battle() {
            var s = state();
            var sectors = s.getCompound("sectors");
            var stats = s.getCompound("stats");
            var roster = s.getCompound("roster");
            int front = sectors.getInt("front");
            int humans = 0, plants = 0;
            int a = stats.getCompound("humans").getInt("arrivals");
            int b = stats.getCompound("plants").getInt("arrivals");
            for (String key : roster.getAllKeys()) {
                UUID id = UUID.fromString(key);
                boolean human = roster.getBoolean(key);
                if (human) humans++; else plants++;
                if (!(level.getEntity(id) instanceof Mob mob)) { h.fail("Missing roster member "+key); return; }
                h.assertTrue(FirstContact.encounterId(mob).equals(battleId) && human==(mob instanceof Rifleman), "Bad enlistment");
                seen.add(id);
                if (!mob.isAlive()) continue;
                double z = mob.getZ()-center.getZ()-.5;
                if (lastFront==3 && captures==0) {
                    if (human && z>=-5) humanAdvance=true;
                    if (!human && z<=5) plantAdvance=true;
                }
                var order = FirstContact.orderFor(mob);
                if (order != null && order.retreating()) {
                    var start = retreatStart.computeIfAbsent(id, unused -> mob.position());
                    var dest = Vec3.atBottomCenterOf(order.destination());
                    if (mob.position().distanceTo(dest)+2 < start.distanceTo(dest)) retreatMoved=true;
                } else if (order!=null && retreatStart.remove(id)!=null && order.arrived(mob)) {
                    retreatArrived = true;
                }
            }
            h.assertTrue(humans<=5 && plants<=10 && seen.size()==15+a+b,"Roster cap or reinforcement counters diverged");
            if (front!=lastFront) {
                h.assertTrue(Math.abs(front-lastFront)==1, "Skipped a sector");
                captures++;
                log("capture tick="+ticks+" "+lastFront+" -> "+front+" "+stats);
                lastFront=front;
            }
            if (a!=lastHumanWave || b!=lastPlantWave) {
                h.assertTrue(a>=lastHumanWave && a-lastHumanWave<=2 && b>=lastPlantWave && b-lastPlantWave<=4, "Wave limit");
                log("wave tick="+ticks+" additions="+(a-lastHumanWave)+"/"+(b-lastPlantWave));
                lastHumanWave=a;
                lastPlantWave=b;
            }
            if (!reload && (retreatStart.size()>0 || ticks>=500)) roundTrip(s);
            if (ticks%300==0) log("tick="+ticks+" front="+front+" pressure="+sectors.getInt("pressure")+
                    " roster="+humans+"/"+plants+" bullets="+bullets+" hits="+hits);
            if (s.getString("result").isEmpty()) {
                if (ticks>=4800) { h.fail("No natural victory within 4800 ticks: "+s); return; }
                ticks+=2;
                h.runAfterDelay(2,this::battle);
                return;
            }
            log("end tick="+ticks+" "+s.getString("result")+" advance="+humanAdvance+"/"+plantAdvance+
                " retreatMoved="+retreatMoved+" retreatArrived="+retreatArrived+" stats="+stats);
            h.assertTrue((front==0 && s.getString("result").equals("Plant victory")) ||
                    (front==6 && s.getString("result").equals("Human victory")), "Wrong endpoint or result");
            h.assertTrue(captures>=3 && captures==stats.getCompound("humans").getInt("captures")+
                    stats.getCompound("plants").getInt("captures"), "Capture totals");
            h.assertTrue(humanAdvance && plantAdvance && a+b>0 && reload, "Missing advances, wave or reload");
            log("PASS natural breakthrough");
            h.runAfterDelay(340, () -> {
                var frozen = state();
                h.assertTrue(stats.equals(frozen.getCompound("stats")) && s.getString("result").equals(frozen.getString("result"))
                    && sectors.getLong("nextWave")==frozen.getCompound("sectors").getLong("nextWave"), "Result or waves continued");
                clear();
                log("PASS frozen result and clear");
                draw();
            });
        }
        void draw() {
            command("duel");
            var roster = state().getCompound("roster");
            h.assertTrue(roster.size()==2, "Draw fixture missing");
            // Separate synthetic mutual wipe only. The preceding battle has already ended and been cleared.
            for (String key : roster.getAllKeys()) level.getEntity(UUID.fromString(key)).kill();
            h.runAfterDelay(45, () -> {
                var s = state();
                h.assertTrue(s.getString("result").equals("Draw") && s.getCompound("roster").isEmpty(), "Mutual wipe: "+s);
                clear();
                log("PASS draw");
                finish();
            });
        }
    }
}
