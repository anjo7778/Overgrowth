package dev.sectorfall;

import java.util.Objects;

/** Server match state. Team indices 0,1 correspond to owners 1,2. Zero ownership is neutral. */
final class ConquestRules {
    static final int POINTS=7;
    private final ConquestSettings settings;
    private final int[] owners={1,1,1,0,2,2,2};
    private final int[] progress=new int[POINTS];
    private final int[] tickets;
    private int outcome, lastTick;

    ConquestRules(ConquestSettings settings) {
        this.settings=Objects.requireNonNull(settings);
        tickets=new int[]{settings.startingTickets(),settings.startingTickets()};
    }

    int owner(int point) { return owners[point]; }
    int progress(int point) { return progress[point]; }
    int tickets(int side) { return tickets[side]; }
    int outcome() { return outcome; }
    int lead() {
        int lead=0;
        for(int owner:owners)lead+=owner==1?1:owner==2?-1:0;
        return lead;
    }

    static boolean contested(int blue, int orange) { return blue>0 && orange>0; }

    boolean canDeploy(int side,int point,int enemies) {
        return outcome==0 && tickets[side]>0 && owners[point]==side+1 && progress[point]==0 && enemies==0;
    }

    void casualty(int side) {
        if(outcome==0 && tickets[side]>0)tickets[side]--;
    }

    // Borrow the counts for this tick only. Each set bit identifies a captured point.
    int advance(int tick,int[] blue,int[] orange) {
        if(outcome!=0)return 0;
        if(tick<=lastTick)throw new IllegalArgumentException("Expected a new server tick");
        if(blue.length!=POINTS || orange.length!=POINTS)throw new IllegalArgumentException("Expected seven points");
        for(int i=0;i<POINTS;i++)
            if(blue[i]<0 || orange[i]<0)throw new IllegalArgumentException("Negative occupancy");
        lastTick=tick;
        int changed=0;
        for(int i=0;i<POINTS;i++){
            if(contested(blue[i],orange[i]))continue;
            int sign=Integer.compare(blue[i],orange[i]);
            if(sign==0)continue;
            int team=sign>0?1:2;
            if(owners[i]==team && progress[i]==0)continue;
            progress[i]+=sign;
            if(Math.abs(progress[i])>=settings.captureTicks()){
                owners[i]=team;
                progress[i]=0;
                changed|=1<<i;
            }
        }
        if(tick%settings.bleedTicks()==0){
            int delta=lead();
            int losing=delta>0?1:0;
            tickets[losing]=Math.max(0,tickets[losing]-Math.abs(delta));
        }
        if(tickets[0]==0 || tickets[1]==0 || tick>=settings.durationTicks()){
            int diff=tickets[0]-tickets[1];
            if(diff==0 && tick>=settings.durationTicks())diff=lead();
            outcome=diff==0?3:diff>0?1:2;
        }
        return changed;
    }
}
