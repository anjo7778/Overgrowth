package dev.sectorfall;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** One transient round. The arena never writes blocks, spawn points or gamerules. */
final class Conquest {
    enum Role { ASSAULT, HEAVY, MARKSMAN }
    final Battle b;
    final BlockPos origin;
    final ConquestSettings settings;
    final ConquestRules rules;
    final Vec3[] points=new Vec3[SectorfallField.COUNT];
    final int[][] counts=new int[2][SectorfallField.COUNT];
    final Map<UUID,Role> next=new HashMap<>();
    final Set<UUID> issued=new HashSet<>();
    final Map<UUID,Role> assignedLife=new HashMap<>();
    final Map<UUID,Integer> withdrawn=new HashMap<>();
    int serial, cursor;
    // Only a fresh title-created round has a local host and a pending deploy choice.
    UUID host;
    // In-memory tickets only. A respawning player can temporarily leave the entire field.
    private static final TicketType<net.minecraft.world.level.ChunkPos> FIELD=
        TicketType.create("sectorfall_field",Comparator.comparingLong((net.minecraft.world.level.ChunkPos pos)->pos.toLong()));
    private final List<net.minecraft.world.level.ChunkPos> heldChunks=new ArrayList<>();
    void bindHost(ServerPlayer p){
        if(!p.server.isSingleplayer() || host!=null)throw new IllegalStateException("Expected a fresh integrated match");
        host=p.getUUID();
        var source=b.level.getChunkSource();
        for(int x=(origin.getX()-54)>>4;x<=((origin.getX()+54)>>4);x++)
            for(int z=(origin.getZ()-40)>>4;z<=((origin.getZ()+40)>>4);z++){
                var chunk=new net.minecraft.world.level.ChunkPos(x,z);
                source.addRegionTicket(FIELD,chunk,2,chunk);
                heldChunks.add(chunk);
            }
    }
    void releaseField(){
        for(var chunk:heldChunks)b.level.getChunkSource().removeRegionTicket(FIELD,chunk,2,chunk);
        heldChunks.clear();
    }
    int heldChunkCount(){return heldChunks.size();}
    Role queued;
    boolean local(ServerPlayer p){return p.getUUID().equals(host) && p.server.isSingleplayer();}
    private Conquest(Battle b,BlockPos center,ConquestRules rules){
        this.b=b;origin=center;this.settings=rules.settings();this.rules=rules;
        for(int i=0;i<SectorfallField.COUNT;i++){
            var point=rules.definition().points().get(i);
            points[i]=Vec3.atBottomCenterOf(center.offset(point.x(),0,point.z()));
        }
    }
    boolean loaded(){
        return b.level.hasChunksAt(origin.offset(-54,0,-40),origin.offset(54,0,40));
    }
    static void start(Battle b,BlockPos origin,int size){
        start(b,origin,ConquestSettings.standard(size));
    }
    static void start(Battle b,BlockPos origin,ConquestSettings settings){
        start(b,origin,SectorfallField.newRound(settings));
    }
    static void start(Battle b,BlockPos origin,ConquestRules rules){
        if(rules.definition()!=SectorfallField.MAP && rules.definition()!=SectorfallField.OPENING)throw new IllegalArgumentException("Unexpected field");
        int size=rules.settings().teamSize();
        if(b.campaign.active() || b.round!=null || b.ticks!=0 || !b.troops.isEmpty() || !b.bots.isEmpty())
            throw new IllegalStateException("Use /og clear before starting a round.");
        var r=new Conquest(b,origin,rules);
        if(!r.loaded())throw new IllegalArgumentException("Load the whole field first. Stand near the center.");
        for(var p:r.points)if(!r.floor(BlockPos.containing(p)))
            throw new IllegalArgumentException("Use clear, level ground at "+BlockPos.containing(p).toShortString());
        b.round=r;
        try{
            for(int side=0;side<2;side++)
                if(r.refill(side,size)!=size)throw new IllegalStateException("Insufficient safe spawn space. Clear the field.");
            r.assign();
        }catch(RuntimeException e){b.clear();throw e;}
        b.paused=false;
        b.enlisted.clear();
        if(rules.definition()==SectorfallField.OPENING)
            r.announce("Conquest · "+size+" per team · Push out from A. Capture B and C on the flanks or advance to D.");
        else r.announce("Conquest · "+size+" per team · /sf join to replace one trooper. /sf points shows the map.");
    }
    boolean floor(BlockPos p){
        var level=b.level;
        return level.hasChunkAt(p) && level.getWorldBorder().isWithinBounds(p)
            && !level.isOutsideBuildHeight(p.above()) && level.isEmptyBlock(p) && level.isEmptyBlock(p.above())
            && level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP)
            && !level.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
            && !level.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.CAMPFIRE)
            && !level.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE);
    }
    boolean inside(Vec3 p){
        return Math.abs(p.y-points[3].y)<=32 && p.distanceToSqr(points[3])<=70*70;
    }
    Role currentRole(UUID id){
        var role=rules.activeRole(id);
        return role==null?null:Role.valueOf(role);
    }
    boolean active(ServerPlayer p){
        return rules.activeRole(p.getUUID())!=null && p.level()==b.level && p.isAlive()
            && !p.isCreative() && !p.isSpectator() && inside(p.position());
    }
    List<Fighter> side(int s){return s==0?b.troops:b.bots;}
    boolean safe(Vec3 at,int s){
        if(!floor(BlockPos.containing(at)))return false;
        var box=new AABB(at.x-.34,at.y,at.z-.34,at.x+.34,at.y+1.95,at.z+.34);
        if(!b.level.noCollision(box) || !b.level.getEntities((Entity)null,box,e->e instanceof LivingEntity && e.isAlive()).isEmpty())return false;
        for(var enemy:side(1-s))if(enemy.isAlive() && enemy.distanceToSqr(at)<settings.clearanceSquared())return false;
        if(s==1)for(var p:b.level.players())if(active(p) && p.distanceToSqr(at)<settings.clearanceSquared())return false;
        return true;
    }
    // Interleave points and walk a fixed permutation of the 11 x 11 spawn grid.
    Vec3 spawn(int s){return spawn(s,false);}
    Vec3 spawn(int s,boolean player){
        for(int n=0;n<SectorfallField.COUNT*121;n++){
            int k=cursor++%(SectorfallField.COUNT*121), i=k%SectorfallField.COUNT;
            if(!rules.canDeploy(s,i,counts[1-s][i]))continue;
            int slot=(k/SectorfallField.COUNT*47)%121;
            Vec3 at=points[i].add((slot%11-5)*2,0,(slot/11-5)*2);
            if(player && (Math.abs(at.x-points[3].x)>36 || Math.abs(at.z-points[3].z)>34))continue;
            if(safe(at,s))return at;
        }
        return null;
    }
    int refill(int s,int limit){
        int need=Math.min(limit,rules.botOpenings(s,side(s).size()));
        int done=0;
        for(;done<need;done++){
            Vec3 pos=spawn(s);
            if(pos==null)break;
            b.deploy(List.of(new Battle.Slot(pos,s==1)),Direction.SOUTH);
            var f=side(s).getLast();
            f.role=Role.valueOf(rules.definition().team(s).botRole(serial++));
        }
        return done;
    }
    void tally(){
        for(int s=0;s<2;s++){
            Arrays.fill(counts[s],0);
            for(var f:side(s))if(f.isAlive())count(f.position(),s);
        }
        for(var p:b.level.players())if(active(p))count(p.position(),0);
    }
    void count(Vec3 pos,int s){
        for(int i=0;i<SectorfallField.COUNT;i++)if(Campaign.inside(pos,points[i])){counts[s][i]++;break;}
    }
    boolean contested(int i){return ConquestRules.contested(counts[0][i],counts[1][i]);}
    int step(){
        if(b.ticks%20==0){
            for(var id:rules.participants()){
                var p=b.level.getServer().getPlayerList().getPlayer(id);
                if(p==null || !rules.waiting(id) && !active(p)){
                    rules.release(id);b.enlisted.remove(id);
                    if(p!=null && p.level()==b.level)CampaignRules.leave(p,true);
                }
            }
        }
        tally();
        int changed=rules.advance(b.ticks,counts[0],counts[1]);
        for(int i=0;i<SectorfallField.COUNT;i++)if((changed & (1<<i))!=0)
            announce((rules.owner(i)==1?"Troopers":"Droids")+" took "+(char)('A'+i));
        if(rules.outcome()!=0)return rules.outcome();
        if(b.ticks%settings.waveTicks()==0){
            try{
                refill(0,settings.waveLimit());refill(1,settings.waveLimit());
            }catch(IllegalArgumentException|IllegalStateException ex){
                b.pause(true);announce("Reinforcement failed. Check weapon packs and /og resume or clear.");
            }
        }
        if(b.ticks%40==0)assign();
        if(queued!=null && b.ticks%20==0)ConquestLaunch.retry(this);
        if(b.ticks%10==0)ConquestDisplay.hud(this);
        return 0;
    }
    // Fill local guard posts before routing the remaining infantry toward the front.
    void assign(){
        boolean sweep=Math.abs(rules.lead())==SectorfallField.COUNT;
        for(int s=0;s<2;s++){
            var units=new ArrayList<>(side(s));
            int guards=Math.max(1,units.size()/14);
            int squad=0;
            for(int i=0;i<SectorfallField.COUNT;i++){
                if(rules.owner(i)!=s+1)continue;
                int need=Math.min(guards*3,guards+counts[1-s][i]);
                for(int j=0;j<need && units.size()>1;j++){
                    Fighter closest=null;
                    double best=Double.MAX_VALUE;
                    for(var f:units){
                        double score=f.distanceToSqr(points[i])-(f.order==i?64:0);
                        if(score<best){best=score;closest=f;}
                    }
                    if(j%4==0)squad++;
                    closest.order=i;closest.squad=squad;units.remove(closest);
                }
            }
            int[] assigned=new int[SectorfallField.COUNT];
            // Assign nearby attackers together. Use smaller groups when teams are small.
            int group=Math.min(4,Math.max(1,settings.teamSize()/12));
            while(!units.isEmpty()){
                var f=units.removeFirst();
                double best=Double.MAX_VALUE;
                int target=3;
                for(int i=0;i<SectorfallField.COUNT;i++){
                    if(rules.owner(i)==s+1 && counts[1-s][i]==0 && !sweep)continue;
                    double score=f.distanceToSqr(points[i])+assigned[i]*Math.max(90,2500/settings.teamSize())
                        -(rules.owner(i)==0?500:0)-(f.order==i?480:0);
                    if(score<best){best=score;target=i;}
                }
                f.order=target;f.squad=++squad;assigned[target]++;
                for(int n=1;n<group && !units.isEmpty();n++){
                    Fighter closest=null;
                    double distance=Double.MAX_VALUE;
                    for(var other:units){
                        double value=f.distanceToSqr(other)-(other.order==target?36:0);
                        if(value<distance){closest=other;distance=value;}
                    }
                    if(distance>24*24)break;
                    closest.order=target;closest.squad=squad;assigned[target]++;
                    units.remove(closest);
                }
            }
        }
    }
    Vec3 destination(Fighter f){
        double phi=f.getId()*2.399963;
        double radius=1+(f.getId()%6)*.68;
        var target=points[f.order].add(Math.cos(phi)*radius,0,Math.sin(phi)*radius);
        var delta=target.subtract(f.position());
        return delta.lengthSqr()>24*24?f.position().add(delta.normalize().scale(24)):target;
    }
    String status(){return ConquestDisplay.status(this);}
    String map(){return ConquestDisplay.map(this);}
    void announce(String msg){ConquestDisplay.announce(this,msg);}
    void leave(ServerPlayer p){
        var id=p.getUUID();
        if(local(p)){queued=null;ConquestLaunch.close(this);}
        if(rules.activeRole(id)!=null)withdrawn.put(id,b.ticks+settings.waveTicks());
        next.remove(id);rules.release(id);
        b.enlisted.remove(id);CampaignRules.leave(p,true);
    }
    String deploy(ServerPlayer p,Role role){
        var id=p.getUUID();
        if(b.lastOutcome!=0 || b.paused || p.level()!=b.level || !p.isAlive() || p.isCreative() || p.isSpectator())
            return "Deploy in Survival or Adventure during a running round.";
        if(rules.activeRole(id)!=null){
            next.put(id,role);return "Next life: "+role;
        }
        boolean reserved=rules.waiting(id);
        if(!reserved && !inside(p.position()))return "Move onto the field to join.";
        int occupied=rules.playerCount(0);
        if(!reserved && occupied>=settings.teamSize())return "Team full.";
        tally();
        if(b.ticks<withdrawn.getOrDefault(id,0))return "Wait for the next wave before rejoining.";
        Vec3 pos=spawn(0,true);
        if(pos==null)return "No safe friendly spawn. Try /sf join again after a point clears.";
        var selected=assignedLife.getOrDefault(id,role);
        if(!rules.claim(id,0,selected.name()))return "No role slot available.";
        if(!reserved && occupied+b.troops.size()>=settings.teamSize()){
            var unit=b.troops.removeLast();
            unit.discard();
        }
        assignedLife.putIfAbsent(id,role);
        next.put(id,role);
        b.enlisted.add(id);
        p.teleportTo(b.level,pos.x,pos.y,pos.z,-90,0);
        if(issued.add(id)){
            boolean armed=false;
            for(int i=0;i<p.getInventory().getContainerSize();i++)
                if(com.tacz.guns.api.item.IGun.getIGunOrNull(p.getInventory().getItem(i))!=null){armed=true;break;}
            if(!armed){
                var gun=Armory.issue(p.registryAccess(),false);
                var ammo=Armory.ammo(gun,48);
                if(!p.addItem(gun))p.drop(gun,false);
                if(!p.addItem(ammo))p.drop(ammo,false);
            }
        }
        if(local(p)){
            queued=null;ConquestLaunch.close(this);
            return "Deployed as "+currentRole(id)+". Hold the marked sectors to drain enemy tickets.";
        }
        return "Deployed as "+currentRole(id)+". /sf class selects your next role. /sf points shows objectives.";
    }
    void lost(ServerPlayer p){
        var id=p.getUUID();
        if(!rules.playerLost(id))return;
        b.enlisted.remove(id);
        assignedLife.remove(id);
    }
    static Conquest current(ServerPlayer p){
        var b=Battle.current(p.serverLevel());
        return b==null || b.lastOutcome!=0?null:b.round;
    }
    static Role role(Entity entity,Conquest round){
        if(entity instanceof Fighter f && f.battle==round.b)return f.role;
        if(entity instanceof ServerPlayer p && round.active(p))return round.currentRole(p.getUUID());
        return null;
    }
    static void install(){
        var bus=NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST,(LivingDeathEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p && current(p)!=null && current(p).inside(p.position()))current(p).lost(p);
        });
        bus.addListener((PlayerEvent.PlayerRespawnEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p && current(p)!=null && current(p).rules.waiting(p.getUUID())){
                var r=current(p);
                if(r.local(p)){ConquestLaunch.show(r,p,false);return;}
                p.sendSystemMessage(Component.literal("Redeploy with /sf class assault, heavy or marksman. /sf join keeps "+r.next.get(p.getUUID())+"."));
            }
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p){
                var previous=p.server.getLevel(e.getFrom());
                var match=previous==null?null:Battle.current(previous);
                if(match!=null && match.round!=null)match.round.leave(p);
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p && current(p)!=null)current(p).leave(p);
        });
        bus.addListener((LivingIncomingDamageEvent e)->{
            if(!(e.getEntity().level() instanceof ServerLevel sl))return;
            var b=Battle.current(sl);
            if(b==null || b.round==null || b.lastOutcome!=0)return;
            var from=e.getSource().getEntity();
            var to=e.getEntity();
            var attack=role(from,b.round);
            var defense=role(to,b.round);
            if(from instanceof ServerPlayer && attack==null && defense!=null && to instanceof Fighter){e.setCanceled(true);return;}
            if(attack==null || defense==null)return;
            if(b.paused){e.setCanceled(true);return;}
            if((from instanceof Fighter f && f.droid())==(to instanceof Fighter other && other.droid())){
                e.setCanceled(true);return;
            }
            float factor=defense==Role.HEAVY?.75f:1;
            if(attack==Role.ASSAULT)factor*=1.15f;
            if(attack==Role.MARKSMAN && from.distanceToSqr(to)>=24*24)factor*=1.4f;
            e.setAmount(e.getAmount()*factor);
        });
    }
}
