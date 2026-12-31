package dev.overgrowth.battle;

import com.tacz.guns.api.item.IGun;
import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.casualties.Medicine;
import dev.overgrowth.casualties.Trauma;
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
    // GameTestServer can run hundreds of ticks per second. Give TaCZ wall-clock cooldowns
    // a real 50ms interval without touching weapon state, AI or the encounter clock.
    private static long previousTick;
    @SubscribeEvent
    public static void pace(net.neoforged.neoforge.event.tick.ServerTickEvent.Pre e) {
        if (previousTick==0) return;
        long remaining;
        while ((remaining=previousTick+50_000_000L-System.nanoTime())>0 && !Thread.currentThread().isInterrupted())
            java.util.concurrent.locks.LockSupport.parkNanos(remaining);
        previousTick=System.nanoTime();
    }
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
        void check(boolean ok, String detail) {
            if (!ok) fail(detail);
        }
        void fail(String detail) {
            log("FAIL at game time " + level.getGameTime() + " " + detail);
            h.fail(detail);
        }
        void prepare() {
            check(Profile.verify("server"), "Wrong runtime profile");
            previousTick=System.nanoTime();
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
            check(data != null, "Missing FirstContact SavedData");
            return data.save(new CompoundTag(),level.registryAccess());
        }
        void clear() {
            command("clear");
            check(!state().hasUUID("active"), "Active encounter after clear");
            for (Entity e : level.getAllEntities())
                check(FirstContact.encounterId(e).equals(new UUID(0,0)), "Owned survivor after clear");
        }
        void finish() {
            tickets.forEach(c -> level.setChunkForced(c.x,c.z,false));
            previousTick=0;
            check(weaponPass,"Duel weapon or victory failure");
            h.succeed();
        }
        int ticks;
        boolean equipped, weaponPass;
        void duel() {
            var s = state();
            if (ticks++ == 0) check(s.getCompound("roster").size()==2, "Duel did not deploy");
            for (Entity e : level.getAllEntities()) if (e instanceof Rifleman r && r.getMainHandItem().getItem() instanceof IGun g)
                equipped |= g.getGunId(r.getMainHandItem()).toString().equals("tacz:m4a1");
            if (ticks%20==0) log("duel tick="+ticks+" gun="+equipped+" bullets="+bullets+" hits="+hits);
            if (s.getString("result").isEmpty() && ticks<900) {
                h.runAfterDelay(1,this::duel);
                return;
            }
            log("duel " + s + " bullets=" + bullets + " hits=" + hits);
            weaponPass = equipped && bullets>0 && hits>0 && s.getString("result").endsWith("victory");
            clear();
            log(weaponPass ? "PASS duel" : "FAIL duel");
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
            check(s.getCompound("roster").size()==15 && s.getCompound("sectors").getInt("front")==3,
                    "Missing five-sector opening");
            ticks = bullets = hits = 0;
            command("status");
            log("START breakthrough " + battleId);
            battle();
        }
        FirstContact roundTrip(CompoundTag snapshot) {
            try {
                var loader = FirstContact.class.getDeclaredMethod("load",CompoundTag.class,
                        net.minecraft.core.HolderLookup.Provider.class);
                loader.setAccessible(true);
                var copy = (FirstContact)loader.invoke(null,snapshot.copy(),level.registryAccess());
                check(snapshot.equals(copy.save(new CompoundTag(),level.registryAccess())), "SavedData round trip changed state");
                reload = true;
                log("PASS encounter NBT round trip at tick " + ticks);
                return copy;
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
                if (!(level.getEntity(id) instanceof Mob mob)) { fail("Missing roster member "+key); return; }
                check(FirstContact.encounterId(mob).equals(battleId) && human==(mob instanceof Rifleman), "Bad enlistment");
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
            check(humans<=5 && plants<=10 && seen.size()==15+a+b,"Roster cap or reinforcement counters diverged");
            if (front!=lastFront) {
                check(Math.abs(front-lastFront)==1, "Skipped a sector");
                captures++;
                log("capture tick="+ticks+" "+lastFront+" -> "+front+" "+stats);
                lastFront=front;
            }
            if (a!=lastHumanWave || b!=lastPlantWave) {
                check(a>=lastHumanWave && a-lastHumanWave<=2 && b>=lastPlantWave && b-lastPlantWave<=4, "Wave limit");
                log("wave tick="+ticks+" additions="+(a-lastHumanWave)+"/"+(b-lastPlantWave));
                lastHumanWave=a;
                lastPlantWave=b;
            }
            if (!reload && (retreatStart.size()>0 || ticks>=500)) roundTrip(s);
            if (ticks%300==0) log("tick="+ticks+" front="+front+" pressure="+sectors.getInt("pressure")+
                    " roster="+humans+"/"+plants+" bullets="+bullets+" hits="+hits);
            if (s.getString("result").isEmpty()) {
                if (ticks>=4800) { fail("No natural victory within 4800 ticks: "+s); return; }
                ticks+=2;
                h.runAfterDelay(2,this::battle);
                return;
            }
            log("end tick="+ticks+" "+s.getString("result")+" advance="+humanAdvance+"/"+plantAdvance+
                " retreatMoved="+retreatMoved+" retreatArrived="+retreatArrived+" stats="+stats);
            check((front==0 && s.getString("result").equals("Plant victory")) ||
                    (front==6 && s.getString("result").equals("Human victory")), "Wrong endpoint or result");
            check(captures>=3 && captures==stats.getCompound("humans").getInt("captures")+
                    stats.getCompound("plants").getInt("captures"), "Capture totals");
            check((front==6 ? humanAdvance : plantAdvance) && a+b>0 && reload, "Missing winning advance, wave or reload");
            command("stats");
            log("PASS natural breakthrough");
            h.runAfterDelay(340, () -> {
                var frozen = state();
                check(stats.equals(frozen.getCompound("stats")) && s.getString("result").equals(frozen.getString("result"))
                    && sectors.getLong("nextWave")==frozen.getCompound("sectors").getLong("nextWave"), "Result or waves continued");
                clear();
                log("PASS frozen result and clear");
                draw();
            });
        }
        void draw() {
            command("duel");
            var roster = state().getCompound("roster");
            check(roster.size()==2, "Draw fixture missing");
            // Separate synthetic mutual wipe only. The preceding battle has already ended and been cleared.
            for (String key : roster.getAllKeys()) level.getEntity(UUID.fromString(key)).kill();
            h.runAfterDelay(45, () -> {
                var s = state();
                check(s.getString("result").equals("Draw") && s.getCompound("roster").isEmpty(), "Mutual wipe: "+s);
                clear();
                for (String key:roster.getAllKeys()) {
                    UUID id=UUID.fromString(key);
                    check(Profile.deaths.getOrDefault(id,0)==1,"Expected a single death for "+id);
                }
                log("PASS draw");
                h.runAfterDelay(30,this::fallback);
            });
        }
        final Map<UUID,Vec3> defenders = new HashMap<>();
        Rifleman observer;
        void fallback() {
            // A separate walled approach keeps defenders alive for an observable fallback.
            // No command or field changes sector ownership or gives a retreat order.
            for (int x=-12;x<=12;x++) for(int y=0;y<4;y++)
                level.setBlock(center.offset(x,y,-6),Blocks.STONE.defaultBlockState(),2);
            observer = dev.overgrowth.Overgrowth.RIFLEMAN.get().create(level);
            observer.moveTo(center.getX()+.5,center.getY(),center.getZ()-48.5,0,0);
            observer.setNoAi(true);
            check(level.addFreshEntity(observer), "Independent summon rejected");
            command("breakthrough");
            var roster = state().getCompound("roster");
            for (String key : roster.getAllKeys()) if (roster.getBoolean(key)) {
                UUID id = UUID.fromString(key);
                defenders.put(id,level.getEntity(id).position());
            }
            check(defenders.size()==5, "Missing defenders");
            ticks = 0;
            retreatStart.clear();
            retreatMoved = retreatArrived = false;
            monitorFallback();
        }
        boolean walledAdvance;
        void monitorFallback() {
            var s = state();
            int front = s.getCompound("sectors").getInt("front");
            // Fast kills can prevent every plant in the open fight reaching the ring.
            // Require live plant movement into the original ring in this protected lane.
            if (front==3 && !walledAdvance) {
                for (Entity unit : level.getAllEntities()) {
                    if (!(unit instanceof dev.overgrowth.plant.Brambleback) || !unit.isAlive()
                            || !FirstContact.encounterId(unit).equals(s.getUUID("active"))) continue;
                    if (unit.position().distanceTo(Vec3.atBottomCenterOf(center))<=5) {
                        walledAdvance=true;
                        log("PASS plant advance tick="+ticks+" id="+unit.getUUID());
                        break;
                    }
                }
            }
            for (UUID id : defenders.keySet()) {
                Rifleman soldier = (Rifleman)level.getEntity(id);
                if (soldier==null || !soldier.isAlive()) continue;
                var order = FirstContact.orderFor(soldier);
                if (order==null) continue;
                if (order.retreating()) {
                    if (retreatStart.isEmpty()) {
                        log("retreat tick="+ticks+" front="+front+" post="+order.destination());
                        command("pause");
                        var paused = state();
                        check(paused.contains("pausedAt"), "Pause failed");
                        reloadEncounter(paused,soldier);
                        var pos = soldier.position();
                        h.runAfterDelay(50, () -> {
                            check(pos.equals(soldier.position()) && paused.equals(state()), "Pause drift");
                            command("resume");
                            log("PASS pause and resume");
                            h.runAfterDelay(2,this::monitorFallback);
                        });
                        retreatStart.put(id,soldier.position());
                        return;
                    }
                    retreatStart.putIfAbsent(id,soldier.position());
                } else if (retreatStart.containsKey(id) && order.arrived(soldier) &&
                        retreatStart.get(id).z - soldier.getZ()>6 && front==2) {
                    check(walledAdvance && humanAdvance,"Missing live advance evidence from both factions");
                    log("PASS physical retreat id="+id+" from="+retreatStart.get(id)+" to="+soldier.position());
                    clear();
                    check(level.getEntity(observer.getUUID())==observer, "Independent summon cleared");
                    log("PASS independent survivor");
                    medical();
                    return;
                }
            }
            if ((ticks+=2)>650) { fail("Retreat timed out: "+s); return; }
            h.runAfterDelay(2,this::monitorFallback);
        }
        void reloadEncounter(CompoundTag paused, Rifleman unit) {
            FirstContact restored = roundTrip(paused);
            level.getDataStorage().set("overgrowth_first_contact",restored);
            var order = FirstContact.orderFor(unit);
            check(order!=null && order.retreating(), "Lost fallback on reload");
            var tag = new CompoundTag();
            check(unit.save(tag), "Cannot serialize soldier");
            var clone = dev.overgrowth.Overgrowth.RIFLEMAN.get().create(level);
            clone.load(tag);
            check(unit.getUUID().equals(clone.getUUID()) && unit.getHealth()==clone.getHealth()
                    && FirstContact.encounterId(unit).equals(FirstContact.encounterId(clone))
                    && !unit.getMainHandItem().isEmpty()
                    && net.minecraft.world.item.ItemStack.matches(unit.getMainHandItem(), clone.getMainHandItem()),
                    "Soldier identity, health or weapon changed in NBT");
            log("PASS reload during retreat");
        }
        void medical() {
            observer.setNoAi(false);
            check(observer.hurt(observer.damageSources().generic(),16f), "Rejected injury");
            check(observer.getHealth()==4 && Trauma.condition(observer)==Trauma.Condition.DOWN
                    && !Trauma.canFire(observer) && observer.isNoAi(), "Downed state mismatch");
            check(Medicine.stabilize(observer) && !Medicine.stabilize(observer)
                && Medicine.treat(observer) && !Medicine.treat(observer), "Treatment transition or duplicate");
            h.runAfterDelay(210, () -> {
                check(Trauma.condition(observer)==Trauma.Condition.FIT && !observer.isNoAi()
                    && observer.getHealth()>5, "Recovery incomplete");
                log("PASS injury stabilization and recovery");
                observer.discard();
                for (int x=-12;x<=12;x++) for(int y=0;y<4;y++)
                    level.setBlock(center.offset(x,y,-6),Blocks.AIR.defaultBlockState(),2);
                h.runAfterDelay(20,this::emptyMagazine);
            });
        }
        // Separate fixture. Supply an empty M4A1 before the soldier's first tick.
        // Production AI must invoke the TaCZ reload, consume reserve and land a shot.
        void emptyMagazine() {
            command("duel");
            var roster=state().getCompound("roster");
            check(roster.size()==2,"Reload duel did not deploy");
            for (String key : roster.getAllKeys()) {
                Mob unit=(Mob)level.getEntity(UUID.fromString(key));
                if (unit instanceof Rifleman rifleman) {
                    var stack = com.tacz.guns.api.item.builder.GunItemBuilder.create()
                        .setId(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tacz","m4a1"))
                        .setFireMode(com.tacz.guns.api.item.gun.FireMode.SEMI)
                        .setAmmoCount(0).setAmmoInBarrel(false).build(level.registryAccess());
                    IGun gun=(IGun)stack.getItem();
                    gun.setMaxDummyAmmoAmount(stack,90);
                    gun.setDummyAmmoAmount(stack,90);
                    rifleman.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
                    observer=rifleman;
                } else unit.setNoAi(true);
            }
            bullets=hits=ticks=0;
            var ally=dev.overgrowth.Overgrowth.RIFLEMAN.get().create(level);
            ally.moveTo(center.getX()+.5,center.getY(),center.getZ()+.5,0,0);
            ally.setNoAi(true);
            check(level.addFreshEntity(ally),"Cannot place bystander");
            h.runAfterDelay(65, () -> {
                var safety=state().getCompound("stats").getCompound("fireChecks");
                check(safety.getInt("BLOCKED_BYSTANDER")>0 && bullets==0 && ally.getHealth()==ally.getMaxHealth(),
                    "Bystander safety checks="+safety+" bullets="+bullets);
                log("PASS bystander checks="+safety);
                ally.discard();
                monitorMagazine();
            });
        }
        // Isolate one event with stationary NPCs. This fixture does not score a battle.
        void pauseClocks() {
            command("duel");
            var roster=state().getCompound("roster");
            Mob attacker=null;
            Rifleman patient=null;
            for (String key : roster.getAllKeys()) {
                Mob mob=(Mob)level.getEntity(UUID.fromString(key));
                mob.setNoAi(true);
                if (mob instanceof Rifleman r) patient=r;
                else attacker=mob;
            }
            check(patient!=null && attacker!=null, "Missing clock fixture");
            final Rifleman r=patient;
            check(r.hurt(r.damageSources().mobAttack(attacker),2f), "Hostile damage rejected");
            check(Trauma.history(r).size()==1 && r.getHealth()==18 && Trauma.condition(r)==Trauma.Condition.BLEEDING,
                "Single injury or damage accounting failed");
            check(r.mind().suppressed(r), "Missing suppression on hostile hit");
            h.runAfterDelay(30, () -> {
                command("pause");
                var before=r.getPersistentData().getCompound("overgrowth:trauma_v1").copy();
                int tick=r.tickCount;
                long active=r.mind().activeTicks();
                check(FirstContact.paused(r) && !Medicine.stabilize(r), "Treatment accepted during pause");
                h.runAfterDelay(80, () -> {
                    var after=r.getPersistentData().getCompound("overgrowth:trauma_v1");
                    boolean stillPinned=r.mind().suppressed(r);
                    log("pause mobTick="+tick+"->"+r.tickCount+" traumaUnchanged="+before.equals(after)
                        +" active="+active+"->"+r.mind().activeTicks()+" timer="+before.getInt("timer")+"->"+after.getInt("timer")+" pinned="+stillPinned);
                    check(before.equals(after), "Injury advanced during pause");
                    check(r.mind().activeTicks()==active && stillPinned, "Suppression expired during pause");
                    command("resume");
                    h.runAfterDelay(20, () -> check(r.mind().suppressed(r),"Suppression expired early"));
                    h.runAfterDelay(35, () -> {
                        check(!r.mind().suppressed(r) && Medicine.stabilize(r), "Suppression or treatment failed after resume");
                        log("PASS pause clocks and treatment activeTicks="+r.mind().activeTicks());
                        clear();
                        finish();
                    });
                });
            });
        }
        void monitorMagazine() {
            var stack=observer.getMainHandItem();
            int reserve=((IGun)stack.getItem()).getDummyAmmoAmount(stack);
            if (ticks%40==0) log("reload tick="+ticks+" reserve="+reserve+" shots="+bullets+" hits="+hits+" checks="+state().getCompound("stats").getCompound("fireChecks"));
            if (reserve<90 && bullets>0 && hits>0) {
                log("PASS TaCZ reload tick="+ticks+" reserve="+reserve+" shots="+bullets+" hits="+hits);
                clear();
                h.runAfterDelay(20,this::pauseClocks);
                return;
            }
            if ((ticks+=2)>320) { fail("Empty M4A1 failed to reload and hit"); return; }
            h.runAfterDelay(2,this::monitorMagazine);
        }
    }
}
