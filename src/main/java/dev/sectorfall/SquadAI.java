package dev.sectorfall;

import java.util.ArrayList;
import java.util.HashMap;
import static dev.sectorfall.ConquestTactics.Duty.*;
import net.minecraft.world.entity.LivingEntity;

/** Local contacts, small-team movement and fire. No ticket or casualty input. */
final class SquadAI {
    private SquadAI(){}
    static void tick(Conquest r,boolean urgent){
        if(r.b.ticks==0)r.tally();
        for(int side=0;side<2;side++){
            if(!urgent && r.b.ticks%20!=side*10)continue;
            decide(r,side);
        }
    }
    // Share only local ring observations. No other squad's destination or strategic score.
    private static void decide(Conquest r,int side){
        int owner=side+1;
        var roster=r.side(side);
        int[] contact=new int[r.points.length],here=new int[r.points.length];
        for(int i=0;i<r.points.length;i++)if(r.rules.owner(i)==owner){
            for(var f:r.side(1-side))if(f.isAlive() && f.distanceToSqr(r.points[i])<=196)contact[i]++;
            if(side==1)for(var p:r.b.level.players())if(r.active(p) && p.distanceToSqr(r.points[i])<=196)contact[i]++;
        }
        var groups=new ArrayList<Squad>();
        int minimum=Math.max(1,r.settings.teamSize()/14);
        for(var f:roster){
            int ring=-1,home=-1,nearby=-1;
            double closest=14*14,alarm=40*40;
            for(int i=0;i<r.points.length;i++){
                double distance=f.distanceToSqr(r.points[i]);
                if(Campaign.inside(f.position(),r.points[i]))ring=i;
                if(r.rules.owner(i)!=owner)continue;
                if(distance<closest){home=i;closest=distance;}
                if(contact[i]>0 && distance<alarm){nearby=i;alarm=distance;}
            }
            boolean own=ring>=0 && r.rules.owner(ring)==owner;
            int rank=own?here[ring]++:-1;
            int point=-1;
            var duty=ADVANCE;
            if(ring>=0 && !own){
                point=ring; // Finish an attack through a contest.
            }else if(own && (rank<minimum || contact[ring]>0 && rank<minimum+2)){
                point=ring;duty=GUARD;
            }else if(f.squad>0 && f.duty==SUPPORT && contact[f.order]>0){
                point=f.order;duty=SUPPORT;
            }else if(own && rank==minimum && nearby>=0 && nearby!=ring){
                // A single responder from this ring, never the last defender.
                point=nearby;duty=SUPPORT;
            }else if(!own && home>=0 && r.counts[side][home]==0 && (f.squad<0 || f.duty==GUARD)){
                point=home;duty=GUARD;
            }else if(f.squad>0 && f.duty==ADVANCE && r.rules.owner(f.order)!=owner){
                point=f.order;
            }
            if(point<0){
                double best=Double.MAX_VALUE;
                for(int i=0;i<r.points.length;i++){
                    if(r.rules.owner(i)==owner)continue;
                    var delta=r.points[i].subtract(f.position());
                    // Prefer the nearest open lane. Existing units commit until capture.
                    double score=delta.x*delta.x+2.6*delta.z*delta.z-(r.rules.owner(i)==0?1200:0);
                    if(score<best){best=score;point=i;}
                }
                if(point<0){point=ring>=0?ring:home>=0?home:f.order;duty=GUARD;}
            }
            Squad squad=null;
            for(int i=groups.size()-1;i>=0;i--){
                var candidate=groups.get(i);
                var leader=candidate.members.getFirst();
                if(candidate.members.size()<4 && leader.order==point && leader.duty==duty
                        && f.distanceToSqr(leader)<=12*12){squad=candidate;break;}
            }
            if(squad==null){squad=new Squad(groups.size()+1);groups.add(squad);}
            f.direct(point,squad.number,duty);
            squad.add(f,r.points[point]);
        }
        r.localUpdates[side]++;
    }
    static void form(Conquest r,int side){
        var squads=new HashMap<Integer,Squad>();
        for(var f:r.side(side))squads.computeIfAbsent(f.squad,Squad::new).add(f,r.points[f.order]);
    }
    static final class Squad {
        final int number;
        Fighter coverer;
        final ArrayList<Fighter> members=new ArrayList<>(4);
        LivingEntity focus;
        int expire;
        Squad(int n){number=n;}
        void add(Fighter f,Vec3 point){
            f.team=this;members.add(f);
            if(coverer==null || f.distanceToSqr(point)>coverer.distanceToSqr(point))coverer=f;
        }
        LivingEntity contact(Fighter f){
            // Never force a shared target past the individual's defense radius.
            var recent=f.getLastHurtByMob();
            if(recent!=null && f.tickCount-f.getLastHurtByMobTimestamp()<=40 && f.battle.isTarget(f,recent)
                && f.distanceToSqr(recent)<=18*18)return recent;
            if(focus!=null && f.battle.ticks<expire && f.battle.isTarget(f,focus)
                && f.distanceToSqr(focus)<=18*18 && f.hasLineOfSight(focus))return focus;
            var candidate=f.battle.nearest(f);
            if(candidate!=null){focus=candidate;expire=f.battle.ticks+6;}
            return candidate;
        }
        boolean covering(Fighter f,Vec3 point){
            if(members.size()<2 || coverer!=f || f.enemy==null || f.duty!=ConquestTactics.Duty.ADVANCE
                    || Campaign.inside(f.position(),point) || f.distanceToSqr(point)>26*26
                    || (f.battle.ticks+number*7)%48>=16 || !f.hasLineOfSight(f.enemy))return false;
            for(var mate:members)if(mate!=f && mate.isAlive() && mate.order==f.order
                    && !Campaign.inside(mate.position(),point))return true;
            return false;
        }
    }
}
