package dev.sectorfall;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static dev.sectorfall.FieldTest.*;
import static dev.sectorfall.PressureCheck.place;
import static dev.sectorfall.PressureCheck.trim;

/** Six mirrored drills on an empty, temporary flat world. */
final class DutyCheck {
    static int index,time;
    static Fighter guard,mover,shooter;
    static Vec3 goal;
    static BlockPos wall;
    static int shielded,afterPeek,protectedTicks,coverTicks,advancing;
    static double approach;
    static float peekHealth;
    static boolean exposed,entered,actualHit;
    static void start(Battle b,int side,int job){
        int dir=side==0?1:-1,home=side==0?0:6;
        Conquest.start(b,new BlockPos(0,-60,0),SectorfallField.newRound(
            new ConquestSettings(28,200,60,40,800,8,16,1200)),Conquest.Brain.SQUADS);
        var r=b.round;
        check(r.localOnly(),"commander leaked into squad duty");
        var us=r.side(side);var them=r.side(1-side);
        trim(them,1);trim(us,job==0?14:job==1?8:3);
        guard=us.getFirst();shooter=them.getFirst();
        shooter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        shielded=afterPeek=protectedTicks=coverTicks=advancing=0;
        approach=0;exposed=entered=actualHit=false;
        goal=r.points[job==1?3:home];
        if(job==0){
            place(shooter,goal.add(11*dir,0,0));
            for(int i=0;i<14;i++){
                int point=i<2?home:i<8?(side==0?1:4):(side==0?2:5);
                place(us.get(i),r.points[point].add(i%3-1,0,(i%2)*3-1.5));
            }
            r.tally();r.assign();
            long help=us.stream().filter(u->u.order==home && u.duty==ConquestTactics.Duty.SUPPORT).count();
            for(int i=0;i<160;i++)r.rules.casualty(side);
            for(int i=0;i<180;i++)r.rules.casualty(1-side);
            r.assign();
            long same=us.stream().filter(u->u.order==home && u.duty==ConquestTactics.Duty.SUPPORT).count();
            place(shooter,r.points[3]);
            r.tally();r.assign();
            long released=us.stream().filter(u->u.order==home && u.duty==ConquestTactics.Duty.SUPPORT).count();
            verdict("LOCAL",side,help>=2 && same==help && released==0 && r.localOnly(),
                    "support="+help+"/"+same+"/"+released+" tickets=40/20 globalPlans="+r.legacyPlans);
        }else if(job==1){
            mover=us.get(1);
            for(int i=2;i<8;i++)place(us.get(i),r.points[side==0?i/2-1:7-i/2].add(0,0,i%2==0?-1:1));
            place(guard,goal.add(-dir*1.7,0,-24));
            place(mover,goal.add(dir*1.7,0,-22));
            place(shooter,goal.add(9*dir,0,-12));
            r.tally();r.assign();
            check(guard.team==mover.team && guard.team.coverer==guard,"paired advance setup");
        }else{
            place(us.get(1),r.points[side==0?1:4]);place(us.get(2),r.points[side==0?2:5]);
            place(guard,goal.add(0,0,4.5));
            place(shooter,goal.add(11*dir,0,0));
            wall=BlockPos.containing(goal.add(dir*2,0,0));
            check(b.level.isEmptyBlock(wall) && b.level.isEmptyBlock(wall.above()),"nonempty wall site");
            b.level.setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());
            b.level.setBlockAndUpdate(wall.above(),Blocks.STONE.defaultBlockState());
            r.tally();r.assign();
            guard.enemy=shooter;
            // Mirror the same movement and aim noise across factions.
            guard.getRandom().setSeed(711L);guard.deploymentTimers();
            shooter.getRandom().setSeed(712L);shooter.deploymentTimers();
            exposed=guard.hasLineOfSight(shooter);
        }
    }
    static void verdict(String job,int side,boolean ok,String data){
        String name=(side==0?"troopers ":"droids ")+job;
        log("DUTY "+(ok?"PASS ":"FAIL ")+name+" "+data);
        if(!ok)PressureCheck.failures.add(name);
    }
    static boolean tick(Battle b){
        if(index==6)return true;
        int side=index%2,job=index/2;
        if(time++==0){
            start(b,side,job);
            if(job!=0)return false;
        }else if(job==1){
            if(guard.covering && guard.team==mover.team){
                coverTicks++;
                double dist=Math.sqrt(mover.distanceToSqr(goal));
                if(coverTicks==1)approach=dist;
                if(dist<approach-1)advancing++;
            }
            if(mover.covering && mover.team==guard.team)coverTicks++;
            if(Campaign.inside(mover.position(),goal))entered=true;
            if(time<260 && b.round.rules.owner(3)!=side+1)return false;
            int fired=mover.coveringShots+guard.coveringShots;
            verdict("OVERWATCH",side,coverTicks>0 && advancing>0 && fired>0 && entered
                && b.round.rules.owner(3)==side+1 && shooter.getHealth()<1000,
                "bracedTicks="+coverTicks+" advanceSamples="+advancing+" coveringShots="+fired+" capture="+(time-1)
                +" enemyDamage="+(1000-shooter.getHealth()));
        }else{
            if(guard.cover.active() && !guard.hasLineOfSight(shooter) && Campaign.inside(guard.position(),goal)){
                if(shielded==0)shielded=time;
                protectedTicks++;
            }
            if(shielded>0 && guard.hasLineOfSight(shooter) && guard.cover.peeking(b.ticks)){
                if(afterPeek==0){afterPeek=time;peekHealth=shooter.getHealth();}
            }
            if(afterPeek>0 && shooter.getHealth()<peekHealth-1 && shooter.getLastHurtByMob()==guard)actualHit=true;
            if(time%20==0 && time<=120)log("COVER side="+side+" t="+time+" delta="+guard.position().subtract(goal)
                    +" active="+guard.cover.active()+" peek="+guard.cover.peeking(b.ticks)+" los="+guard.hasLineOfSight(shooter));
            if(time<210 && !actualHit)return false;
            verdict("COVER",side,exposed && protectedTicks>=10 && afterPeek>shielded && actualHit
                && Campaign.inside(guard.position(),goal) && b.round.rules.owner(side==0?0:6)==side+1,
                "initialLOS="+exposed+" blockedAt="+shielded+" blockedTicks="+protectedTicks
                +" peek="+afterPeek+" damageAfter="+(afterPeek==0?0:peekHealth-shooter.getHealth()));
            b.level.setBlockAndUpdate(wall.above(),Blocks.AIR.defaultBlockState());
            b.level.setBlockAndUpdate(wall,Blocks.AIR.defaultBlockState());
        }
        check(b.round.localOnly(),"commander duty");
        check(b.round.routes.peak<=b.round.routes.limit,"path cap exceeded");
        b.clear();index++;time=0;return false;
    }
}
