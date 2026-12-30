package dev.sectorfall;

import java.util.ArrayDeque;
import net.minecraft.world.phys.Vec3;

/** Per-round FIFO. Never queue two moves for the same soldier. RC12 is measured inline. */
final class RouteBudget {
    private final Conquest r;
    final int limit;
    private final ArrayDeque<Fighter> queue=new ArrayDeque<>();
    long count,delay,totalNanos,dropped;
    int maxDelay,peak,highWater,used,last=-1;
    final int[] waits=new int[201];
    RouteBudget(Conquest r){
        this.r=r;limit=Math.max(6,(r.settings.teamSize()+7)/8);
    }
    void request(Fighter f,Vec3 goal){
        if(!r.usesSquads()){issue(f,goal,0);return;}
        f.routeGoal=goal;
        if(f.requestAt>=0)return;
        f.requestAt=r.b.ticks;
        queue.addLast(f);
        highWater=Math.max(highWater,queue.size());
    }
    private void issue(Fighter f,Vec3 pos,int age){
        if(last!=r.b.ticks){used=0;last=r.b.ticks;}
        peak=Math.max(peak,++used);count++;
        delay+=age;maxDelay=Math.max(age,maxDelay);waits[Math.min(age,200)]++;
        long start=System.nanoTime();
        f.getNavigation().moveTo(pos.x,pos.y,pos.z,1.1);
        totalNanos+=System.nanoTime()-start;
    }
    void flush(){
        int allowed=limit;
        while(allowed>0 && !queue.isEmpty()){
            var f=queue.removeFirst();
            int age=Math.max(0,r.b.ticks-f.requestAt-1);
            f.requestAt=-1;
            if(!f.isAlive() || f.battle!=r.b || f.routeGoal==null || f.covering){
                dropped++;continue;
            }
            issue(f,f.routeGoal,age);allowed--;
        }
    }
    int p95(){
        int n=0;
        for(int i=0;i<waits.length;i++){n+=waits[i];if(n>=.95*count)return i;}
        return 0;
    }
}
