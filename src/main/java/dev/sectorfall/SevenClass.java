package dev.sectorfall;

import java.util.*;
import dev.sectorfall.factions.*;
import dev.sectorfall.factions.FactionPack.*;

/** Class table for both armies, exposed as an ordinary faction pack. */
public enum SevenClass {
    RIFLEMAN("Rifleman","Clone Trooper","B1 Battle Droid",40,"rifle","sidearm","hold"),
    HEAVY("Heavy","Heavy Clone Trooper","B2 Super Battle Droid",15,"support_gun","armor_plate","suppress"),
    MEDIC("Medic","Clone Medic","Repair Droid",12,"carbine","treatment_kit","treat"),
    ENGINEER("Engineer","Clone Engineer","B1 Engineer",12,"carbine","build_kit","build"),
    RECON("Recon","ARF Trooper","B1 Sniper",10,"marksman_rifle","scanner","scout"),
    SQUAD_LEADER("Squad Leader","Clone Sergeant","OOM Command Droid",10,"rifle","beacon","lead"),
    /** Bot weight zero: automatic filling never claims a special slot. */
    SPECIAL_FORCES("Special Forces","ARC Trooper","BX Commando Droid",0,"commando_rifle","charge","special_forces");

    private static final String NS="sectorfall:";
    public static final String PACK=NS+"seven_classes";
    /** Every unit with this capability counts toward the special cap. */
    public static final String SPECIAL=NS+"special_forces";
    public static final int MAX_TEAM=100;

    public enum Army {
        REPUBLIC("Republic",TreatmentKind.INJURY), SEPARATIST("Separatists",TreatmentKind.REPAIR);
        private final String title;
        private final TreatmentKind care;
        Army(String title,TreatmentKind care) { this.title=title; this.care=care; }
        public String id() { return NS+name().toLowerCase(Locale.ROOT); }
    }

    private final String label,republic,separatist,primary,secondary,capability;
    private final int weight;

    SevenClass(String label,String republic,String separatist,int weight,
            String primary,String secondary,String capability) {
        this.label=label; this.republic=republic; this.separatist=separatist; this.weight=weight;
        this.primary=primary; this.secondary=secondary; this.capability=capability;
    }

    public String label() { return label; }
    public String roleName(Army army) { return army==Army.REPUBLIC?republic:separatist; }
    /** Unit and role share this ID, in separate definition kinds. */
    public String unit(Army army) { return army.id()+"/"+key(); }
    private String key() { return name().toLowerCase(Locale.ROOT); }

    public static FactionPack pack() {
        var out=new ArrayList<Definition>();
        var gear=new HashSet<String>();
        for(var c:values()) {
            if(gear.add(c.primary))out.add(new Equipment(NS+c.primary,"primary"));
            if(gear.add(c.secondary))out.add(new Equipment(NS+c.secondary,"secondary"));
            out.add(new Loadout(NS+c.key(),Map.of(NS+c.primary,1,NS+c.secondary,1)));
        }
        for(var army:Army.values()) {
            out.add(new Treatment(army.id(),army.care,true));
            var limits=new LinkedHashMap<String,Integer>();
            var weights=new LinkedHashMap<String,Integer>();
            for(var c:values()) {
                var id=c.unit(army);
                Set<String> extra=c==MEDIC
                        ?Set.of(NS+"treat_"+army.care.name().toLowerCase(Locale.ROOT)):Set.of();
                out.add(new Role(id,c.roleName(army),Set.of(NS+c.capability)));
                out.add(new Unit(id,id,NS+c.key(),army.id(),extra));
                limits.put(id,MAX_TEAM);
                weights.put(id,c.weight);
            }
            out.add(new Faction(army.id(),army.title,MAX_TEAM,limits,weights));
        }
        return new FactionPack(PACK,Set.of(),out);
    }

    public static FactionCatalog catalog() {
        return FactionCatalog.load(List.of(pack()),Set.of(PACK));
    }
}
