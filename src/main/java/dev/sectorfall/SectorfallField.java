package dev.sectorfall;

import java.util.List;
import static dev.sectorfall.ConquestDefinition.*;

/** Sectorfall IDs and geography stay in this adapter. */
final class SectorfallField {
    // Temporary starting preset. Explicit team sizes and rematches retain their selected value.
    static final int DEFAULT_TEAM_SIZE=50;
    private static final List<ConquestDefinition.Role> INFANTRY=java.util.Arrays.stream(Conquest.Role.values())
            .map(role->new ConquestDefinition.Role(role.name(),ConquestSettings.MAX_TEAM)).toList();
    static final ConquestDefinition MAP=new ConquestDefinition(
            new Team("republic",INFANTRY),new Team("cis",INFANTRY),
            List.of(new Point("A",-42,0,1),new Point("B",-22,-28,1),new Point("C",-22,28,1),
                    new Point("D",0,0,0),new Point("E",22,-28,2),new Point("F",22,28,2),new Point("G",42,0,2)));
    // Fresh arenas start behind the front. Command-created matches keep the original opening.
    static final ConquestDefinition OPENING=new ConquestDefinition(MAP.first(),MAP.second(),
            MAP.points().stream().map(p->(p.id().equals("A") || p.id().equals("G"))?p:new Point(p.id(),p.x(),p.z(),0)).toList());
    // Alternate starting ends on the same seven locations. Keep team IDs, roles and point labels.
    static final ConquestDefinition REVERSED=new ConquestDefinition(MAP.first(),MAP.second(),
            OPENING.points().stream().map(p->new Point(p.id(),p.x(),p.z(),
                p.initialOwner()==0?0:3-p.initialOwner())).toList());
    static final int COUNT=MAP.points().size();
    static ConquestRules newRound(ConquestSettings settings){return new ConquestRules(MAP,settings);}
    private SectorfallField(){}
}
