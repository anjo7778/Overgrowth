package dev.sectorfall;

import com.tacz.guns.entity.EntityKineticBullet;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

final class Battle {
    private static final Map<ServerLevel,Battle> BY_LEVEL = new IdentityHashMap<>();
    static final int LIMIT = 500;
    final ServerLevel level;
    final List<Fighter> troops = new ArrayList<>(), bots = new ArrayList<>();
    final Set<EntityKineticBullet> projectiles = new HashSet<>();
    final Set<Integer> fired = new HashSet<>();
    final Map<UUID,CampaignRules.Reserve> reserves=new HashMap<>();
    final Set<UUID> enlisted = new HashSet<>();
    final Deque<Fighter> bodies = new ArrayDeque<>();
    final int[] layers={Fighter.FULL,Fighter.FULL};
    boolean effects = true, paused;
    int corpseTicks = 70, corpseCap = 32, effectCap = 24;
    int shots, ticks, lostTroops, lostBots, bursts, lastOutcome;
    UUID observer;
    Conquest round;
    final Campaign campaign;
    boolean reload;
    private Battle(ServerLevel level) {
        this.level=level;
        campaign=Campaign.get(level);
        if(campaign.active()){
            reload=true; paused=campaign.outcome==0;
            lastOutcome=campaign.outcome;ticks=campaign.elapsed;shots=campaign.shots;
            lostTroops=campaign.lostH;lostBots=campaign.lostD;
        }
    }
    static Battle current(ServerLevel level) { return BY_LEVEL.get(level); }
    static Battle get(ServerLevel level) { return BY_LEVEL.computeIfAbsent(level, Battle::new); }
    static void release(ServerLevel level) {
        var b=BY_LEVEL.remove(level);
        if(b!=null){
            if(b.round!=null)b.round.releaseField();
            ConquestLaunch.close(b.round);
            CampaignRules.end(b);
        }
    }

