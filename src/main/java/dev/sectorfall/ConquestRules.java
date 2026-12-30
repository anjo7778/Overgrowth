package dev.sectorfall;

import java.util.*;

/** Server match state. Team indices 0,1 correspond to owners 1,2. Zero ownership is neutral. */
public final class ConquestRules {
    private final ConquestDefinition definition;
    private final ConquestSettings settings;
    private final int[] owners,progress;
    private final int[] tickets,ownedSince;
    private final int[] casualtySpent=new int[2],controlSpent=new int[2];
    private int outcome, lastTick;

    private record Seat(int side,String role){}
    private final Map<UUID,Seat> players=new HashMap<>();
    private final int[] occupied=new int[2];

    public ConquestRules(ConquestDefinition definition,ConquestSettings settings) {
        this.definition=Objects.requireNonNull(definition);
        this.settings=Objects.requireNonNull(settings);
        owners=definition.points().stream().mapToInt(ConquestDefinition.Point::initialOwner).toArray();
        progress=new int[owners.length];ownedSince=new int[owners.length];
        tickets=new int[]{settings.startingTickets(),settings.startingTickets()};
    }

    public ConquestRules rematch() { return new ConquestRules(definition,settings); }
    public ConquestDefinition definition() { return definition; }
    public ConquestSettings settings() { return settings; }
    public Optional<String> winner() {
        return outcome==1 || outcome==2 ? Optional.of(definition.team(outcome-1).id()) : Optional.empty();
    }

    public int playerCount(int side) { return occupied[side]; }
    public int botOpenings(int side,int liveBots) {
        if(liveBots<0)throw new IllegalArgumentException("Negative bot count");
        if(outcome!=0 || tickets[side]==0)return 0;
        return Math.max(0,settings.teamSize()-occupied[side]-liveBots);
    }
    public boolean waiting(UUID id) {
        var seat=players.get(id);
        return seat!=null && seat.role()==null;
    }
    public String activeRole(UUID id) {
        var seat=players.get(id);
        return seat==null?null:seat.role();
    }
    public Set<UUID> participants() { return Set.copyOf(players.keySet()); }

    // The adapter first finds a safe spawn, then replaces a bot if the team is already full.
    public boolean claim(UUID id,int side,String role) {
        Objects.requireNonNull(id);
        var team=definition.team(side);
        var prior=players.get(id);
        if(outcome!=0 || tickets[side]==0 || role==null)return false;
        if(prior!=null && (prior.side()!=side || prior.role()!=null))return false;
        if(prior==null && occupied[side]>=settings.teamSize())return false;
        int free=team.limit(role);
        for(var seat:players.values())if(seat.side()==side && role.equals(seat.role()))free--;
        if(free<=0)return false;
        players.put(id,new Seat(side,role));
        if(prior==null)occupied[side]++;
        return true;
    }

    public boolean playerLost(UUID id) {
        var seat=players.get(id);
        if(outcome!=0 || seat==null || seat.role()==null)return false;
        players.put(id,new Seat(seat.side(),null));
        casualty(seat.side());
        return true;
    }

    public void release(UUID id) {
        var seat=players.remove(id);
        if(seat!=null)occupied[seat.side()]--;
    }

    public int owner(int point) { return owners[point]; }
    public int progress(int point) { return progress[point]; }
    public int tickets(int side) { return tickets[side]; }
    public int outcome() { return outcome; }
    public int lead() {
        int lead=0;
        for(int owner:owners)lead+=owner==1?1:owner==2?-1:0;
        return lead;
    }

    public static boolean contested(int first, int second) { return first>0 && second>0; }

    public boolean canReinforce(int side){return outcome==0 && tickets[side]>0;}

    public boolean canDeploy(int side,int point,int enemies) {
        return canReinforce(side) && owners[point]==side+1 && progress[point]==0 && enemies==0;
    }

    public void casualty(int side) {
        if(outcome==0)spend(side,settings.scoring().casualtyCost(),casualtySpent);
    }
    public int casualtySpent(int side){return casualtySpent[side];}
    public int controlSpent(int side){return controlSpent[side];}
    private void spend(int side,int amount,int[] source){
        int loss=Math.min(amount,tickets[side]);tickets[side]-=loss;source[side]+=loss;
    }
    private void charge(int tick){
        var scoring=settings.scoring();
        if(scoring.sectorValue()==0){
            int delta=lead();
            spend(delta>0?1:0,Math.min(scoring.maxDrain(),Math.abs(delta)),controlSpent);
            return;
        }
        int a=0,b=0;
        for(int i=0;i<owners.length;i++)if(tick-ownedSince[i]>=scoring.holdTicks()){
            if(owners[i]==1)a++;
            if(owners[i]==2)b++;
        }
        spend(0,Math.min(scoring.maxDrain(),b*scoring.sectorValue()+(b>a?scoring.leadBonus():0)),controlSpent);
        spend(1,Math.min(scoring.maxDrain(),a*scoring.sectorValue()+(a>b?scoring.leadBonus():0)),controlSpent);
    }

    // Borrow the counts for this tick only. Each set bit identifies a captured point.
    public int advance(int tick,int[] first,int[] second) {
        if(outcome!=0)return 0;
        if(tick<=lastTick)throw new IllegalArgumentException("Expected a new server tick");
        if(first.length!=owners.length || second.length!=owners.length)throw new IllegalArgumentException("Occupancy size differs from the field");
        for(int i=0;i<owners.length;i++)
            if(first[i]<0 || second[i]<0)throw new IllegalArgumentException("Negative occupancy");
        lastTick=tick;
        int changed=0;
        for(int i=0;i<owners.length;i++){
            if(contested(first[i],second[i]))continue;
            int sign=Integer.compare(first[i],second[i]);
            if(sign==0)continue;
            int team=sign>0?1:2;
            if(owners[i]==team && progress[i]==0)continue;
            progress[i]+=sign;
            if(Math.abs(progress[i])>=settings.captureTicks()){
                if(owners[i]!=team)ownedSince[i]=tick;
                owners[i]=team;
                progress[i]=0;
                changed|=1<<i;
            }
        }
        if(tick%settings.bleedTicks()==0)charge(tick);
        boolean timeout=settings.durationTicks()>0 && tick>=settings.durationTicks();
        if(tickets[0]==0 || tickets[1]==0 || timeout){
            int diff=tickets[0]-tickets[1];
            if(diff==0 && timeout)diff=lead();
            outcome=diff==0?3:diff>0?1:2;
        }
        return changed;
    }
}
