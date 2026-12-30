package dev.fieldcheck;

import java.nio.file.*;
import java.util.*;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.resource.convert.UniversalPackConverter;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.*;

@Mod("fieldcheck")
@GameTestHolder("fieldcheck")
public class ServerCheck {
    static boolean active;
    static int shots;
    public ServerCheck() {
        // GameTest normally runs faster than real time. TaCZ uses a real-time cooldown.
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> {
            if (active) java.util.concurrent.locks.LockSupport.parkNanos(48_000_000);
        });
        NeoForge.EVENT_BUS.addListener((GunFirePostEvent e) -> { if (active) shots++; });
    }
    @GameTest(template="empty",timeoutTicks=450)
    @PrefixGameTestTemplate(false)
    public static void test(GameTestHelper h) {
        var level=h.getLevel();
        h.assertTrue(ModList.get().isLoaded("sectorfall"), "JAR missing");
        if (Files.isRegularFile(Path.of("convert.flag"))) {
            try {
                var versions=new HashMap<String,String>();
                for (var m:ModList.get().getMods()) versions.put(m.getModId(),m.getVersion().toString());
                var result=new UniversalPackConverter(level.registryAccess(),versions).convert(
                    Path.of("swb.zip").toAbsolutePath(),Path.of("converted").toAbsolutePath(),true);
                h.assertTrue(!result.report().hasErrors(),"Pack conversion failed");
                System.out.println("SECTORFALL converted "+result.packPath());
                h.succeed();
            } catch(Exception e) { h.fail(e.toString()); }
            return;
        }
        boolean swb=Files.isRegularFile(Path.of("swb.zip"));
        for(String id:swb?List.of("swb2:dc15a","swb2:e5"):List.of("tacz:aug"))
            h.assertTrue(TimelessAPI.getCommonGunIndex(ResourceLocation.parse(id)).isPresent(),"Missing "+id);
        var server=level.getServer();
        var source=server.createCommandSourceStack().withLevel(level).withPosition(new Vec3(.5,90,.5));
        for(int x=-2;x<=2;x++)for(int z=0;z<=2;z++)level.setChunkForced(x,z,true);
        for(int x=-20;x<=20;x++)for(int z=10;z<=39;z++)
            level.setBlockAndUpdate(new BlockPos(x,89,z),Blocks.STONE.defaultBlockState());
        active=true;
        h.runAfterDelay(30,()->{
            server.getCommands().performPrefixedCommand(source,"og battle 8 2");
            h.assertTrue(units(level)==10,"Formation not deployed");
        });
        h.runAfterDelay(270,()->{
            active=false;
            server.getCommands().performPrefixedCommand(source,"og stats");
            System.out.println("SECTORFALL packaged SWB="+swb+" shots="+shots+" survivors="+units(level));
            h.assertTrue(shots>0 && units(level)<10,"No casualties");
            server.getCommands().performPrefixedCommand(source,"og clear");
            h.assertTrue(units(level)==0,"Failed cleanup");
            h.succeed();
        });
    }
    static int units(net.minecraft.server.level.ServerLevel level) {
        int count=0;
        for (Entity e : level.getAllEntities())
            if (e.isAlive() && e.getType().getDescriptionId().startsWith("entity.sectorfall.")) count++;
        return count;
    }
}
