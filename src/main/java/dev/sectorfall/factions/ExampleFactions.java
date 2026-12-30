package dev.sectorfall.factions;

/** Fictional example data. Nothing loads it unless a host asks for it. */
public final class ExampleFactions {
    public static final String PACK="example:core";
    // A trailing backslash joins lines in this Java text block; external files use one line per entry.
    public static final String TEXT="""
            pack example:core
            treatment example:organic kind=injury recoverable=true
            treatment example:synthetic kind=repair recoverable=true
            equipment example:rifle slot=primary
            equipment example:support_gun slot=primary
            equipment example:marksman_rifle slot=primary
            equipment example:sidearm slot=secondary
            equipment example:medkit slot=tool
            equipment example:repair_kit slot=tool
            equipment example:beacon slot=tool
            loadout example:rifleman items=example:rifle*1,example:sidearm*1
            loadout example:heavy items=example:support_gun*1
            loadout example:medic items=example:rifle*1,example:medkit*2
            loadout example:engineer items=example:rifle*1,example:repair_kit*2
            loadout example:recon items=example:marksman_rifle*1,example:sidearm*1
            loadout example:leader items=example:rifle*1,example:beacon*1
            role example:rifleman name=Rifleman
            role example:heavy name=Heavy caps=example:suppress
            role example:medic name=Medic caps=example:treat_injury
            role example:engineer name=Engineer caps=example:repair
            role example:recon name=Recon caps=example:scout
            role example:leader name=Squad_Leader caps=example:lead
            unit example:rifleman role=example:rifleman loadout=example:rifleman treatment=example:organic
            unit example:rifle_unit role=example:rifleman loadout=example:rifleman \
            treatment=example:synthetic caps=example:sealed
            unit example:heavy role=example:heavy loadout=example:heavy treatment=example:organic
            unit example:heavy_unit role=example:heavy loadout=example:heavy treatment=example:synthetic
            unit example:medic role=example:medic loadout=example:medic treatment=example:organic
            unit example:engineer role=example:engineer loadout=example:engineer treatment=example:organic
            unit example:recon role=example:recon loadout=example:recon treatment=example:organic
            unit example:leader role=example:leader loadout=example:leader treatment=example:organic
            faction example:union name=Free_Union size=12 \
            limits=example:rifleman*6,example:heavy*2,example:medic*1,example:engineer*1,\
            example:recon*1,example:leader*1 \
            roster=example:rifleman*4,example:rifle_unit*2,example:heavy*2,example:medic*1,\
            example:engineer*1,example:recon*1,example:leader*1
            faction example:collective name=Iron_Collective size=12 \
            limits=example:rifleman*9,example:heavy*2,example:engineer*1 \
            roster=example:rifle_unit*9,example:heavy_unit*2,example:engineer*1
            squad example:mixed_squad faction=example:union \
            units=example:leader*1,example:rifleman*2,example:rifle_unit*1,example:medic*1,example:engineer*1
            """;

    public static FactionPack pack() { return FactionPackParser.parse("ExampleFactions",TEXT); }
    private ExampleFactions(){}
}
