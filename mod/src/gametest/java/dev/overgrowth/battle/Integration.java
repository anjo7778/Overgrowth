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

    @GameTest(templateNamespace="minecraft", template="village/plains/streets/corner_01", timeoutTicks=1200)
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
            finish();
        }
    }
}
