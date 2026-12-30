package dev.sectorfall.factions;

import java.util.*;
import java.util.regex.Pattern;

/** Immutable pack data. References are validated together by {@link FactionCatalog}. */
public record FactionPack(String id,Set<String> requires,List<Definition> definitions) {
    private static final Pattern ID=Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public FactionPack {
        checkId(id);
        requires=ids(requires);
        definitions=List.copyOf(definitions);
    }

    public sealed interface Definition permits Treatment,Equipment,Loadout,Role,Unit,Faction,Squad {
        String id();
    }

    public enum TreatmentKind { INJURY, REPAIR }

    /** How an individual unit is treated, whatever its faction. */
    public record Treatment(String id,TreatmentKind kind,boolean recoverable) implements Definition {
        public Treatment { checkId(id); Objects.requireNonNull(kind); }
    }

    /** Data only. The host decides which item, if any, represents this ID. */
    public record Equipment(String id,String slot) implements Definition {
        public Equipment { checkId(id); checkText(slot); }
    }

    public record Loadout(String id,Map<String,Integer> items) implements Definition {
        public Loadout { checkId(id); items=amounts(items,1); }
    }

    public record Role(String id,String name,Set<String> capabilities) implements Definition {
        public Role { checkId(id); checkText(name); capabilities=ids(capabilities); }
    }

    public record Unit(String id,String role,String loadout,String treatment,Set<String> capabilities)
            implements Definition {
        public Unit {
            checkId(id); checkId(role); checkId(loadout); checkId(treatment);
            capabilities=ids(capabilities);
        }
    }

    /** Size is the largest supported team. Weight zero makes a unit player-only. */
    public record Faction(String id,String name,int size,Map<String,Integer> limits,Map<String,Integer> roster)
            implements Definition {
        public Faction {
            checkId(id); checkText(name);
            if(size<1)throw new IllegalArgumentException("Faction size must be positive: "+id);
            limits=amounts(limits,1);
            roster=amounts(roster,0);
        }
    }

    /** A suggested group. Repeated units are allowed. */
    public record Squad(String id,String faction,Map<String,Integer> units) implements Definition {
        public Squad { checkId(id); checkId(faction); units=amounts(units,1); }
    }

    public static String checkId(String id) {
        if(id==null || !ID.matcher(id).matches())
            throw new IllegalArgumentException("Expected namespaced ID, got: "+id);
        return id;
    }

    private static void checkText(String text) {
        if(text==null || text.isBlank())throw new IllegalArgumentException("Expected text");
    }

    private static Set<String> ids(Set<String> source) {
        var copy=new LinkedHashSet<>(source);
        copy.forEach(FactionPack::checkId);
        return Collections.unmodifiableSet(copy);
    }

    private static Map<String,Integer> amounts(Map<String,Integer> source,int minimum) {
        var copy=new LinkedHashMap<>(source);
        if(copy.isEmpty())throw new IllegalArgumentException("Expected at least one entry");
        copy.forEach((id,amount)->{
            checkId(id);
            if(amount==null || amount<minimum)
                throw new IllegalArgumentException("Amount below "+minimum+" for "+id);
        });
        return Collections.unmodifiableMap(copy);
    }
}
