package dev.sectorfall;

import java.util.*;
import static dev.sectorfall.ConquestTactics.Duty;

/** Only the four local members vote. No team pressure table, allocations or loss memory. */
final class LocalSquads {
    static final int[] groups=new int[2], guards=new int[2], advances=new int[2], contacts=new int[2],
        coverChecks=new int[2], returns=new int[2], entered=new int[2];
    static final Set<Fighter> away=Collections.newSetFromMap(new IdentityHashMap<>());
    static void tick(Conquest r,boolean urgent){
        if(!urgent && r.b.ticks%20!=0)return;
        for(int k=0;k<2;k++){
            int s=k^Parity.first;
            Parity.plan(r,s);
            var local=new LinkedHashMap<Integer,List<Fighter>>();
            for(var f:r.side(s))if(f.isAlive())
                local.computeIfAbsent(f.index/4,i->new ArrayList<>()).add(f);
            local.forEach((id,members)->choose(r,s,id,members));
        }
    }
    static void choose(Conquest r,int s,int id,List<Fighter> members){
        int point=-1;
        double best=Double.POSITIVE_INFINITY;
        for(int i=0;i<r.points.length;i++){
            var p=r.points[i];
            boolean own=r.rules.owner(i)==s+1;
            double score=0;
            boolean threat=false,holding=false;
            for(var f:members){
                score+=Math.sqrt(f.distanceToSqr(p));
                if(f.order==i && f.team!=null)score-=5;
                if(Campaign.inside(f.position(),p))holding=true;
                if(f.enemy!=null && f.enemy.isAlive() && f.distanceToSqr(f.enemy)<24*24 &&
                    f.enemy.distanceToSqr(p)<14*14 && f.hasLineOfSight(f.enemy))threat=true;
            }
            score/=members.size();
            if(own)score+=threat?-55:(id%6==0?0:120);
            else if(holding)score-=80;
            // Small, stable lane preferences break identical approaches without faction inputs.
            score+=Math.floorMod(17*id+7*i,13);
            if(score<best){best=score;point=i;}
        }
        boolean defend=r.rules.owner(point)==s+1;
        var team=new CommandAI.Squad(id+1);
        for(var f:members){
            f.direct(point,id+1,defend?Duty.GUARD:Duty.ADVANCE);
            team.add(f,r.points[point]);
        }
        if(Parity.live){
            groups[s]++;
            if(defend)guards[s]++;else advances[s]++;
        }
    }
    static int side(Fighter f){return f.droid()?1:0;}
    static void observe(Fighter f){
        if(!Parity.live)return;
        Parity.require(f.team!=null && f.team.members.contains(f) && f.team.members.size()<=4,"membership");
        int s=side(f);
        boolean inside=Campaign.inside(f.position(),f.battle.round.points[f.order]);
        if(f.cover.active())away.add(f);
        if(!f.cover.active() && away.remove(f) && inside)returns[s]++;
        if(inside && f.duty==Duty.ADVANCE)entered[s]++;
    }
    static void verify(Conquest r){
        for(int s=0;s<2;s++){
            var c=r.command.teams[s];
            Parity.require(c.updates==0 && Arrays.stream(c.losses).sum()==0 &&
                Arrays.stream(c.allocation).sum()==0 && Arrays.stream(c.priority).sum()==0,"commander activity");
            Parity.log("SQUAD_ONLY side="+s+" assessments="+c.updates+" groups="+groups[s]+" guards="+guards[s]+
                " advances="+advances[s]+" contactCalls="+contacts[s]+" coverCalls="+coverChecks[s]+
                " coverEndedInside="+returns[s]+" advancingInsideTicks="+entered[s]);
            Parity.require(groups[s]>0 && guards[s]>0 && advances[s]>0 && contacts[s]>0 && coverChecks[s]>0,"squad path");
        }
    }
}
