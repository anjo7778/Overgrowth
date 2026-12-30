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
    static final int TIME=20*600, SAFE=16, WAVE=80;
    static final int[][] GRID={{-42,0},{-22,-28},{-22,28},{0,0},{22,-28},{22,28},{42,0}};
    final Battle b;
    final BlockPos origin;
    final int size;
    final Vec3[] points=new Vec3[7];
    final int[] owners={1,1,1,0,2,2,2}, progress=new int[7];
    final int[][] counts=new int[2][7];
    final int[] tickets=new int[2];
    final Map<UUID,Role> roles=new HashMap<>(), next=new HashMap<>();
    final Set<UUID> waiting=new HashSet<>(), issued=new HashSet<>();
    final Map<UUID,Role> assignedLife=new HashMap<>();
    final Map<UUID,Integer> withdrawn=new HashMap<>();
    int serial, cursor;
    Conquest(Battle b,BlockPos center,int size){
        this.b=b;origin=center;this.size=size;
        Arrays.fill(tickets,Math.max(40,3*size));
        for(int i=0;i<7;i++)points[i]=Vec3.atBottomCenterOf(center.offset(GRID[i][0],0,GRID[i][1]));
    }
    boolean loaded(){
        return b.level.hasChunksAt(origin.offset(-54,0,-40),origin.offset(54,0,40));
    }
    static void start(Battle b,BlockPos origin,int size){
        if(b.campaign.active() || b.round!=null || b.ticks!=0 || !b.troops.isEmpty() || !b.bots.isEmpty())
            throw new IllegalStateException("Use /og clear before starting a round.");
        var r=new Conquest(b,origin,size);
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
        r.announce("Conquest · "+size+" per team · /sf join to replace one trooper. /sf points shows the map.");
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
    boolean active(ServerPlayer p){
        return roles.containsKey(p.getUUID()) && p.level()==b.level && p.isAlive()
            && !p.isCreative() && !p.isSpectator() && inside(p.position());
    }
    List<Fighter> side(int s){return s==0?b.troops:b.bots;}
    boolean safe(Vec3 at,int s){
        if(!floor(BlockPos.containing(at)))return false;
        var box=new AABB(at.x-.34,at.y,at.z-.34,at.x+.34,at.y+1.95,at.z+.34);
        if(!b.level.noCollision(box) || !b.level.getEntities((Entity)null,box,e->e instanceof LivingEntity && e.isAlive()).isEmpty())return false;
        for(var enemy:side(1-s))if(enemy.isAlive() && enemy.distanceToSqr(at)<SAFE*SAFE)return false;
        if(s==1)for(var p:b.level.players())if(active(p) && p.distanceToSqr(at)<SAFE*SAFE)return false;
        return true;
    }
    // Interleave points and walk a fixed permutation of the 11 x 11 spawn grid.
    Vec3 spawn(int s){return spawn(s,false);}
    Vec3 spawn(int s,boolean player){
        for(int n=0;n<7*121;n++){
            int k=cursor++%(7*121), i=k%7;
            if(owners[i]!=s+1 || counts[1-s][i]!=0 || progress[i]!=0)continue;
            int slot=(k/7*47)%121;
            Vec3 at=points[i].add((slot%11-5)*2,0,(slot/11-5)*2);
            if(player && (Math.abs(at.x-points[3].x)>36 || Math.abs(at.z-points[3].z)>34))continue;
            if(safe(at,s))return at;
        }
        return null;
    }
    int refill(int s,int limit){
        int need=Math.min(limit,size-side(s).size()-(s==0?roles.size()+waiting.size():0));
        int done=0;
        for(;done<need;done++){
            Vec3 pos=spawn(s);
            if(pos==null)break;
            b.deploy(List.of(new Battle.Slot(pos,s==1)),Direction.SOUTH);
            var f=side(s).getLast();
            f.role=Role.values()[serial++%3];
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
        for(int i=0;i<7;i++)if(Campaign.inside(pos,points[i])){counts[s][i]++;break;}
    }
    boolean contested(int i){return counts[0][i]>0 && counts[1][i]>0;}
    void capture(){
        for(int i=0;i<7;i++){
            if(contested(i))continue;
            int sign=Integer.compare(counts[0][i],counts[1][i]);
            if(sign==0)continue;
            int team=sign>0?1:2;
            if(owners[i]==team && progress[i]==0)continue;
            progress[i]+=sign;
            if(Math.abs(progress[i])>=Campaign.CAPTURE){
                owners[i]=team;progress[i]=0;
                announce((team==1?"Troopers":"Droids")+" took "+(char)('A'+i));
            }
        }
    }
    int lead(){
        int lead=0;
        for(int v:owners)lead+=v==1?1:v==2?-1:0;
        return lead;
    }
    void spend(int s,int n){tickets[s]=Math.max(0,tickets[s]-n);}
    int result(){
        if(tickets[0]==0 || tickets[1]==0 || b.ticks>=TIME){
            int diff=tickets[0]-tickets[1];
            if(diff==0 && b.ticks>=TIME)diff=lead();
            return diff==0?3:diff>0?1:2;
        }
        return 0;
    }
    int step(){
        if(b.ticks%20==0){
            for(var id:new HashSet<>(roles.keySet())){
                var p=b.level.getServer().getPlayerList().getPlayer(id);
                if(p==null || !active(p)){
                    roles.remove(id);b.enlisted.remove(id);
                    if(p!=null && p.level()==b.level)CampaignRules.leave(p,true);
                }
            }
            waiting.removeIf(id->b.level.getServer().getPlayerList().getPlayer(id)==null);
        }
        tally();capture();
        if(b.ticks%40==0){
            int diff=lead();
            if(diff!=0)spend(diff>0?1:0,Math.abs(diff));
        }
        int outcome=result();
        if(outcome!=0)return outcome;
        if(b.ticks%WAVE==0){
            try{
                refill(0,16);refill(1,16);
            }catch(IllegalArgumentException|IllegalStateException ex){
                b.pause(true);announce("Reinforcement failed. Check weapon packs and /og resume or clear.");
            }
        }
        if(b.ticks%40==0)assign();
        if(b.ticks%10==0)hud();
        return 0;
    }
    // Fill local guard posts before routing the remaining infantry toward the front.
    void assign(){
        for(int s=0;s<2;s++){
            var units=new ArrayList<>(side(s));
            int guards=Math.max(1,units.size()/14);
            for(int i=0;i<7;i++){
                if(owners[i]!=s+1)continue;
                int need=Math.min(guards*3,guards+counts[1-s][i]);
                for(int j=0;j<need && units.size()>1;j++){
                    Fighter closest=null;
                    double best=Double.MAX_VALUE;
                    for(var f:units){
                        double score=f.distanceToSqr(points[i])-(f.order==i?64:0);
                        if(score<best){best=score;closest=f;}
                    }
                    closest.order=i;units.remove(closest);
                }
            }
            int[] assigned=new int[7];
            for(var f:units){
                double best=Double.MAX_VALUE;
                int target=3;
                for(int i=0;i<7;i++){
                    if(owners[i]==s+1 && counts[1-s][i]==0 && Math.abs(lead())<7)continue;
                    double score=f.distanceToSqr(points[i])+assigned[i]*Math.max(90,2500/size)
                        -(owners[i]==0?500:0)-(f.order==i?480:0);
                    if(score<best){best=score;target=i;}
                }
                f.order=target;assigned[target]++;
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
    String status(){
        StringBuilder out=new StringBuilder("§b"+tickets[0]+"  ");
        for(int i=0;i<7;i++){
            out.append(owners[i]==1?"§b":owners[i]==2?"§6":"§f").append((char)('A'+i));
            if(contested(i))out.append("§c!");
            else if(progress[i]!=0)out.append(progress[i]>0?"§b":"§6").append(Math.abs(progress[i])*100/Campaign.CAPTURE).append('%');
            out.append(' ');
        }
        int left=Math.max(0,(TIME-b.ticks)/20);
        return out+" §6"+tickets[1]+" §f "+left/60+"m "+left%60+"s";
    }
    String map(){
        StringBuilder out=new StringBuilder(status());
        for(int i=0;i<7;i++)out.append("\n").append((char)('A'+i)).append("   ").append(BlockPos.containing(points[i]).toShortString());
        return out.toString();
    }
    void announce(String msg){
        for(var p:b.level.players())if(p.distanceToSqr(points[3])<128*128 || waiting.contains(p.getUUID()))
            p.displayClientMessage(Component.literal(msg),false);
    }
    void hud(){
        String label=status();
        for(var p:b.level.players()){
            if(p.distanceToSqr(points[3])>128*128)continue;
            int closest=0;
            for(int i=1;i<7;i++)if(p.distanceToSqr(points[i])<p.distanceToSqr(points[closest]))closest=i;
            p.displayClientMessage(Component.literal(label+"   §f"+(char)('A'+closest)+" "+Math.round(Math.sqrt(p.distanceToSqr(points[closest])))+"m"),true);
            for(int i=0;i<7;i++){
                var c=points[i];
                var dust=Campaign.COLORS[owners[i]];
                b.level.sendParticles(p,dust,true,c.x,c.y+3,c.z,18,.15,1.6,.15,0);
                if(p.distanceToSqr(c)>32*32)continue;
                for(int k=0;k<16;k++){
                    double a=Math.PI*k/8;
                    b.level.sendParticles(p,dust,true,c.x+Campaign.RADIUS*Math.cos(a),c.y+.2,c.z+Campaign.RADIUS*Math.sin(a),1,0,0,0,0);
                }
            }
        }
    }
    void leave(ServerPlayer p){
        var id=p.getUUID();
        if(roles.remove(id)!=null)withdrawn.put(id,b.ticks+WAVE);
        next.remove(id);waiting.remove(id);
        b.enlisted.remove(id);CampaignRules.leave(p,true);
    }
    String deploy(ServerPlayer p,Role role){
        var id=p.getUUID();
        if(b.lastOutcome!=0 || b.paused || p.level()!=b.level || !p.isAlive() || p.isCreative() || p.isSpectator())
            return "Deploy in Survival or Adventure during a running round.";
        if(roles.containsKey(id)){
            next.put(id,role);return "Next life: "+role;
        }
        boolean reserved=waiting.contains(id);
        if(!reserved && !inside(p.position()))return "Move onto the field to join.";
        int occupied=roles.size()+waiting.size();
        if(!reserved && occupied>=size)return "Team full.";
        tally();
        if(b.ticks<withdrawn.getOrDefault(id,0))return "Wait for the next wave before rejoining.";
        Vec3 pos=spawn(0,true);
        if(pos==null)return "No safe friendly spawn. Try /sf join again after a point clears.";
        if(!reserved && occupied+b.troops.size()>=size){
            var unit=b.troops.removeLast();
            unit.discard();
        }
        waiting.remove(id);
        assignedLife.putIfAbsent(id,role);
        roles.put(id,assignedLife.get(id));next.put(id,role);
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
        return "Deployed as "+roles.get(id)+". /sf class selects your next role. /sf points shows objectives.";
    }
    void lost(ServerPlayer p){
        var id=p.getUUID();
        if(roles.remove(id)==null)return;
        b.enlisted.remove(id);
        assignedLife.remove(id);waiting.add(id);
        spend(0,1);
    }
    static Conquest current(ServerPlayer p){
        var b=Battle.current(p.serverLevel());
        return b==null || b.lastOutcome!=0?null:b.round;
    }
    static Role role(Entity entity,Conquest round){
        if(entity instanceof Fighter f && f.battle==round.b)return f.role;
        if(entity instanceof ServerPlayer p && round.active(p))return round.roles.get(p.getUUID());
        return null;
    }
    static void install(){
        var bus=NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST,(LivingDeathEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p && current(p)!=null && current(p).inside(p.position()))current(p).lost(p);
        });
        bus.addListener((PlayerEvent.PlayerRespawnEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p && current(p)!=null && current(p).waiting.contains(p.getUUID())){
                var r=current(p);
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
