package fictional;

import java.util.List;
import java.util.UUID;
import dev.sectorfall.ConquestDefinition;
import dev.sectorfall.ConquestRules;
import dev.sectorfall.ConquestSettings;
import static dev.sectorfall.ConquestDefinition.*;

/** Standalone application. Its compile and runtime classpaths contain only the three rule sources. */
public final class CanalMatch {
    private static void check(boolean ok,String message) {
        if(!ok)throw new AssertionError(message);
    }

    private static void weighting(Team first,Team second,int n,int side){
        var settings=ConquestSettings.forLength(n,ConquestSettings.Length.STANDARD);
        int parity=3*settings.scoring().sectorValue();
        int limit=settings.scoring().holdTicks()+settings.bleedTicks()*((settings.startingTickets()+parity-1)/parity+2);
        var points=new java.util.ArrayList<Point>();
        for(int i=0;i<7;i++)points.add(new Point("dock"+i,i,0,i==3?0:i<3?1:2));
        var field=new ConquestDefinition(first,second,points);
        int[] empty=new int[7],mid=new int[7],all=new int[7];mid[3]=1;java.util.Arrays.fill(all,1);
        for(int test=0;test<4;test++){
            var rules=new ConquestRules(field,settings);
            if(test==0)for(int k=0;k<30;k++)rules.casualty(side);
            int t=0,max=0;
            while(rules.outcome()==0 && t<limit){
                t++;
                var a=test==1?empty:test==3?all:test==2 && t>400?empty:mid;
                var b=test==2 && t>400?all:empty;
                int x=rules.tickets(0),y=rules.tickets(1);
                rules.advance(t,side==0?a:b,side==0?b:a);
                max=Math.max(max,Math.max(x-rules.tickets(0),y-rules.tickets(1)));
                if(test==2 && t==400)check(rules.tickets(side)>rules.tickets(1-side),"no initial advantage");
                if(t==80 && test==0)check(rules.controlSpent(0)==rules.controlSpent(1),"early charge");
            }
            int expect=test==1?3:test==2?2-side:side+1;
            check(!rules.canReinforce(0) && !rules.canReinforce(1),"postgame deployment");
            check(rules.outcome()==expect && t<limit,"control outcome "+test);
            if(test==1)check(t==settings.bleedTicks()*((settings.startingTickets()+parity-1)/parity),"parity timing");
            check(max<=settings.scoring().maxDrain(),"uncapped drain");
            if(test==3)check(max==settings.scoring().maxDrain(),"sweep cap");
            for(int i=0;i<2;i++)check(rules.tickets(i)+rules.controlSpent(i)+rules.casualtySpent(i)==settings.startingTickets(),"accounting");
            check(rules.rematch().settings().equals(settings) && rules.rematch().controlSpent(side)==0,"control rematch");
            System.out.println("PASS WEIGHT size="+n+" side="+side+" case="+test+" ticks="+t+" outcome="+rules.outcome()+" max="+max);
        }
    }

    // Synthetic occupancy and attrition, deliberately independent of Minecraft and the AI under study.
    static void simulate(Team a,Team b,int size,ConquestSettings.Length length){
        var points=new java.util.ArrayList<Point>();
        for(int i=0;i<7;i++)points.add(new Point("bank"+i,i,0,i==0?1:i==6?2:0));
        var field=new ConquestDefinition(a,b,points);
        var settings=ConquestSettings.forLength(size,length);
        check(settings.durationTicks()==0 && settings.length()==length,"unexpected clock");
        int[] times=new int[9];long territory=0,loss=0;
        for(int seed=0;seed<times.length;seed++){
            var r=new ConquestRules(field,settings);
            var rng=new java.util.Random(2026+seed);
            int[] one=new int[7],two=new int[7];
            double rate=(size==50?3.33:6.6)*(.8+.05*seed);
            int t=0;
            while(r.outcome()==0 && t<length.minutes(size)*3000){
                t++;
                if(t==1 || t%600==0){
                    int split=3+rng.nextInt(2);
                    if(rng.nextInt(6)==0)split+=split==3?-1:1;
                    for(int j=0;j<7;j++){one[j]=j<split?1:0;two[j]=1-one[j];}
                }
                for(int side=0;side<2;side++)if(rng.nextDouble()<rate/20)r.casualty(side);
                r.advance(t,one,two);
            }
            check(r.outcome()!=0 && Math.min(r.tickets(0),r.tickets(1))==0,"depletion");
            times[seed]=t;
            var next=r.rematch();
            for(int side=0;side<2;side++){
                territory+=r.controlSpent(side);loss+=r.casualtySpent(side);
                check(next.settings().equals(settings) && next.tickets(side)==settings.startingTickets()
                    && next.casualtySpent(side)==0 && next.controlSpent(side)==0,"rematch budget");
            }
            check(next.owner(3)==0 && next.progress(3)==0 && next.outcome()==0,"reset capture");
            next.advance(40,new int[7],new int[7]);
            check(next.controlSpent(0)==settings.scoring().sectorValue() && next.controlSpent(1)==next.controlSpent(0),"reset holds");
        }
        java.util.Arrays.sort(times);
        System.out.printf(java.util.Locale.ROOT,"SIM size=%d length=%s pool=%d n=9 seconds=%d/%d/%d control=%.2f%% casualty=%.2f%%%n",
            size,length,settings.startingTickets(),times[0]/20,times[4]/20,times[8]/20,territory*100./(territory+loss),loss*100./(territory+loss));
    }

