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

    public static void main(String[] args) {
        var reed=new Team("reed",List.of(new Role("pilot",1),new Role("porter",4)));
        var slate=new Team("slate",List.of(new Role("smith",2),new Role("diver",3)));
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
