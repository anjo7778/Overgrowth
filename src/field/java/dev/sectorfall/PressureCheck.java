package dev.sectorfall;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import static dev.sectorfall.FieldTest.*;
import static dev.sectorfall.ConquestTactics.Duty.*;

/** Mirrored interventions after the ordinary match. Never ship these fixtures in the mod. */
final class PressureCheck {
    enum Case { NEUTRAL, HOSTILE, HOLD, REINFORCE, RETURN }
    static int index;
    static final List<String> failures=new ArrayList<>();
    static PressureCheck test;
    static boolean tick(ServerPlayer p,Battle b){
        if(test==null){
            if(index==10){
                log(failures.isEmpty()?"PASS mirrored orders and observed behavior 10/10":"AI failed cases "+failures);
                return true;
            }
            test=new PressureCheck(index++);
            try{test.start(p,b);}
            catch(RuntimeException e){
                log("AI FAIL "+test.name()+" setup "+e);
                failures.add(test.name());b.clear();test=null;
            }
            return false;
        }
        if(test.sample(b)){
            boolean pass=test.result() && b.round.localOnly();
            if(!pass)failures.add(test.name());
            b.clear();
            test=null;
        }
        return false;
    }
    final int side,home,north,south,objective;
    final Case task;
    final List<Fighter> donors=new ArrayList<>(),sent=new ArrayList<>();
    final Set<Fighter> arrived=new HashSet<>();
    final Map<Fighter,Integer> source=new IdentityHashMap<>();
    final Set<Fighter> returnedFire=new HashSet<>();
    Fighter subject,threat;
    Vec3 point;
    int t,ordered,inside,entry=-1,firstShot=-1,firstHit=-1,firstCapture=-1,retained,contested;
    int minNorth=100,minSouth=100,minHome=100,breakTick=-1,firstArrival=-1,defenseTick=-1;
    boolean continuous=true,seeded,enemyFired,defended,contact;
    double startDistance,lastDistance,beforePath,breakDistance,firstDist;
    int minOrder=999,startingOwner;
    float restoredHealth;
    PressureCheck(int i){
        task=Case.values()[i/2];side=i%2;
        home=side==0?0:6;north=side==0?1:4;south=side==0?2:5;
        objective=switch(task){case NEUTRAL->3;case HOSTILE->side==0?4:1;default->home;};
    }
    String name(){return (side==0?"troopers":"droids")+" "+task;}
    boolean push(){return task==Case.NEUTRAL || task==Case.HOSTILE;}
    static void trim(List<Fighter> side,int size){
        while(side.size()>size)side.removeLast().discard();
    }
    static void place(Fighter f,Vec3 position){
        f.getNavigation().stop();
        f.teleportTo(position.x,position.y,position.z);
        f.setDeltaMovement(Vec3.ZERO);
        check(f.battle.round.floor(BlockPos.containing(position)),"fixture needs solid ground");
        f.setOnGround(true);
        f.squad=-1;
        // Keep both participants observable under real hit reactions for the measurement.
        f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        f.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        f.setHealth(1000);
    }
    static double range(Fighter f,Vec3 p){return Math.sqrt(f.distanceToSqr(p));}
    void start(ServerPlayer p,Battle b){
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(b.level,.5,-40,.5,0,20);
        boolean relief=task==Case.REINFORCE;
        // Normal seven-point command layout. No replacement wave during an observation.
        Conquest.start(b,new BlockPos(0,-60,0),SectorfallField.newRound(new ConquestSettings(relief?28:8,200,60,40,800,8,16,1200)),Conquest.Brain.SQUADS);
        check(b.round.localOnly(),"wrong drill AI");
        var r=b.round;point=r.points[objective];startingOwner=r.rules.owner(objective);
        int sign=side==0?1:-1;
        var team=r.side(side);var other=r.side(1-side);
        trim(team,relief?10:push()?4:3);trim(other,1);
        subject=team.getFirst();threat=other.getFirst();
        if(relief){
            for(int k=0;k<2;k++)place(team.get(k),point.add(0,0,k*3-1.5));
            for(int k=2;k<10;k++){
                int i=k<6?north:south;
                var f=team.get(k);
                place(f,r.points[i].add(((k%2)*3-1.5)*sign,0,(k/2%2)*3-1.5));
                donors.add(f);source.put(f,i);
            }
        }else{
            place(team.get(1),r.points[north]);place(team.get(2),r.points[south]);
            if(push())place(team.get(3),r.points[home]);
            place(subject,point.add(0,0,push()?-25:task==Case.RETURN?12:0));
        }
        // The shooter cannot advance, but uses normal sight, targeting, cooldown and TaCZ.
        threat.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        place(threat,switch(task){
            case NEUTRAL,HOSTILE -> point.add(sign*8,0,-12);
            case HOLD -> point.add(sign*4,0,0);
            case REINFORCE -> point.add(sign*9,0,0);
            case RETURN -> point.add(0,0,37);
        });
        r.tally();r.assign();
        startDistance=range(subject,point);
        if(relief){
            for(var f:donors)if(f.duty==SUPPORT && f.order==objective)sent.add(f);
            firstDist=sent.stream().mapToDouble(f->range(f,point)).min().orElse(0);
        }
        if(task==Case.RETURN){
            // Force a stale outbound route and lock, never the return path or position.
            subject.enemy=threat;
            var nav=subject.getNavigation();
            boolean route=nav.moveTo(threat.getX(),threat.getY(),threat.getZ(),1.1);
            log("AI seeded "+name()+" started="+route+" done="+nav.isDone()+" target="+nav.getTargetPos()+" grounded="+subject.onGround());
            seeded=route && !nav.isDone()
                && nav.getTargetPos()!=null && ConquestTactics.wrongWay(subject);
            beforePath=seeded?Math.sqrt(Vec3.atBottomCenterOf(nav.getTargetPos()).distanceToSqr(point)):0;
        }
        log(String.format(Locale.ROOT,"AI start %s point=%d owner=%d order=%d duty=%s range=%.1f dispatched=%d nearestDonor=%.1f outbound=%.1f",
            name(),objective,startingOwner,subject.order,subject.duty,startDistance,sent.size(),firstDist,beforePath));
    }
    boolean sample(Battle b){
        t++;
        var r=b.round;
        if(r==null || b.lastOutcome!=0 || !subject.isAlive() || !threat.isAlive()){continuous=false;return true;}
        boolean in=Campaign.inside(subject.position(),point);
        lastDistance=range(subject,point);
        if(subject.order==objective)ordered++;
        if(in){inside++;if(entry<0)entry=t;}
        if(r.contested(objective))contested++;
        if(b.fired.contains(threat.getId()) && firstShot<0)firstShot=t;
        if(subject.getHealth()<1000 && firstHit<0)firstHit=t;
        if(firstShot>0)enemyFired=true;
        if(b.fired.contains(subject.getId()) && defenseTick<0)defenseTick=t;
        if(threat.getHealth()<1000)contact=true;
        // Four defenders can kill even the high-health stimulus during a long approach.
        // Keep that shooter alive only for this intervention and count the restored HP.
        if(task==Case.REINFORCE && threat.getHealth()<500){
            restoredHealth+=1000-threat.getHealth();
            threat.setHealth(1000);
        }
        defended=contact && defenseTick>0;
        if(push()){
            if(firstCapture<0 && r.rules.owner(objective)==side+1)firstCapture=t;
            if(entry>0 && firstCapture<0 && (!in || subject.order!=objective))continuous=false;
            if(t%50==0 && firstCapture<0)log("AI position "+name()+" tick="+t+" distance="+lastDistance+" navDone="+subject.getNavigation().isDone());
            if(firstCapture>0 && in)retained++;
            if(firstCapture>0 && t>=firstCapture+20)return true;
        }else if(task==Case.HOLD){
            if(!in || r.rules.owner(home)!=side+1 || subject.duty!=GUARD)continuous=false;
        }else if(task==Case.REINFORCE){
            int a=0,c=0,h=0,following=0;
            for(var f:donors){
                int i=source.get(f);
                if(f.isAlive() && f.duty==GUARD && f.order==i && Campaign.inside(f.position(),r.points[i])){
                    if(i==north)a++;else c++;
                }
            }
            for(var f:r.side(side))if(f.isAlive() && Campaign.inside(f.position(),point))h++;
            for(var f:sent){
                if(f.order==home && f.isAlive()){
                    following++;
                    if(Campaign.inside(f.position(),point)){
                        arrived.add(f);if(firstArrival<0)firstArrival=t;
                        if(b.fired.contains(f.getId()))returnedFire.add(f);
                    }
                }
            }
            minNorth=Math.min(a,minNorth);minSouth=Math.min(c,minSouth);
            minHome=Math.min(h,minHome);minOrder=Math.min(minOrder,following);
            if(t>=180 && arrived.size()==sent.size() && firstArrival>0 && t>=firstArrival+30)return true;
        }else{
            if(breakTick<0 && subject.enemy!=threat && !ConquestTactics.wrongWay(subject)){
                breakTick=t;breakDistance=lastDistance;
            }
            if(t==110){
                // After the return, challenge the same defender with a nearby live shooter.
                threat.teleportTo(point.x+(side==0?9:-9),point.y,point.z);
            }
            if(entry>0 && !in)continuous=false;
        }
        return t>=switch(task){case HOLD->130;case RETURN->210;default->300;};
    }
    boolean result(){
        boolean ok=continuous && ordered==t && enemyFired;
        ok&=switch(task){
            case NEUTRAL,HOSTILE -> startingOwner==(task==Case.NEUTRAL?0:2-side)
                    && startDistance>20 && firstShot<entry && firstHit>0 && entry>0 && firstCapture>=entry+59 && retained>=20;
            case HOLD -> contested>=110 && inside==t && firstHit>0 && defended;
            case REINFORCE -> firstDist>20 && sent.size()>=2 && minOrder==sent.size() && arrived.size()==sent.size()
                    && minNorth>=2 && minSouth>=2 && minHome>=2 && firstArrival>0;
            case RETURN -> seeded && beforePath>startDistance && breakTick>=1 && breakTick<=5 && breakDistance<=startDistance+1
                    && entry>breakTick && entry<110 && firstShot>110 && firstHit>110 && defenseTick>110 && defended && inside>=100;
        };
        log(String.format(Locale.ROOT,"AI %s %s orderTicks=%d/%d entry=%d inRing=%d endRange=%.2f shotIn=%d hitIn=%d shotBack=%d enemyDamage=%.1f",
            ok?"PASS":"FAIL",name(),ordered,t,entry,inside,lastDistance,firstShot,firstHit,defenseTick,1000+restoredHealth-threat.getHealth())
            +switch(task){
                case NEUTRAL,HOSTILE->" capture="+firstCapture+" retained="+retained;
                case HOLD->" contested="+contested;
                case REINFORCE->" sent="+sent.size()+" arrived="+arrived.size()+" arrival="+firstArrival+" minOrdered="+minOrder
                    +" donorMin="+minNorth+"/"+minSouth+" homeMin="+minHome+" reinforcementsFired="+returnedFire.size()+" shooterRestoredHP="+restoredHealth;
                case RETURN->" break="+breakTick+" outbound="+beforePath+" distanceAtBreak="+breakDistance+" closeChallenge=110";
            });
        return ok;
    }
}