    public static void main(String[] args) {
        var reed=new Team("reed",List.of(new Role("pilot",1),new Role("porter",4)));
        var slate=new Team("slate",List.of(new Role("smith",2),new Role("diver",3)));
        for(int size:new int[]{50,100})for(int side=0;side<2;side++)weighting(reed,slate,size,side);
        for(int size:new int[]{50,100})for(var length:ConquestSettings.Length.values())
            if(length!=ConquestSettings.Length.RC12)simulate(reed,slate,size,length);
        var arena=new ConquestDefinition(reed,slate,List.of(
                new Point("wharf",-15,3,1),new Point("lock",2,8,0),new Point("mill",16,-4,2)));
        var config=new ConquestSettings(4,4,2,4,4,2,10,120);
        var round=new ConquestRules(arena,config);
        UUID a=new UUID(0,1), b=new UUID(0,2), c=new UUID(0,3);
        check(reed.botRole(2).equals("pilot") && slate.botRole(1).equals("diver"),"role rotation");
        check(round.claim(a,0,"pilot") && !round.claim(b,0,"pilot"),"limited pilot");
        check(!round.claim(a,1,"smith") && !round.claim(b,0,"diver"),"team validation");
        check(round.claim(b,0,"porter") && round.claim(c,1,"smith"),"rosters");
        check(round.botOpenings(0,2)==0 && round.botOpenings(1,2)==1,"player-inclusive cap");
        check(round.playerLost(a) && !round.playerLost(a) && round.tickets(0)==3,"charge death exactly once");
        check(round.waiting(a) && round.botOpenings(0,2)==0,"reserve pending seat");
        check(!round.claim(a,1,"diver") && round.claim(a,0,"porter"),"redeploy role");
        round.release(a);
        check(round.botOpenings(0,2)==1 && round.activeRole(a)==null,"withdraw");
        int[] first={0,1,0}, second={0,1,0};
        round.advance(1,first,second);
        check(round.progress(1)==0 && !round.canDeploy(0,1,0),"contested neutral");
        second[1]=0;
        round.advance(2,first,second);
        check(round.advance(3,first,second)==2 && round.canDeploy(0,1,0),"claim lock");
        round.advance(4,first,second);
        check(round.tickets(1)==3 && !round.canDeploy(0,1,1),"bleed and unsafe spawn");
        first[1]=0;second[1]=1;
        round.advance(5,first,second);round.advance(6,first,second);
        check(round.owner(1)==2 && round.canDeploy(1,1,0),"recapture");
        for(int i=7;i<=16;i++)round.advance(i,first,second);
        check(round.winner().orElseThrow().equals("slate") && !round.canDeploy(1,1,0),"victory");
        var next=round.rematch();
        check(next.settings().equals(config) && next.definition().equals(arena) && next.outcome()==0
                && next.tickets(0)==4 && next.owner(1)==0 && next.participants().isEmpty()
                && round.outcome()==2,"independent rematch");
        System.out.println("PASS standalone CanalMatch teams=reed/slate roles=pilot,porter,smith,diver points=3 winner=slate reset=clean");
    }
}