    static boolean blocked(Entity attacker, Entity victim) {
        if (victim instanceof Fighter f && f.battle != null && f.battle.paused) return true;
        if (attacker instanceof Fighter f && f.battle != null)
            return f.battle.paused || !(victim instanceof LivingEntity living && f.battle.isTarget(f,living));
        return attacker instanceof Player && victim instanceof Fighter f && !f.droid();
    }
    boolean isTarget(Fighter self, LivingEntity target) {
        if (!target.isAlive() || target.level() != level) return false;
        if (target instanceof Fighter other) return other.battle == this && other.droid() != self.droid();
        return self.droid() && target instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()
                && enlisted.contains(p.getUUID()) && (round==null || round.active(p));
    }
    LivingEntity nearest(Fighter self) {
        LivingEntity best = null;
        double range = 128 * 128;
        for (var unit : self.droid() ? troops : bots) {
            double score = self.distanceToSqr(unit);
            if (score < range && unit.isAlive() && (round==null || ConquestTactics.relevant(self,unit))) { range = score; best = unit; }
        }
        if (self.droid() && !enlisted.isEmpty()) {
            for (var p : level.players()) {
                var score = self.distanceToSqr(p);
                if (score < range && isTarget(self,p) && (round==null || ConquestTactics.relevant(self,p))) { range = score; best = p; }
            }
        }
        return best;
    }
    record Slot(Vec3 at, boolean droid) {}
    // Place the two ranks across the viewer's line of sight, away from the observer.
    void plan(List<Slot> slots, Vec3 start, Direction forward, int size, boolean droid,boolean wave) {
        int width = Math.min(24, (int)Math.ceil(Math.sqrt(size * 2.5)));
        var side = forward.getClockWise();
        if(wave)width=24;
        for (int i=0; i<(wave?384:size); i++) {
            if(wave && slots.size()>=size)break;
            double across = (droid ? 1 : -1) * ((campaign.linked()?25:13) + 1.65 * (i / width));
            double ahead = 25 + 1.65 * (i % width - (width-1)*0.5);
            double x = start.x + side.getStepX()*across + forward.getStepX()*ahead;
            double z = start.z + side.getStepZ()*across + forward.getStepZ()*ahead;
            var at = BlockPos.containing(x, start.y, z);
            if (!level.hasChunkAt(at) || !level.getWorldBorder().isWithinBounds(at)){
                if(wave)continue;
                throw new IllegalArgumentException("Formation outside loaded terrain. Move toward the center of a flat area.");
            }
            boolean placed = false;
            for (int offset : new int[]{0,1,-1,2,-2,3,-3}) {
                var pos = at.offset(0,offset,0);
                var box = new AABB(x-0.31,pos.getY(),z-0.31,x+0.31,pos.getY()+1.91,z+0.31);
                if (!level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                        || !level.noCollision(box) || level.containsAnyLiquid(box)
                        || !level.getEntities((Entity)null,box,e->e instanceof LivingEntity && e.isAlive()).isEmpty()) continue;
                slots.add(new Slot(new Vec3(x,pos.getY(),z),droid));
                placed = true;
                break;
            }
            if (!placed && !wave) throw new IllegalArgumentException("Blocked rank at " + at.toShortString() + ". Use open, flat ground or /og clear.");
        }
    }
    int wave(Vec3 start,Direction face,int count,boolean droid){
        var slots=new ArrayList<Slot>();
        plan(slots,start,face,count,droid,true);
        try {deploy(slots,face);}
        catch(RuntimeException e){pause(true);campaign.announce(this,"Deployment failed. Battle paused.");return 0;}
        return slots.size();
    }
    void spawn(Vec3 start, Direction face, int humans, int droids, UUID viewer) {
        if (humans+droids+troops.size()+bots.size() > LIMIT) throw new IllegalArgumentException("Limit is 500 live units per dimension.");
        var slots = new ArrayList<Slot>();
        plan(slots,start,face,humans,false,false);
        plan(slots,start,face,droids,true,false);
        deploy(slots,face);
        observer=viewer;
        lastOutcome=0;
    }
    void deploy(List<Slot> slots,Direction face){
        var batch = new ArrayList<Fighter>();
        try {
            for (var slot:slots) {
                var unit = (slot.droid ? Sectorfall.DROID : Sectorfall.TROOPER).get().create(level);
                if (unit == null) throw new IllegalStateException("Unit unavailable");
                var p = slot.at;
                unit.moveTo(p.x,p.y,p.z,(slot.droid ? face.getCounterClockWise() : face.getClockWise()).toYRot(),0);
                unit.deploy(this,Armory.issue(level.registryAccess(),slot.droid));
                batch.add(unit);
                if (!level.addFreshEntity(unit)) throw new IllegalStateException("Spawn canceled");
            }
        } catch (RuntimeException ex) {
            batch.forEach(Entity::discard);
            if (ex instanceof IllegalArgumentException) throw ex;
            com.mojang.logging.LogUtils.getLogger().error("Sectorfall deployment failed", ex);
            throw new IllegalStateException("Could not deploy. Check the TaCZ pack and server log.",ex);
        }
        for (var f:batch) (f.droid()?bots:troops).add(f);
    }
    void killed(Fighter f) {
        if(round!=null && round.command!=null && lastOutcome==0)round.command.loss(f.droid()?1:0,f.position());
        if(round!=null && lastOutcome==0)round.rules.casualty(f.droid()?1:0);
        if (f.droid()) lostBots++; else lostTroops++;
        bodies.addLast(f);
        trim();
    }
    void trim() {
        while (bodies.size()>corpseCap) bodies.removeFirst().discard();
    }
    void effects(Fighter f, boolean fatal) {
        if (bursts++ >= effectCap) return;
        long t=Meter.sampling?System.nanoTime():0;
        boolean light=Meter.tuned && troops.size()+bots.size()>250;
        var material = f.droid() ? Blocks.RAW_IRON_BLOCK : Blocks.REDSTONE_BLOCK;
        var pos = f.position().add(0,1.2,0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,material.defaultBlockState()),
                pos.x,pos.y,pos.z,fatal?(light?9:14):(light?2:4),.22,.2,.22,.08);
        if (f.droid()) level.sendParticles(ParticleTypes.ELECTRIC_SPARK,pos.x,pos.y,pos.z,light?3:6,.25,.3,.25,.1);
        if(t!=0)Meter.effects+=System.nanoTime()-t;
    }
    void pause(boolean value) {
        paused=value;
        if (value) {
            troops.forEach(Fighter::halt); bots.forEach(Fighter::halt);
            clearShots();
        }
    }
    private void clearShots() {
        projectiles.forEach(Entity::discard);
        projectiles.clear();
    }
    void clear() {
        Arrays.fill(layers,Fighter.FULL);
        CampaignRules.end(this);
        if(round!=null)round.releaseField();
        ConquestLaunch.close(round);
        round=null;
        if(campaign.city())new City(campaign).remove(level);
        campaign.reset();reload=false;
        clearShots();
        troops.forEach(Entity::discard); bots.forEach(Entity::discard); bodies.forEach(Entity::discard);
        troops.clear(); bots.clear(); bodies.clear(); fired.clear(); enlisted.clear();
        observer=null; paused=false;
        shots=ticks=lostTroops=lostBots=lastOutcome=bursts=0;
    }
    String stats() {
        var ms=level.getServer().getAverageTickTimeNanos()/1_000_000.0;
        return String.format(Locale.ROOT,"%s   §bTroopers %d (-%d)   §6Droids %d (-%d)   §f%d shots · %ds · %.1f ms/tick",
                paused?"§ePAUSED":lastOutcome==1?"§bTROOPER WIN":lastOutcome==2?"§6DROID WIN":lastOutcome==3?"DRAW":"",reload?campaign.humans:troops.size(),lostTroops,reload?campaign.droids:bots.size(),lostBots,shots,ticks/20,ms)
                +(round!=null?" · "+round.status():campaign.active()?" · "+campaign.status():"");
    }
    private String scoreboard() {
        return String.format(Locale.ROOT,"§bTroopers %d   §7|   §6Droids %d   §7|   §f%ds",
                troops.size(),bots.size(),ticks/20);
    }
    static void tick(ServerLevel level) {
        var b = BY_LEVEL.get(level);
        if (b==null) return;
        b.bursts=0;
        if(b.round!=null && b.lastOutcome==0 && !b.round.loaded()){
            b.round.announce("Conquest ended because the field unloaded.");
            b.clear();return;
        }
        if(b.campaign.active() && !b.reload && b.lastOutcome==0 && !b.campaign.loaded(level)){
            b.pause(true);b.reload=true;
            b.troops.forEach(Entity::discard);b.bots.forEach(Entity::discard);b.bodies.forEach(Entity::discard);
            b.troops.clear();b.bots.clear();b.bodies.clear();
            b.campaign.announce(b,"Arena unloaded. Return and use /og resume.");
            return;
        }
        b.projectiles.removeIf(Entity::isRemoved);
        b.bodies.removeIf(Entity::isRemoved);
        b.troops.removeIf(u->!u.isAlive());
        b.bots.removeIf(u->!u.isAlive());
        if (b.paused || b.lastOutcome!=0 || b.round==null&&!b.campaign.active()&&b.troops.isEmpty()&&b.bots.isEmpty()&&b.shots==0) return;
        b.ticks++;
        boolean ended = b.round==null && !b.campaign.active() && ((b.lostTroops>0 && b.troops.isEmpty()) || (b.lostBots>0 && b.bots.isEmpty()));
        if (ended) {
            b.lastOutcome=b.bots.isEmpty() ? (b.troops.isEmpty()?3:1) : 2;
        }
        if(b.round!=null){
            b.lastOutcome=b.round.step();
            ended=b.lastOutcome!=0;
            if(ended)b.round.announce(b.stats()+(b.round.host==null?" · /og rematch":""));
        }
        if(b.campaign.active()){
            b.lastOutcome=b.campaign.step(b);
            ended=b.lastOutcome!=0;
            b.campaign.checkpoint(b);
            if(ended)b.campaign.announce(b,b.stats());
            else if(b.ticks%10==0){
                var hud=Component.literal(b.campaign.status()+"  §b"+b.troops.size()+" §7/ §6"+b.bots.size());
                for(var p:level.players()) if(p.distanceToSqr(b.campaign.center(1))<=128*128)
                    p.displayClientMessage(hud,true);
            }
        }
        if (ended) {
            CampaignRules.end(b);
            b.clearShots();
            b.enlisted.clear();
            b.troops.forEach(Fighter::halt);
            b.bots.forEach(Fighter::halt);
            if(b.round!=null && b.round.host!=null){
                b.troops.forEach(Entity::discard);b.bots.forEach(Entity::discard);b.bodies.forEach(Entity::discard);
                b.troops.clear();b.bots.clear();b.bodies.clear();b.fired.clear();
                b.round.queued=null;
                var host=level.getServer().getPlayerList().getPlayer(b.round.host);
                if(host!=null && host.level()==level)ConquestLaunch.show(b.round,host,false);
            }
        }
        if (!b.campaign.active() && b.observer != null && (ended || b.ticks%20==0)) {
            var p = level.getServer().getPlayerList().getPlayer(b.observer);
            if (p!=null && p.level()==level) p.displayClientMessage(Component.literal(ended?b.stats():b.scoreboard()),!ended);
        }
    }
}
