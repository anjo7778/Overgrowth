package dev.sectorfall.factions;

import java.util.*;
import dev.sectorfall.factions.FactionPack.*;

/** Validated definitions from explicitly enabled packs. */
public final class FactionCatalog {
    private record Key(Class<?> kind,String id) {}
    private final Map<Key,Definition> definitions=new LinkedHashMap<>();
    private final Map<Key,String> disabled=new HashMap<>();
    private final List<String> errors=new ArrayList<>();

    public static FactionCatalog load(Collection<FactionPack> available,Set<String> enabled) {
        return new FactionCatalog(available,enabled);
    }

    private FactionCatalog(Collection<FactionPack> available,Set<String> enabled) {
        var packs=new LinkedHashMap<String,FactionPack>();
        for(var pack:available)
            if(packs.putIfAbsent(pack.id(),pack)!=null)errors.add("Duplicate pack: "+pack.id());
        for(var id:enabled)if(!packs.containsKey(id))errors.add("Missing pack: "+id);
        for(var pack:packs.values()) {
            boolean active=enabled.contains(pack.id());
            if(active)for(var need:pack.requires()) {
                if(!packs.containsKey(need))errors.add(pack.id()+" requires missing pack: "+need);
                else if(!enabled.contains(need))errors.add(pack.id()+" requires disabled pack: "+need);
            }
            for(var value:pack.definitions()) {
                var key=new Key(value.getClass(),value.id());
                if(!active)disabled.putIfAbsent(key,pack.id());
                else if(definitions.putIfAbsent(key,value)!=null)
                    errors.add("Duplicate "+label(value.getClass())+": "+value.id());
            }
        }
        for(var value:definitions.values())validate(value);
        if(!errors.isEmpty())throw new PackException(String.join("; ",errors));
    }

    public <T extends Definition> T get(Class<T> kind,String id) {
        var value=definitions.get(new Key(kind,id));
        if(value==null)throw new PackException(problem(kind,id));
        return kind.cast(value);
    }

    public Faction faction(String id) { return get(Faction.class,id); }
    public Unit unit(String id) { return get(Unit.class,id); }

    public Treatment treatment(String unit) { return get(Treatment.class,unit(unit).treatment()); }

    /** Role capabilities plus those of the individual unit. */
    public Set<String> capabilities(String unit) {
        var definition=unit(unit);
        var result=new LinkedHashSet<>(get(Role.class,definition.role()).capabilities());
        result.addAll(definition.capabilities());
        return Collections.unmodifiableSet(result);
    }

    public <T extends Definition> List<T> all(Class<T> kind) {
        return definitions.values().stream().filter(kind::isInstance).map(kind::cast).toList();
    }

    private void validate(Definition value) {
        if(value instanceof Loadout loadout) {
            for(var item:loadout.items().keySet())reference(value,Equipment.class,item);
        } else if(value instanceof Unit unit) {
            reference(value,Role.class,unit.role());
            reference(value,Loadout.class,unit.loadout());
            reference(value,Treatment.class,unit.treatment());
        } else if(value instanceof Faction faction) {
            validateRoster(faction);
        } else if(value instanceof Squad squad && reference(value,Faction.class,squad.faction())) {
            var faction=faction(squad.faction());
            var counts=new HashMap<String,Long>();
            for(var entry:squad.units().entrySet()) {
                if(!faction.roster().containsKey(entry.getKey()))
                    errors.add(squad.id()+" uses unit outside its faction: "+entry.getKey());
                else if(reference(value,Unit.class,entry.getKey()))
                    counts.merge(unit(entry.getKey()).role(),(long)entry.getValue(),Long::sum);
            }
            counts.forEach((role,count)->{
                if(count>faction.limits().getOrDefault(role,0))
                    errors.add("Impossible squad "+squad.id()+": too many "+role);
            });
            if(counts.values().stream().mapToLong(Long::longValue).sum()>faction.size())
                errors.add("Impossible squad "+squad.id()+": larger than its faction");
        }
    }

    private void validateRoster(Faction faction) {
        var used=new HashSet<String>();
        var botRoles=new HashSet<String>();
        boolean complete=true;
        for(var role:faction.limits().keySet())complete&=reference(faction,Role.class,role);
        for(var entry:faction.roster().entrySet()) {
            if(!reference(faction,Unit.class,entry.getKey())) { complete=false; continue; }
            var role=unit(entry.getKey()).role();
            used.add(role);
            if(entry.getValue()>0)botRoles.add(role);
            if(!faction.limits().containsKey(role))
                errors.add("Impossible roster "+faction.id()+": no limit for "+role);
        }
        if(!complete)return;
        for(var role:faction.limits().keySet())if(!used.contains(role))
            errors.add("Impossible roster "+faction.id()+": no unit for "+role);
        long capacity=botRoles.stream().mapToLong(role->faction.limits().getOrDefault(role,0)).sum();
        if(capacity<faction.size())
            errors.add("Impossible roster "+faction.id()+": bots can fill "+capacity+" of "+faction.size());
    }

    private boolean reference(Definition owner,Class<? extends Definition> kind,String id) {
        if(definitions.containsKey(new Key(kind,id)))return true;
        errors.add(owner.id()+": "+problem(kind,id));
        return false;
    }

    private String problem(Class<?> kind,String id) {
        var pack=disabled.get(new Key(kind,id));
        return pack==null?"Missing "+label(kind)+": "+id
                :label(kind)+" "+id+" belongs to disabled pack: "+pack;
    }

    private static String label(Class<?> kind) { return kind.getSimpleName().toLowerCase(Locale.ROOT); }
}
