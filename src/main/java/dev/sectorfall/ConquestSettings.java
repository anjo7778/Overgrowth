package dev.sectorfall;

/** Validated once, before allocating a round or placing any fighters. Durations are in server ticks. */
public record ConquestSettings(int teamSize, int startingTickets, int captureTicks, int bleedTicks,
                        int waveTicks, int waveLimit, int safeDistance, int durationTicks, Scoring scoring, Length length) {
    /** A sector value of zero selects the original difference-only rule. */
    public record Scoring(int casualtyCost,int sectorValue,int leadBonus,int maxDrain,int holdTicks){
        public Scoring{
            range("casualty cost",casualtyCost,0,1000);
            range("sector value",sectorValue,0,1000);
            range("advantage bonus",leadBonus,0,1000);
            range("maximum drain",maxDrain,1,1000000);
            range("ownership delay",holdTicks,0,72000);
        }
    }
    public ConquestSettings(int size,int pool,int capture,int bleed,int wave,int limit,int safe,int duration){
        this(size,pool,capture,bleed,wave,limit,safe,duration,new Scoring(1,0,0,1000000,0),Length.RC12);
    }
    public enum Length {
        STANDARD("Standard",15,25), EXTENDED("Extended",30,45), MARATHON("Marathon",60,90),
        QUICK("Quick",5,10), RC12("Legacy RC12",0,0);
        public final String label;
        private final int regular,large;
        Length(String label,int regular,int large){this.label=label;this.regular=regular;this.large=large;}
        public int minutes(int size){return size>50?large:regular;}
        public String description(int size){return this==RC12?label:label+" ~"+minutes(size)+" min";}
    }
    // Targets set the initial pool only. No clock expires a length-based round.
    public static ConquestSettings forLength(int size,Length length){
        range("team size",size,MIN_TEAM,MAX_TEAM);
        // Maintain the same wave capacity across scoring comparisons on title fields.
        int waveCap=Math.max(16,(size*16+49)/50);
        if(length==Length.RC12)return new ConquestSettings(size,Math.max(40,3*size),60,40,80,waveCap,16,12000);
        int rate=size>50?16:Math.max(1,(8*size+25)/50);
        int budget=size>50?42:Math.max(3,(42*size+50)/100);
        return new ConquestSettings(size,budget*60*length.minutes(size),60,40,80,waveCap,16,0,
                new Scoring(2,rate,rate/2,7*rate,40),length);
    }
    public static final int MIN_TEAM=4, MAX_TEAM=100;

    public static ConquestSettings standard(int teamSize) {
        return new ConquestSettings(teamSize, Math.max(40, 3*teamSize), 60, 40, 80, 16, 16, 12000);
    }

    public ConquestSettings {
        java.util.Objects.requireNonNull(scoring);
        range("team size", teamSize, MIN_TEAM, MAX_TEAM);
        range("starting tickets", startingTickets, 1, 1_000_000);
        java.util.Objects.requireNonNull(length);
        range("round duration", durationTicks, length==Length.RC12?1:0, 20*60*60);
        int horizon=durationTicks==0?Integer.MAX_VALUE:durationTicks;
        range("capture time", captureTicks, 1, horizon);
        range("bleed interval", bleedTicks, 1, horizon);
        range("wave interval", waveTicks, 1, horizon);
        range("wave limit", waveLimit, 1, MAX_TEAM);
        range("spawn clearance", safeDistance, 1, 32);
    }

    public int clearanceSquared() { return safeDistance*safeDistance; }

    private static void range(String name, int value, int min, int max) {
        if(value<min || value>max) throw new IllegalArgumentException(name+" must be between "+min+" and "+max);
    }
}
