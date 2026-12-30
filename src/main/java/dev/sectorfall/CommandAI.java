package dev.sectorfall;

import java.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Integrated and dedicated server only. One commander per faction, one shared contact per squad. */
final class CommandAI {
    final Conquest r;
    final Commander[] teams={new Commander(),new Commander()};
    static final class Commander {
        final int[] losses=new int[SectorfallField.COUNT],threat=new int[SectorfallField.COUNT],
            priority=new int[SectorfallField.COUNT],allocation=new int[SectorfallField.COUNT];
        int updates,lowTicketPlans,lossPlans,threatPlans;
        boolean protect;
        void assess(Conquest r,int side){
            updates++;
            int own=r.rules.tickets(side),other=r.rules.tickets(1-side);
            boolean behind=own<other;
            protect=own*3<=r.settings.startingTickets() && !behind;
            if(own*3<=r.settings.startingTickets())lowTicketPlans++;
            boolean sawLoss=false,sawThreat=false;
            for(int i=0;i<priority.length;i++){
                int count=0;
                for(var f:r.side(1-side))if(f.isAlive() && f.distanceToSqr(r.points[i])<=196)count++;
                if(side==1)for(var p:r.b.level.players())if(r.active(p) && p.distanceToSqr(r.points[i])<=196)count++;
                int owner=r.rules.owner(i);
                threat[i]=count;
                // Redirect surplus attackers away from costly lanes. Reinforce threatened
                // holdings first, especially when defending a late ticket advantage.
                int risk=Math.min(6,losses[i]);
                if(owner==side+1){
                    priority[i]=count==0?0:count+Math.min(2,risk)+(protect?1:0);
                    sawThreat|=count>0;
                }else{
                    priority[i]=(owner==0?500:0)+(behind && owner!=0?240:0)
                            -(protect?120:65)*risk-Math.min(6,count)*(behind?18:40);
                }
                sawLoss|=risk>0;allocation[i]=0;
                if(updates%4==0)losses[i]=losses[i]*2/3;
            }
            if(sawLoss)lossPlans++;
            if(sawThreat)threatPlans++;
        }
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
    CommandAI(Conquest r){this.r=r;}
    void loss(int side,Vec3 position){
        int nearest=0;
        for(int i=1;i<r.points.length;i++)
            if(position.distanceToSqr(r.points[i])<position.distanceToSqr(r.points[nearest]))nearest=i;
        teams[side].losses[nearest]++;
    }
    void tick(boolean urgent){
        for(int side=0;side<2;side++){
            if(!urgent && r.b.ticks%20!=side*10)continue;
            var c=teams[side];c.assess(r,side);
            ConquestTactics.assignSide(r,side);
            var squads=new HashMap<Integer,Squad>();
            for(var f:r.side(side)){
                c.allocation[f.order]++;
                squads.computeIfAbsent(f.squad,Squad::new).add(f,r.points[f.order]);
            }
        }
    }
}
