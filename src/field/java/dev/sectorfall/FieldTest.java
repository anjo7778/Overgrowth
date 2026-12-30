package dev.sectorfall;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// Included only in development runs started with -PfieldTest. Always create a new flat world.
@EventBusSubscriber(modid=Sectorfall.ID, value=Dist.CLIENT)
public final class FieldTest {
    static final String NAME = "Sectorfall-test-"+System.currentTimeMillis();
    static final int[] SIZES=Arrays.stream(System.getProperty("field.sizes","10,25,50").split(",")).mapToInt(Integer::parseInt).toArray();
    static int start,age,trial,lastShots,opening;
    static long began;
    static Cow marker;
    static volatile boolean ready,closing,active,reopen;
    static int phase,stage;
    static boolean rigChecked;
    static volatile String photo;
    static long previous;
    static volatile String display="";
    static final Queue<Long> frames=new ConcurrentLinkedQueue<>();
    static final List<Long> times=new ArrayList<>();
    static void log(String line) { System.out.println("SFTEST "+line); }
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST,receiveCanceled=true)
    public static void checkStaminaLayer(RenderGuiLayerEvent.Pre event){
        if(!CampaignCheck.watching || !net.neoforged.neoforge.client.gui.VanillaGuiLayers.FOOD_LEVEL.equals(event.getName()))return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.options.hideGui || mc.player.isSpectator())return;
        if(event.isCanceled() && mc.player.getPersistentData().contains(CampaignRules.HUD))CampaignCheck.replacedFood=true;
        if(CampaignCheck.cleared && !event.isCanceled() && !mc.player.getPersistentData().contains(CampaignRules.HUD))
            CampaignCheck.restoredFood=true;
    }
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void movement(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event){
        if(TransitionCheck.enabled && event.getEntity() instanceof ServerPlayer p && NAME.equals(p.server.getWorldData().getLevelName()))
            TransitionCheck.input(p);
    }
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST)
    public static void studyKill(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event){
        if(StudyCheck.paired && event.getEntity() instanceof Fighter victim && !victim.level().isClientSide){
            var s=StudyCheck.current;
            if(s!=null && victim.battle==s.b){
                var killer=event.getSource().getEntity();
                if(killer instanceof Fighter f && f.droid()!=victim.droid())s.kills[f.droid()?1:0]++;
                else if(victim.getKillCredit() instanceof Fighter credit && credit.droid()!=victim.droid())
                    s.kills[credit.droid()?1:0]++;
                else s.uncredited++;
            }
        }
    }
    @SubscribeEvent public static void afterLiving(RenderLivingEvent.Post event){
        if(StudyCheck.enabled && event.getEntity() instanceof Fighter f && f.isAlive())StudyCheck.rendered++;
        if(DistanceTrial.pending!=null && event.getEntity()==DistanceTrial.pending)DistanceTrial.restore();
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e) {
        if(StudyCheck.enabled)StudyCheck.frame();
        if(DistanceTrial.pending!=null){
            DistanceTrial.restore();log("FAIL item scope escaped entity render");closing=true;
        }
        if(TierCheck.running && !closing){
            try{TierCheck.frame();}
            catch(Throwable problem){log("FAIL cost isolation "+problem);closing=true;}
        }
        long now=System.nanoTime();
        if (active && display.isEmpty()) {
            var mc=Minecraft.getInstance();
            var win=mc.getWindow();
            display=win.getWidth()+"x"+win.getHeight()+" graphics="+mc.options.graphicsMode().get()
                    +" view="+mc.options.renderDistance().get()+" sim="+mc.options.simulationDistance().get()
                    +" cap="+mc.options.framerateLimit().get()+" vsync="+mc.options.enableVsync().get();
        }
        if(active && previous!=0)frames.add(now-previous);
        previous=now;
        if(photo!=null) {
            var mc=Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory,photo,mc.getMainRenderTarget(),c->log("image "+c.getString()));
            photo=null;
        }
    }
    @SubscribeEvent public static void client(ClientTickEvent.Post e) {
        if(PlayCheck.enabled && !closing){
            try{PlayCheck.client(Minecraft.getInstance());}
            catch(Throwable ex){log("FAIL player route "+ex);ex.printStackTrace();closing=true;}
            return;
        }
        var mc=Minecraft.getInstance();
        if(!closing && TierCheck.running){
            try{TierCheck.effects(mc);}
            catch(Throwable problem){log("FAIL synthetic effects "+problem);closing=true;}
        }
        if(!closing && TierCheck.attach){
            try{TierCheck.client(mc);}
            catch(Throwable problem){log("FAIL synthetic layers "+problem);closing=true;}
        }
        if(!closing && ConquestCheck.menu){
            try{ConquestCheck.menu(mc);}
            catch(Throwable error){log("FAIL Conquest menu "+error);closing=true;}
            return;
        }
        if(reopen) {
            reopen=false;
            mc.level.disconnect();
            mc.disconnect(new TitleScreen());
            mc.createWorldOpenFlows().openWorld(NAME,()->{log("FAIL reopen");closing=true;});
        } else if(closing) {
            if(mc.level!=null)mc.level.disconnect();
            mc.disconnect();mc.stop();
        } else if(mc.screen instanceof TitleScreen && mc.getOverlay()==null && ++start==20) {
            var sodium=net.neoforged.fml.ModList.get().getModContainerById("sodium").orElseThrow();
            log("Sodium "+sodium.getModInfo().getVersion()+" renderer="+org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER)
                    +" size="+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight());
            if(TransitionCheck.enabled){
                try{TransitionCheck.menu(mc);}
                catch(Throwable problem){log("FAIL menu dimensions "+problem);closing=true;return;}
            }
            if(StudyCheck.enabled){
                try{StudyCheck.setup(mc);}catch(Throwable ex){log("FAIL study setup "+ex);closing=true;return;}
            }
            var settings=new LevelSettings(NAME,GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(NAME,settings,new WorldOptions(StudyCheck.worldSeed(),false,false),
                    access->access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),mc.screen);
        } else if(mc.player!=null && mc.getOverlay()==null && mc.screen==null){
            if(TransitionCheck.enabled){
                TransitionCheck.client(mc);
                ready=true;return;
            }
            if(StudyCheck.enabled){ready=true;return;}
            if(!rigChecked){
                try{ checkRigs(mc); rigChecked=true; }
                catch(Throwable error){log("FAIL rig test "+error);closing=true;return;}
            }
            mc.options.hideGui=!CampaignCheck.watching;
            if(CampaignCheck.watching){
                if(mc.player.getPersistentData().contains(CampaignRules.HUD))CampaignCheck.shown=true;
                else if(CampaignCheck.cleared)CampaignCheck.removed=true;
            }
            ready=true;
        }
    }
    static void checkRigs(Minecraft mc){
        for(var type:List.of(Sectorfall.TROOPER,Sectorfall.DROID)){
            Fighter f=type.get().create(mc.level);
            FieldRenderer renderer=(FieldRenderer)mc.getEntityRenderDispatcher().getRenderer(f);
            Rig rig=((FieldRenderer.Pose)renderer.getModel()).rig;
            check(rig!=null,"expected synthetic rig");
            check(rig.parts.containsKey("neck")==f.droid(),"unexpected synthetic neck");
            check(rig.require("head").parent==rig.require(f.droid()?"neck":"torso"),"head parent");
            if(f.droid())check(rig.require("neck").parent==rig.require("torso"),"neck parent");
            var v=new org.joml.Vector3f();
            var u=new org.joml.Vector3f();
            float worst=0,gripGap=0;
            for(int i=0;i<96;i++){
                f.tickCount=i;f.strideDistance=i*1.5f;
                f.pace=f.prevPace=i<8?0:i<20?.4f:1f;
                f.aimWeight=f.prevAim=i>=20 && i<72?1:0;
                f.shotWeight=f.prevShot=i==38?1:0;
                f.serviceWeight=f.prevService=i>=48 && i<60?1:0;
                f.hurtTime=i==70?5:0;f.deathTime=Math.max(0,i-78);
                rig.motion.pose(f,0,f.pace,i+.5f,(i%33)-16,(i%25)-12);
                var socket=rig.require("weapon_socket");
                socket.world.transformPosition(socket.pivot,v);
                BlendCheck.itemOrigin(renderer,u);
                gripGap=Math.max(gripGap,v.distance(u));
                for(var b:rig.parts.values()){
                    b.world.transformPosition(b.pivot,v);
                    check(Float.isFinite(v.lengthSquared()),"non-finite joint");
                    if(b.parent==null || b.name.equals("pelvis") || b.name.endsWith("kneepad"))continue;
                    b.parent.world.transformPosition(b.pivot,u);
                    worst=Math.max(worst,v.distance(u));
                }
            }
            check(worst<.01f,"joint separation "+worst);
            check(gripGap<.001f,"held item origin "+gripGap);
            log("PASS synthetic articulated joints "+type.getId()+" maxGap="+worst+" itemOriginGap="+gripGap);
            BlendCheck.run(f,renderer,rig);
        }
    }
    static void command(ServerPlayer p,String args){
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4)
                .withPosition(new Vec3(.5,-60,.5)), "og "+args);
    }
    static void check(boolean condition,String reason) {
        if(!condition)throw new IllegalStateException(reason);
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e) {
        var s=e.getServer();
        if(PlayCheck.enabled){
            if(!closing)try{PlayCheck.tick(s);}
            catch(Throwable ex){log("FAIL server route "+ex);ex.printStackTrace();closing=true;}
            return;
        }
        if(ConquestCheck.menu && !closing){
            try{ConquestCheck.verifyLaunch(s);}
            catch(Throwable error){log("FAIL title launch "+error);closing=true;}
            return;
        }
        if(!ready||closing||!NAME.equals(s.getWorldData().getLevelName())||s.getPlayerCount()!=1)return;
        var p=s.getPlayerList().getPlayers().getFirst();
        var world=s.overworld();
        var b=Battle.get(world);
        try {
            if(StudyCheck.enabled){StudyCheck.tick(p,b);return;}
            if(TransitionCheck.enabled){TransitionCheck.tick(p,b);return;}
            if(stage>=12){ConquestCheck.play(p,b);return;}
            if(stage==11){CampaignCheck.run(p,b);return;}
            if(trial==SIZES.length){
                if(stage==0)sector(p,b);
                else if(stage==1)front(p,b);
                else if(stage==2)city(p,b);
                else profile(p,b);
                return;
            }
            int n=SIZES[trial];
            if(++age==1){
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(world,.5,-49,-2,0,25);
                world.setDayTime(1000);
                if(marker==null){
                    marker=EntityType.COW.create(world);
                    marker.moveTo(0,-60,-5,0,0);marker.setNoAi(true);world.addFreshEntity(marker);
                }
            }
            if(trial==0 && age==45){
                p.setGameMode(GameType.SURVIVAL);
                command(p,"kit");
                check(com.tacz.guns.api.item.IGun.getIGunOrNull(p.getInventory().getItem(0))!=null,"player kit");
                command(p,"spawn humans 2"); command(p,"spawn droids 2");
                var bot=b.bots.getFirst();
                var ally=b.troops.getFirst();
                check(!b.isTarget(bot,p),"unenlisted");
                command(p,"join");
                check(b.isTarget(bot,p) && !b.isTarget(ally,p),"join");
                check(!ally.hurt(p.damageSources().playerAttack(p),2),"player friendly fire");
                check(!bot.hurt(p.damageSources().mobAttack(b.bots.getLast()),2),"AI friendly fire");
                check(bot.hurt(p.damageSources().playerAttack(p),2),"player hit droid");
                command(p,"leave");check(!b.isTarget(bot,p),"leave");
                command(p,"clear");
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(world,.5,-49,-2,0,25);
                log("PASS kit, spawn, join, damage filters, leave");
            }
            if(age==65){
                opening=0;
                command(p,"battle "+n+" "+4*n);
                log("START #"+trial+" "+b.stats()+" gun="+Armory.id(false)+"/"+Armory.id(true));
                check(b.troops.size()==n && b.bots.size()==4*n,"spawn count");
                check(Battle.blocked(b.bots.getFirst(),b.bots.getLast()) && Battle.blocked(b.troops.getFirst(),marker),"allies or bystanders");
                command(p,"pause");
                lastShots=b.shots;
            }
            if(age==80){
                check(b.paused && b.shots==lastShots,"pause");
                command(p,"resume");check(!b.paused,"resume");
                frames.clear();times.clear();
                display="";
                began=System.nanoTime();active=true;
            }
            if(age>80 && active){
                long time=s.getTickTimesNanos()[Math.floorMod(s.getTickCount()-1,100)];
                if(time>0) times.add(time);
                if(b.troops.size()+b.bots.size()>=4.5*n)opening++;
                if(age==140)log(String.format(Locale.ROOT,"PEAK #%d %s fpsFirst3s=%.1f alive=%d",
                        trial,display,frames.size()*1e9/(System.nanoTime()-began),b.troops.size()+b.bots.size()));
                if(age==150 && trial==0)photo="battle-"+NAME+"-"+trial+".png";
                if(age%100==0)log("STEP "+age+" "+b.stats()+" active="+b.fired.size());
                if(age==280 || b.lastOutcome!=0){
                    active=false;
                    var f=new ArrayList<>(frames);
                    Collections.sort(f);Collections.sort(times);
                    double sec=(System.nanoTime()-began)/1e9;
                    check(f.size()>0 && !times.isEmpty(),"missing samples");
                    double slow=f.subList((int)(f.size()*.99),f.size()).stream().mapToLong(Long::longValue).average().orElseThrow();
                    log(String.format(Locale.ROOT,"TAIL #%d low1=%.1f over50ms=%d nearFullTicks=%d",trial,1e9/slow,times.stream().filter(t->t>50_000_000).count(),opening));
                    log(String.format(Locale.ROOT,"SAMPLE #%d %dv%d ticks=%d fps=%.1f p99frame=%.1fms tps=%.2f p95tick=%.1fms shots=%d shooters=%d kills=%d bodies=%d",
                        trial,n,4*n,age-80,f.size()/sec,f.get((int)(f.size()*.99))/1e6,
                        (age-80)/sec,times.get((int)(times.size()*.95))/1e6,b.shots,b.fired.size(),b.lostBots+b.lostTroops,b.bodies.size()));
                }
            }
            if(age>95 && (b.lastOutcome!=0 || age>=(trial==0?1000:300))) {
                log("END #"+trial+" "+b.stats()+" outcome="+b.lastOutcome);
                check(b.shots>0 && b.lostTroops+b.lostBots>0,"no combat");
                if(trial==0)check(b.lastOutcome!=0,"battle never resolved");
                check(b.bodies.size()<=b.corpseCap,"body cap");
                check(b.lostBots+b.bots.size()==4*n && b.lostTroops+b.troops.size()==n,"casualty counts");
                command(p,"corpses 0");check(b.bodies.isEmpty(),"trim");command(p,"corpses 32");
                command(p,"clear");
                check(b.shots==0 && b.troops.isEmpty() && b.bots.isEmpty() && b.bodies.isEmpty()
                        && b.projectiles.isEmpty() && marker.isAlive(),"clear");
                age=0;
                trial++;
            }
        }catch(Throwable problem){
            log("FAIL "+problem); problem.printStackTrace();closing=true;
        }
    }
    static void sector(ServerPlayer p,Battle b) {
        var m=b.campaign;
        int t=++phase;
        if(t==1){
            command(p,"hold 1 1");
            check(m.active() && b.troops.size()==1 && b.bots.size()==1,"hold command");
            for(var f:List.of(b.troops.getFirst(),b.bots.getFirst()))f.setNoAi(true);
            b.troops.getFirst().teleportTo(.5,-60,25.5);
        }
        if(t==31){
            check(m.pressure[1]==30,"initial capture "+m.status());
            b.bots.getFirst().teleportTo(2.5,-60,25.5);
        }
        if(t==51){
            check(m.pressure[1]==30,"tie");
            b.bots.getFirst().teleportTo(13.5,-60,25.5);
            b.troops.getFirst().teleportTo(-13.5,-60,25.5);
        }
        if(t==71){
            check(m.pressure[1]==30,"empty");
            b.troops.getFirst().teleportTo(.5,-60,25.5);
        }
        if(t==110 || t==180){
            check(m.owners[1]==(t==110?1:2),"capture "+t+" "+m.status());
            b.troops.getFirst().teleportTo(t==110?-13.5:.5,-60,25.5);
            b.bots.getFirst().teleportTo(t==110?.5:13.5,-60,25.5);
        }
        if(t==250){
            check(m.owners[1]==1,"trooper recapture");
            command(p,"pause");
            ready=false;reopen=true;
            log("PASS 0.2 tie, empty, T-D-T captures. Reloading "+m.status());
        }
        if(t==251 && !m.loaded(b.level)){
            if(++waitForChunks>200)throw new IllegalStateException("arena chunks unavailable after reload");
            phase--;return;
        }
        if(t==251){
            check(b.reload && b.paused && m.owners[1]==1 && m.hold>0,"saved sector "+m.status());
            command(p,"resume");
            check(!b.paused && b.troops.size()==1 && b.bots.size()==1,"restored roster");
            log("PASS 0.2 saved world reopen and resume "+b.stats());
            command(p,"clear");
            command(p,"hold 8 2");
        }
        if(t>251 && b.lastOutcome!=0){
            check(b.lastOutcome!=3 && b.shots>0 && m.owners[1]==b.lastOutcome,"natural point win");
            log("PASS 0.2 live point "+b.stats());
            command(p,"clear");phase=0;stage=1;
        }
        if(t>1150)throw new IllegalStateException("stuck "+b.stats());
    }
    static int waitForChunks;
    static void front(ServerPlayer p,Battle b){
        int t=++phase;
        var m=b.campaign;
        if(t==1){
            command(p,"front 1 1");
            check(m.linked() && m.target(true)==1 && m.target(false)==1,"B initial");
            for(var f:List.of(b.troops.getFirst(),b.bots.getFirst()))f.setNoAi(true);
            // An isolated raider cannot take the last point without a route via B.
            var c=m.center(2);
            b.troops.getFirst().teleportTo(c.x,c.y,c.z);
        }
        if(t==65)check(m.owners[2]==2 && m.pressure[2]==0,"base bypass");
        if(t>=65 && t<=65+12*65 && (t-65)%65==0){
            int flip=(t-65)/65;
            boolean human=flip%2==0;
            if(flip>0)check(m.owners[1]==(human?2:1) && m.target(human)==(human?0:2),"front reversal "+flip+" "+m.status());
            if(flip==12){
                log("PASS 0.3 locked bases and 12 changes of front "+m.status());
                command(p,"clear");phase=0;stage=2;return;
            }
            var center=m.center(1);
            b.troops.getFirst().teleportTo(center.x,center.y,center.z+(human?0:12));
            b.bots.getFirst().teleportTo(center.x,center.y,center.z+(human?12:0));
        }
        check(m.reserveD==1 && m.reserveH==1 && b.troops.size()+b.bots.size()==2,"duplicated wave");
    }
    static void city(ServerPlayer p,Battle b){
        int t=++phase;
        var m=b.campaign;
        if(t==1){
            p.teleportTo(b.level,.5,-49,-2,0,25);
            command(p,"city 12 3");
            check(m.city(),"city start");
            check(b.level.getBlockState(m.point(1).relative(m.face.getClockWise(),8))
                .is(net.minecraft.world.level.block.Blocks.DEEPSLATE_BRICKS),"street cover");
        }
        if(t==145){
            command(p,"pause");
            log("City checkpoint "+b.stats());
            ready=false;reopen=true;
            return;
        }
        if(t>=146 && b.reload){
            if(!m.loaded(b.level) && t<245)return;
            check(m.city() && b.paused && m.elapsed==144,"city checkpoint "+m.elapsed);
            command(p,"resume");
            check(!b.paused && !b.reload,"city resume");
            log("PASS beta city reload "+b.stats());
        }
        check(b.troops.size()+m.reserveH+b.lostTroops==24 && b.bots.size()+m.reserveD+b.lostBots==6,"reserve accounting "+b.stats());
        if(b.lastOutcome!=0){
            check(b.lastOutcome==1 && m.hold>=100 && m.reserveD<3 && b.shots>0,"campaign outcome "+b.stats());
            var cover=m.point(1).relative(m.face.getClockWise(),8);
            log("PASS 1.0 city victory "+b.stats());
            command(p,"clear");
            check(b.level.isEmptyBlock(cover) && b.troops.isEmpty() && !m.active(),"city cleanup");
            phase=0;stage=3;
        }
        check(t<1800,"stuck in city "+b.stats());
    }
    static long bulletTime,heapStart,heapPeak;
    @SubscribeEvent public static void beforeBullet(net.neoforged.neoforge.event.tick.EntityTickEvent.Pre event){
        if(Meter.sampling && event.getEntity() instanceof com.tacz.guns.entity.EntityKineticBullet b
                && !b.level().isClientSide)bulletTime=System.nanoTime();
    }
    @SubscribeEvent public static void afterBullet(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event){
        if(Meter.sampling && event.getEntity() instanceof com.tacz.guns.entity.EntityKineticBullet b
                && !b.level().isClientSide)Meter.bullets+=System.nanoTime()-bulletTime;
    }
    static long heap(){
        var r=Runtime.getRuntime();
        return (r.totalMemory()-r.freeMemory())>>20;
    }
    static void profile(ServerPlayer p,Battle b){
        int t=++phase;
        String mode=stage<=6?"battle":"city";
        if(t==1){
            int order=(stage-3)%4;
            Meter.tuned=order==1||order==2;
            command(p,mode+" 100 400");
            check(b.troops.size()==100 && b.bots.size()==400,"profile deployment "+mode);
            command(p,"pause");
        }
        if(t==31){
            command(p,"resume");frames.clear();times.clear();display="";
            heapStart=heapPeak=heap();Meter.reset();Meter.sampling=true;
            began=System.nanoTime();active=true;
        }
        if(t>31 && t<=231){
            var server=b.level.getServer();
            times.add(server.getTickTimesNanos()[Math.floorMod(server.getTickCount()-1,100)]);
            heapPeak=Math.max(heapPeak,heap());
        }
        if(t==231){
            active=false;Meter.sampling=false;
            double sec=(System.nanoTime()-began)/1e9;
            var f=new ArrayList<>(frames);Collections.sort(f);Collections.sort(times);
            check(f.size()>1 && Meter.draws>0 && b.shots>0,"missing proxy render or combat");
            log(String.format(Locale.ROOT,"PROFILE synthetic %s tuned=%s %s start=500 end=%d shots=%d shooters=%d fps=%.2f frameP50=%.1f frameP95=%.1f frameP99=%.1f tps=%.2f meanTick=%.2f p95Tick=%.2f heapMiB=%d/%d/%d",
                mode,Meter.tuned,display,b.troops.size()+b.bots.size(),b.shots,b.fired.size(),f.size()/sec,
                f.get(f.size()/2)/1e6,f.get((int)(f.size()*.95))/1e6,f.get((int)(f.size()*.99))/1e6,200/sec,
                times.stream().mapToLong(Long::longValue).average().orElseThrow()/1e6,times.get(189)/1e6,heapStart,heapPeak,heap()));
            log(String.format(Locale.ROOT,"COST %s tuned=%s totalMs targeting=%.1f lane=%.1f paths=%.1f bulletTicks=%.1f effects=%.1f modelSubmit=%.1f draws=%d",
                mode,Meter.tuned,Meter.targeting/1e6,Meter.checks/1e6,Meter.paths/1e6,Meter.bullets/1e6,Meter.effects/1e6,Meter.models/1e6,Meter.draws));
            command(p,"clear");
        }
        if(t==270){
            check(b.troops.isEmpty() && b.bots.isEmpty() && b.bodies.isEmpty() && b.projectiles.isEmpty() && !b.campaign.active(),"profile cleanup");
            log("CLEAN "+mode+" heapMiB="+heap());
            phase=0;
            stage++;
        }
    }
}
