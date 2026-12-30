package dev.sectorfall;

import java.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Server orders for both infantry rosters. Scoring and ownership remain in ConquestRules. */
final class ConquestTactics {
    enum Duty { ADVANCE, GUARD, SUPPORT }
    private final Conquest r;
    private final int side;
    private final List<Fighter> free;
    private final int[] guards,assigned,pressure;
    private int squad;

    private ConquestTactics(Conquest r,int side){
        this.r=r;this.side=side;
        free=new ArrayList<>(r.side(side));
        guards=new int[r.points.length];assigned=new int[r.points.length];pressure=new int[r.points.length];
    }
    static void assign(Conquest r){
        for(int s=0;s<2;s++)new ConquestTactics(r,s).plan();
    }
    static void assignSide(Conquest r,int side){new ConquestTactics(r,side).plan();}
    private boolean own(int i){return r.rules.owner(i)==side+1;}
    private void order(Fighter f,int point,Duty duty){
        f.direct(point,squad,duty);
        assigned[point]++;
    }
    private Fighter nearest(int point,boolean inside){
        Fighter best=null;
        double low=Double.MAX_VALUE;
        for(var f:free){
            boolean here=Campaign.inside(f.position(),r.points[point]);
            if(inside && !here)continue;
            double cost=f.distanceToSqr(r.points[point])-(f.order==point?64:0);
            if(here && f.duty==Duty.GUARD && f.order==point)cost-=64;
            if(cost<low){low=cost;best=f;}
        }
        return best;
    }
    private void fill(int i,int count,Duty duty,boolean inside){
        for(int n=0;n<count;n++){
            var f=nearest(i,inside);
            if(f==null)break;
            if(n%4==0)squad++;
            free.remove(f);order(f,i,duty);
            if(duty==Duty.GUARD)guards[i]++;
        }
    }
    private void plan(){
        r.legacyPlans++;
        int held=0;
        for(int i=0;i<r.points.length;i++)if(own(i)){
            held++;
            if(r.command!=null){pressure[i]=r.command.teams[side].priority[i];continue;}
            for(var f:r.side(1-side))if(f.isAlive() && f.distanceToSqr(r.points[i])<=14*14)pressure[i]++;
            if(side==1)for(var p:r.b.level.players())if(r.active(p) && p.distanceToSqr(r.points[i])<=14*14)pressure[i]++;
        }
        int floor=Math.max(1,Math.min(r.settings.teamSize()/14,free.size()/Math.max(1,held)));
        // Reserve each donor's actual occupants before borrowing from any other sector.
        for(int i=0;i<guards.length;i++)if(own(i))fill(i,floor,Duty.GUARD,true);

        // Keep a fighter who has entered an unfinished ring there, even in a contest.
        for(int i=0;i<guards.length;i++)if(!own(i)){
            int n=0;
            for(var it=free.iterator();it.hasNext();){
                var f=it.next();
                if(!Campaign.inside(f.position(),r.points[i]))continue;
                if(n++%4==0)squad++;
                order(f,i,Duty.ADVANCE);it.remove();
            }
        }
        for(int i=0;i<guards.length;i++)if(own(i))fill(i,floor-guards[i],Duty.GUARD,false);

        // Give the most threatened point first call on the remaining mobile infantry.
        for(int n=0;n<pressure.length;n++){
            int worst=-1;
            for(int i=0;i<pressure.length;i++)if(pressure[i]>0 && (worst<0 || pressure[i]>pressure[worst]))worst=i;
            if(worst<0)break;
            fill(worst,Math.min(2*floor+2,pressure[worst]+1),Duty.SUPPORT,false);
            pressure[worst]=0;
        }
        int group=Math.min(4,Math.max(1,r.settings.teamSize()/12));
        while(!free.isEmpty()){
            var f=free.removeFirst();
            double best=Double.MAX_VALUE;int point=-1;
            for(int i=0;i<assigned.length;i++){
                if(own(i) && held<assigned.length)continue;
                double score=f.distanceToSqr(r.points[i])+assigned[i]*Math.max(90,2500/r.settings.teamSize())
                        -(r.command==null?(r.rules.owner(i)==0?500:0):r.command.teams[side].priority[i])-(f.squad>0 && f.order==i?640:0);
                if(score<best){best=score;point=i;}
            }
            squad++;
            Duty duty=own(point)?Duty.GUARD:Duty.ADVANCE;
            order(f,point,duty);
            for(int n=1;n<group && !free.isEmpty();n++){
                Fighter closest=null;
                double score=Double.MAX_VALUE;
                for(var other:free){
                    double cost=f.distanceToSqr(other)-(other.order==point?36:0);
                    if(cost<score){closest=other;score=cost;}
                }
                if(score>24*24)break;
                free.remove(closest);order(closest,point,duty);
            }
        }
    }

    // A distant kill never changes the destination. Close threats and recent attackers
    // can still be engaged on the move, even when they are outside the ring.
    static boolean relevant(Fighter f,LivingEntity target){
        double distance=f.distanceToSqr(target);
        if(distance<=18*18)return true;
        if(distance>52*52)return false;
        if(f.getLastHurtByMob()==target && f.tickCount-f.getLastHurtByMobTimestamp()<=40)return true;
        Vec3 point=f.battle.round.points[f.order];
        return distance<=32*32 && target.distanceToSqr(point)<=14*14;
    }
    static Vec3 destination(Fighter f,Vec3 point){
        double phi=f.getId()*2.399963;
        double radius=1+(f.getId()%6)*.52;
        Vec3 goal=point.add(Math.cos(phi)*radius,0,Math.sin(phi)*radius);
        Vec3 delta=goal.subtract(f.position());
        return delta.lengthSqr()>24*24?f.position().add(delta.normalize().scale(24)):goal;
    }
    static boolean wrongWay(Fighter f){
        var nav=f.getNavigation();
        var end=nav.getTargetPos();
        if(nav.isDone() || end==null)return false;
        Vec3 point=f.battle.round.points[f.order];
        double remaining=Vec3.atBottomCenterOf(end).distanceToSqr(point);
        return remaining>Campaign.RADIUS*Campaign.RADIUS && remaining>=f.distanceToSqr(point);
    }
}
