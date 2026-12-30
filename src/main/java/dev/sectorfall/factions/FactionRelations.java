package dev.sectorfall.factions;

import java.util.*;

/** Mutable, symmetric relationships. Sides and spawns have no effect on them. */
public final class FactionRelations {
    public enum Relation { NEUTRAL, ALLIED, HOSTILE }
    private record Pair(String low,String high) {}
    private final Map<Pair,Relation> values=new HashMap<>();

    public Relation get(String a,String b) {
        var pair=pair(a,b);
        return a.equals(b)?Relation.ALLIED:values.getOrDefault(pair,Relation.NEUTRAL);
    }

    public void set(String a,String b,Relation relation) {
        var pair=pair(a,b);
        if(a.equals(b))throw new IllegalArgumentException("A faction is always allied with itself");
        values.put(pair,Objects.requireNonNull(relation));
    }

    private static Pair pair(String a,String b) {
        FactionPack.checkId(a); FactionPack.checkId(b);
        return a.compareTo(b)<=0?new Pair(a,b):new Pair(b,a);
    }
}
