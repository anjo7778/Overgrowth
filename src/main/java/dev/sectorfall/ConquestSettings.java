package dev.sectorfall;

/** Validated once, before allocating a round or placing any fighters. Durations are in server ticks. */
public record ConquestSettings(int teamSize, int startingTickets, int captureTicks, int bleedTicks,
                        int waveTicks, int waveLimit, int safeDistance, int durationTicks) {
    public static final int MIN_TEAM=4, MAX_TEAM=100;

    public static ConquestSettings standard(int teamSize) {
        return new ConquestSettings(teamSize, Math.max(40, 3*teamSize), 60, 40, 80, 16, 16, 12000);
    }

    public ConquestSettings {
        range("team size", teamSize, MIN_TEAM, MAX_TEAM);
        range("starting tickets", startingTickets, 1, 1_000_000);
        range("round duration", durationTicks, 1, 20*60*60);
        range("capture time", captureTicks, 1, durationTicks);
        range("bleed interval", bleedTicks, 1, durationTicks);
        range("wave interval", waveTicks, 1, durationTicks);
        range("wave limit", waveLimit, 1, MAX_TEAM);
        range("spawn clearance", safeDistance, 1, 32);
    }

    public int clearanceSquared() { return safeDistance*safeDistance; }

    private static void range(String name, int value, int min, int max) {
        if(value<min || value>max) throw new IllegalArgumentException(name+" must be between "+min+" and "+max);
    }
}
