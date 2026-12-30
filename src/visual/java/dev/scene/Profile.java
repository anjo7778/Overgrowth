package dev.scene;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One opt-in benchmark in a disposable world. Records only timing and aggregate combat data. */
final class Profile {
    private static final String WORLD="Profile-"+UUID.randomUUID();
    private static final int TICKS=200;
    private static final String[] MODES={"battle","city","city","battle"};
    private static final boolean[] TUNING={true,false,true,false};
    private volatile boolean ready,closing;
    private volatile int skins;
    private volatile Sample active;
    private int title,age,section,stage;
    private java.lang.reflect.Field tuning;
    private final Set<Integer> shooters=new HashSet<>();
    private int shots;
    private long startTick;
    private static final class Sample {
        final Queue<Long> frames=new ConcurrentLinkedQueue<>();
        final List<Long> ticks=new ArrayList<>();
        final long initial=heap();
        long peak=initial,begin;
        int nearFull;
        String early;
    }
    Profile(){
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::frame);
        NeoForge.EVENT_BUS.addListener(this::before);
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::fire);
        report("enabled");
    }
    private static void report(String s){System.out.println("PROFILE4 "+s);}
    private static long heap(){var r=Runtime.getRuntime();return (r.totalMemory()-r.freeMemory())>>20;}
    private static int side(Entity e){
        return switch(e.getType().getDescriptionId()){
            case "entity.sectorfall.trooper" -> 1;
            case "entity.sectorfall.droid" -> 2;
            default -> 0;
        };
    }
    private void client(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        if(closing){
            if(mc.level!=null)mc.level.disconnect();
            mc.disconnect();mc.stop();return;
        }
        if(mc.screen instanceof TitleScreen && mc.getOverlay()==null && ++title==20){
            var settings=new LevelSettings(WORLD,GameType.CREATIVE,false,Difficulty.PEACEFUL,true,
                    new GameRules(),WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(WORLD,settings,new WorldOptions(7262L,false,false),
                    a->a.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),mc.screen);
            return;
        }
        if(mc.level==null || mc.player==null || mc.screen!=null || mc.getOverlay()!=null)return;
        mc.options.hideGui=true;
        if(!ready){
            var win=mc.getWindow();
            report("display="+win.getWidth()+"x"+win.getHeight()+" graphics="+mc.options.graphicsMode().get()
                    +" view="+mc.options.renderDistance().get()+" sim="+mc.options.simulationDistance().get()
                    +" cap="+mc.options.framerateLimit().get()+" vsync="+mc.options.enableVsync().get()
                    +" fov="+mc.options.fov().get()+" renderer="+org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER));
            ready=true;
        }
        if(skins!=3 && active==null){
            for(var entity:mc.level.entitiesForRendering())if(entity instanceof Mob mob){
                int id=side(mob);
                if(id==0 || (skins&id)!=0)continue;
                var renderer=mc.getEntityRenderDispatcher().getRenderer(mob);
                if(renderer.getTextureLocation(mob).getNamespace().equals("sectorfall"))skins|=id;
                if(skins==3){report("customRenderers=both");break;}
            }
        }
    }
    private void frame(RenderFrameEvent.Post event){
        var sample=active;
        if(sample!=null)sample.frames.add(System.nanoTime());
    }
    private void fire(GunFirePostEvent event){
        var unit=event.getShooter();
        if(active!=null && !unit.level().isClientSide && side(unit)!=0){
            shots++;shooters.add(unit.getId());
        }
    }
    private static void order(ServerPlayer p,String args){
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4)
                .withPosition(new Vec3(.5,-60,.5)).withRotation(net.minecraft.world.phys.Vec2.ZERO),"og "+args);
    }
    private record Counts(int team1,int team2){
        public String toString(){return team1+"+"+team2;}
    }
    private static Counts count(ServerPlayer p){
        int a=0,b=0;
        for(var e:p.server.overworld().getAllEntities())if(e.isAlive()){
            int side=side(e);if(side==1)a++;if(side==2)b++;
        }
        return new Counts(a,b);
    }
    private void mode(ServerPlayer p,boolean value){
        try{
            if(tuning==null){
                for(var entity:p.server.overworld().getAllEntities())if(side(entity)!=0){
                    Class<?> meter=entity.getClass().getClassLoader().loadClass("dev.sectorfall.Meter");
                    tuning=meter.getDeclaredField("tuned");
                    tuning.setAccessible(true);break;
                }
            }
            if(tuning!=null){
                tuning.setBoolean(null,value);
                report("section="+section+" tuning="+tuning.getBoolean(null));
            }else report("default tuning only");
        }catch(ReflectiveOperationException|RuntimeException ex){
            report("tuning unavailable "+ex.getClass().getSimpleName());
        }
    }
    private static double pct(List<Long> sorted,double p){
        if(sorted.isEmpty())return Double.NaN;
        return sorted.get((int)Math.ceil(sorted.size()*p)-1)/1e6;
    }
    private void finish(ServerPlayer p,Sample s,long end){
        var survivors=count(p);
        long endHeap=heap();
        var lengths=new ArrayList<Long>();
        long last=0;
        int frames=0,first=0;
        for(long time:s.frames){
            if(time<=s.begin || time>end)continue;
            if(last>0)lengths.add(time-last);
            if(time-s.begin<=3_000_000_000L)first++;
            last=time;frames++;
        }
        Collections.sort(lengths);Collections.sort(s.ticks);
        int n=lengths.size();
        double low=1e9/lengths.subList(n-(int)Math.ceil(n*.01),n).stream().mapToLong(Long::longValue).average().orElse(Double.NaN);
        double sec=(end-s.begin)/1e9;
        report(String.format(Locale.ROOT,
            "result section=%d map=%s secs=%.3f frames=%d fps=%.2f first3=%.2f low1=%.2f p50=%.2f p95=%.2f p99=%.2f tps=%.2f mspt=%.2f p95tick=%.2f slow=%d peakTicks=%d at60=%s end=%s shots=%d shooters=%d heap=%d/%d/%d",
            section,MODES[section],sec,frames,frames/sec,first/3.0,low,pct(lengths,.5),pct(lengths,.95),pct(lengths,.99),
            TICKS/sec,s.ticks.stream().mapToLong(Long::longValue).average().orElse(0)/1e6,pct(s.ticks,.95),
            s.ticks.stream().filter(t->t>50_000_000L).count(),s.nearFull,s.early,survivors,shots,shooters.size(),s.initial,s.peak,endHeap));
    }
    private void before(ServerTickEvent.Pre e){if(active!=null)startTick=System.nanoTime();}
    private void server(ServerTickEvent.Post e){
        var server=e.getServer();
        if(!ready || closing || !WORLD.equals(server.getWorldData().getLevelName()) || server.getPlayerCount()!=1)return;
        var p=server.getPlayerList().getPlayers().getFirst();
        var level=server.overworld();
        try{
            if(++age==1){
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(level,-6,-21,-2,0,56);
                level.setDayTime(4200);
                level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,server);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,server);
            }
            if(age<100)return;
            if(section==MODES.length){
                if(++stage>12){report("complete");closing=true;}
                return;
            }
            int t=++stage;
            if(t==1){
                order(p,MODES[section]+" 100 400");
                order(p,"pause");
            }
            if(t==10)mode(p,TUNING[section]);
            if(t==81){
                var units=count(p);
                report("start section="+section+" units="+units+" customMask="+skins);
                if(units.team1!=100 || units.team2!=400){order(p,"clear");closing=true;return;}
                shots=0;shooters.clear();
                var s=new Sample();order(p,"resume");
                s.begin=System.nanoTime();active=s;
            }
            if(t>81 && t<=81+TICKS){
                var s=active;
                long now=System.nanoTime();
                s.ticks.add(now-startTick);
                s.peak=Math.max(s.peak,heap());
                var units=count(p);
                if(units.team1+units.team2>=450)s.nearFull++;
                if(t==141)s.early=units.toString();
                if(t==81+TICKS){
                    active=null;
                    finish(p,s,now);
                    order(p,"stats");
                    order(p,"clear");
                }
            }
            if(t==321){
                report("cleared section="+section+" remaining="+count(p)+" heap="+heap());
                section++;stage=0;
            }
        }catch(Throwable error){
            active=null;report("stopped "+error.getClass().getSimpleName());closing=true;
        }
    }
}
