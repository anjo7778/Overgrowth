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
    static long previous,deadline,begin;
    static final List<Long> work=new ArrayList<>();
    static final Set<Integer> fired=new HashSet<>();
    static int total,near;
    static boolean measuring;
    static boolean prepared;
    public ServerCheck() {
        // GameTest normally runs faster than real time. TaCZ uses a real-time cooldown.
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> {
            // GameTest chooses random template coordinates, sometimes right on a chunk edge.
            // Keep its neighbors ticking too. Restrict this to the disposable test server.
            if (!prepared) {
                var level=e.getServer().overworld();
                if (level!=null && !level.getForcedChunks().isEmpty()) {
                    prepared=true;
                    for (long key:level.getForcedChunks().toLongArray()) {
                        var center=new net.minecraft.world.level.ChunkPos(key);
                        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
                            level.setChunkForced(center.x+x,center.z+z,true);
                    }
                }
            }
            if (!active) return;
            long now=System.nanoTime();
            if (measuring && previous!=0) {
                work.add(now-previous);
                if (units(e.getServer().overworld())>=total*.9) near++;
            }
            if (deadline==0) deadline=now;
            while (deadline>System.nanoTime())
                java.util.concurrent.locks.LockSupport.parkNanos(deadline-System.nanoTime());
            previous=System.nanoTime();
            deadline+=50_000_000L;
            if (measuring && begin==0) begin=previous;
        });
        NeoForge.EVENT_BUS.addListener((GunFirePostEvent e) -> {
            if (active) { shots++; fired.add(e.getShooter().getId()); }
        });
    }
    @GameTest(template="empty",timeoutTicks=10500)
    @PrefixGameTestTemplate(false)
    public static void test(GameTestHelper h) {
        System.out.println("CHECK entered test");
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
        for(int x=-4;x<=4;x++)for(int z=-1;z<=4;z++)level.setChunkForced(x,z,true);
        for(int x=-54;x<=54;x++)for(int z=-5;z<=55;z++)
            level.setBlockAndUpdate(new BlockPos(x,89,z),Blocks.STONE.defaultBlockState());
        active=true;
        if(swb && Files.exists(Path.of("campaign.flag"))){
            campaign(h,source);return;
        }
        if (swb && Files.exists(Path.of("benchmark.flag"))) {
            java.util.function.Consumer<String> cmd=s->server.getCommands().performPrefixedCommand(source,"og "+s);
            for (int i=0;i<4;i++) {
                int trial=i, n=i==0?50:100, at=40+i*245;
                h.runAfterDelay(at,()->{
                    total=n*5;
                    long t=System.nanoTime();
                    cmd.accept("battle "+n+" "+4*n);
                    System.out.printf(Locale.ROOT,"SCALE trial=%d spawnMs=%.1f alive=%d%n",trial,(System.nanoTime()-t)/1e6,units(level));
                    h.assertTrue(units(level)==total,"Deployment incomplete");
                    shots=near=0;
                    fired.clear(); work.clear();
                    previous=begin=deadline=0;
                    measuring=true;
                });
                for (int k:new int[]{50,100,150,200}) h.runAfterDelay(at+k+1,()->{
                    System.out.println("SCALE trial="+trial+" tick="+k+" alive="+units(level)+" shots="+shots+" fired="+fired.size());
                    cmd.accept("stats");
                    if(k!=200)return;
                    measuring=false;
                    double sec=(previous-begin)/1e9;
                    work.sort(null);
                    int len=work.size();
                    System.out.printf(Locale.ROOT,"SCALE trial=%d ticks=%d tps=%.2f avgMs=%.2f p95Ms=%.2f p99Ms=%.2f maxMs=%.2f slow=%d near=%d%n",
                        trial,len,len/sec,work.stream().mapToLong(Long::longValue).average().orElseThrow()/1e6,
                        work.get((int)Math.ceil(len*.95)-1)/1e6,work.get((int)Math.ceil(len*.99)-1)/1e6,work.getLast()/1e6,
                        work.stream().filter(t->t>50_000_000L).count(),near);
                    h.assertTrue(shots>0 && units(level)<total,"No combat");
                    if(trial!=3) {
                        cmd.accept("clear");
                        h.assertTrue(units(level)==0,"Cleanup failed");
                    }
                });
                if (trial==3) for(int k=300;k<=1500;k+=100) {
                    int tick=k;
                    h.runAfterDelay(at+k,()->{
                        cmd.accept("stats");
                        boolean a=false,b=false;
                        for(Entity e:level.getAllEntities())if(e.isAlive()){
                            a|=e.getType().getDescriptionId().equals("entity.sectorfall.trooper");
                            b|=e.getType().getDescriptionId().equals("entity.sectorfall.droid");
                        }
                        if (!a||!b||tick==1500) {
                            System.out.println("SCALE final tick="+tick+" alive="+units(level)+" fired="+fired.size()+" shots="+shots);
                            active=false;
                            cmd.accept("clear");
                            h.assertTrue(units(level)==0,"Final cleanup failed");
                            h.succeed();
                        }
                    });
                }
            }
            return;
        }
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
    static void campaign(GameTestHelper h,net.minecraft.commands.CommandSourceStack source){
        var level=h.getLevel();
        java.util.function.ToIntFunction<String> run=order->{
            try{return level.getServer().getCommands().getDispatcher().execute("og "+order,source);}
            catch(Exception error){throw new IllegalStateException(error);}
        };
        var lamp=new BlockPos(8,90,25);
        h.runAfterDelay(40,()->{
            level.setBlockAndUpdate(lamp,Blocks.GOLD_BLOCK.defaultBlockState());
            h.assertTrue(run.applyAsInt("city 4 4")==0 && units(level)==0 && level.getBlockState(lamp).is(Blocks.GOLD_BLOCK),"overwrote terrain");
            level.setBlockAndUpdate(lamp,Blocks.AIR.defaultBlockState());
            h.assertTrue(run.applyAsInt("city 100 401")==0 && units(level)==0,"limit");
            System.out.println("CHECK blocked terrain, cap and rollback passed");
        });
        for(int i=0;i<2;i++){
            int at=60+i*240;
            String mode=i==0?"front":"city";
            h.runAfterDelay(at,()->{
                shots=0; fired.clear(); work.clear();deadline=previous=begin=0;
                h.assertTrue(run.applyAsInt(mode+" 25 100")==1 && units(level)==125,"field formation");
                measuring=true;
            });
            if(mode.equals("city"))h.runAfterDelay(at+6,()->{
                var checked=new HashSet<String>();
                for(var entity:level.getAllEntities()){
                    String id=entity.getType().getDescriptionId();
                    if(!(entity instanceof net.minecraft.world.entity.Mob unit) || !id.startsWith("entity.sectorfall.") || !unit.onGround() || !checked.add(id))continue;
                    for(int z:new int[]{22,28}){
                        var path=unit.getNavigation().createPath(new BlockPos(0,90,z),0);
                        h.assertTrue(path!=null && path.canReach(),"blocked approach "+id+" z="+z);
                    }
                }
                h.assertTrue(checked.size()==2,"missing faction");
                System.out.println("CHECK 0.4 both armies can path to both sides of the central plaza");
            });
            h.runAfterDelay(at+201,()->{
                measuring=false;
                work.sort(null);
                run.applyAsInt("stats");
                System.out.printf(Locale.ROOT,"CHECK 0.4 %s 25v100 shots=%d shooters=%d survivors=%d p95Ms=%.2f slow=%d%n",
                    mode,shots,fired.size(),units(level),work.get(189)/1e6,work.stream().filter(t->t>50_000_000L).count());
                h.assertTrue(shots>0 && units(level)<=125,"engagement");
                if(mode.equals("city"))level.setBlockAndUpdate(lamp,Blocks.GOLD_BLOCK.defaultBlockState());
                run.applyAsInt("clear");
                h.assertTrue(units(level)==0,"cleanup");
                if(mode.equals("city")){
                    h.assertTrue(level.getBlockState(lamp).is(Blocks.GOLD_BLOCK),"player edit was removed");
                    level.setBlockAndUpdate(lamp,Blocks.AIR.defaultBlockState());
                }
            });
        }
        // Accelerate an idle five-minute control session with both teams ordered to hold still.
        h.runAfterDelay(535,()->{
            active=false;
            run.applyAsInt("front 2 2");
            for(var entity:level.getAllEntities())if(entity instanceof net.minecraft.world.entity.Mob f
                    && f.getType().getDescriptionId().startsWith("entity.sectorfall."))f.setNoAi(true);
        });
        h.runAfterDelay(6540,()->{
            h.assertTrue(units(level)==4 && run.applyAsInt("result")==3,"5 minute deadlock");
            run.applyAsInt("clear");
            for(int j=0;j<12;j++){
                h.assertTrue(run.applyAsInt("front 5 15")==1 && units(level)==20,"cycle "+j);
                run.applyAsInt("clear");
                h.assertTrue(units(level)==0,"stale units");
            }
            System.out.println("CHECK beta 6000 ticks and 12 resets passed");
            shots=0;deadline=previous=begin=0;active=true;
            work.clear();fired.clear();
            h.assertTrue(run.applyAsInt("city 100 400")==1 && units(level)==500,"city stress formation");
            measuring=true;
        });
        h.runAfterDelay(6741,()->{
            measuring=false;
            work.sort(null);
            run.applyAsInt("stats");
            System.out.printf(Locale.ROOT,"CHECK city 100v400 shots=%d shooters=%d survivors=%d tps=%.2f p95Ms=%.2f slow=%d%n",
                    shots,fired.size(),units(level),work.size()*1e9/(previous-begin),work.get(189)/1e6,work.stream().filter(t->t>50_000_000L).count());
            h.assertTrue(units(level)<=500 && shots>0,"city stress");
            run.applyAsInt("clear");
        });
        h.runAfterDelay(6780,()->{
            shots=0;deadline=previous=0;
            h.assertTrue(run.applyAsInt("city 1 16")==1,"city campaign");
        });
        for(int tick=6880;tick<=9580;tick+=100){
            int at=tick;
            h.runAfterDelay(tick,()->{
                int result=run.applyAsInt("result");
                if(result==0){
                    h.assertTrue(at<9580,"campaign stuck");return;
                }
                h.assertTrue(result==2 && shots>0,"droid victory");
                System.out.println("CHECK 1.0 droid victory shots="+shots+" tick="+(at-6780));
                run.applyAsInt("clear");
                h.assertTrue(units(level)==0 && level.isEmptyBlock(lamp),"end state");
                active=false;
                h.succeed();
            });
        }
    }
    static int units(net.minecraft.server.level.ServerLevel level) {
        int count=0;
        for (Entity e : level.getAllEntities())
            if (e.isAlive() && e.getType().getDescriptionId().startsWith("entity.sectorfall.")) count++;
        return count;
    }
}
