package dev.sectorfall;

import java.util.*;
import dev.sectorfall.factions.*;
import dev.sectorfall.medical.MedicalContract;

/** Opt-in bridge. Existing code is unaffected until it calls resolve with a matchup. */
public final class SectorfallFactions {
    /** Factions by side. A mirror matchup is allowed. */
    public record Matchup(String first,String second) {
        public Matchup { FactionPack.checkId(first); FactionPack.checkId(second); }
        public Matchup swapped() { return new Matchup(second,first); }
        public String faction(int side) {
            return switch(side) {
                case 0->first;
                case 1->second;
                default->throw new IllegalArgumentException("Unknown team");
            };
        }
    }

    /**
     * Empty matchup returns the legacy instance itself. Otherwise the legacy team IDs remain as
     * side keys, points are unchanged and roles come from each faction. Unmapped roles keep their ID.
     */
    public static ConquestDefinition resolve(ConquestDefinition legacy,FactionCatalog catalog,
            Optional<Matchup> matchup,Map<String,String> legacyRoles) {
        if(matchup.isEmpty())return legacy;
        var match=matchup.get();
        return new ConquestDefinition(team(legacy.first().id(),catalog.faction(match.first()),legacyRoles),
                team(legacy.second().id(),catalog.faction(match.second()),legacyRoles),legacy.points());
    }

    /** Faction and medical modules meet only here. */
    public static MedicalContract.Care care(FactionPack.Treatment treatment) {
        return switch(treatment.kind()) {
            case INJURY->MedicalContract.Care.INJURY;
            case REPAIR->MedicalContract.Care.REPAIR;
        };
    }

    private static ConquestDefinition.Team team(String side,FactionPack.Faction faction,
            Map<String,String> legacyRoles) {
        return new ConquestDefinition.Team(side,faction.limits().entrySet().stream()
                .map(e->new ConquestDefinition.Role(legacyRoles.getOrDefault(e.getKey(),e.getKey()),
                        e.getValue())).toList());
    }

    private SectorfallFactions(){}
}
