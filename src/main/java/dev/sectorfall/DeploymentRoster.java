package dev.sectorfall;

import java.util.*;
import dev.sectorfall.factions.*;

/**
 * The sole deployment authority for one army in one match; every method is atomic.
 * Do not combine it with FactionRoster or the legacy Team.botRole rotation. Spawn only
 * from a DEPLOYED result, after confirming {@link #isCurrent} on the host thread.
 * Dead members keep their team seat but hold no class slot.
 */
public final class DeploymentRoster {
    public static final int DEFAULT_SPECIAL_PERCENT=5;
    public enum Status {
        DEPLOYED, SELECTED, CLASS_FULL, TEAM_FULL, UNIT_UNAVAILABLE,
        ALREADY_JOINED, ALREADY_DEPLOYED, UNKNOWN_MEMBER
    }
    /** Remove displacedBot from the world, if present, before spawning the member. */
    public record Result(Status status,String member,String unit,long life,String displacedBot) {}

    private static final class Member {
        final boolean bot;
        String selected,active;
        long life;
        Member(boolean bot,String selected) { this.bot=bot; this.selected=selected; }
    }

    private final FactionCatalog catalog;
    private final FactionPack.Faction faction;
    private final int capacity;
    private final Set<String> specials=new HashSet<>();
    private final Map<String,Member> members=new LinkedHashMap<>();
    private int percent=DEFAULT_SPECIAL_PERCENT;
    private long nextLife,nextBot;

    public DeploymentRoster(FactionCatalog catalog,String faction,int capacity) {
        this.catalog=catalog;
        this.faction=catalog.faction(faction);
        if(capacity<1 || capacity>this.faction.size())
            throw new IllegalArgumentException("Team size must be 1 to "+this.faction.size());
        this.capacity=capacity;
        for(var unit:this.faction.roster().keySet())
            if(catalog.capabilities(unit).contains(SevenClass.SPECIAL))specials.add(unit);
    }

    /** Joins and deploys a player, or changes nothing. A bot yields when necessary. */
    public synchronized Result join(String id,String unit) {
        if(id==null || id.isBlank() || id.startsWith("bot:"))
            throw new IllegalArgumentException("Invalid player: "+id);
        if(members.containsKey(id))return reject(Status.ALREADY_JOINED,id,unit);
        if(!available(unit))return reject(Status.UNIT_UNAVAILABLE,id,unit);
        boolean teamFull=members.size()>=capacity;
        if(teamFull && lastBot(null)==null)return reject(Status.TEAM_FULL,id,unit);
        boolean classFull=full(unit);
        var displaced=classFull?lastBot(unit):teamFull?lastBot(null):null;
        if(classFull && displaced==null)return reject(Status.CLASS_FULL,id,unit);
        members.remove(displaced);
        return deploy(id,new Member(false,unit),displaced);
    }

    /** Joins and deploys one bot of a chosen class, under the same limits. Never displaces. */
    public synchronized Result joinBot(String unit) {
        if(!available(unit))return reject(Status.UNIT_UNAVAILABLE,null,unit);
        if(members.size()>=capacity)return reject(Status.TEAM_FULL,null,unit);
        if(full(unit))return reject(Status.CLASS_FULL,null,unit);
        return deploy("bot:"+nextBot++,new Member(true,unit),null);
    }

    /** Fills to a total member count using pack weights. Weight-zero units are never chosen. */
    public synchronized List<Result> fillBots(int target) {
        if(target<0 || target>capacity)throw new IllegalArgumentException("Invalid bot target");
        var added=new ArrayList<Result>();
        while(members.size()<target) {
            var unit=botUnit();
            if(unit==null)break;
            added.add(joinBot(unit));
        }
        return List.copyOf(added);
    }

    /** Records a choice for the next deployment. It does not reserve a slot. */
    public synchronized Result select(String id,String unit) {
        var member=members.get(id);
        if(member==null)return reject(Status.UNKNOWN_MEMBER,id,unit);
        if(!available(unit))return reject(Status.UNIT_UNAVAILABLE,id,unit);
        member.selected=unit;
        return reject(Status.SELECTED,id,unit);
    }

    /** Players stay undeployed if their class is full; bots fall back to a weighted class. */
    public synchronized Result respawn(String id) {
        var member=members.get(id);
        if(member==null)return reject(Status.UNKNOWN_MEMBER,id,null);
        if(member.active!=null)return reject(Status.ALREADY_DEPLOYED,id,member.active);
        String displaced=null;
        if(full(member.selected)) {
            if(member.bot) {
                var fallback=botUnit();
                if(fallback==null)return reject(Status.CLASS_FULL,id,member.selected);
                member.selected=fallback;
            } else {
                displaced=lastBot(member.selected);
                if(displaced==null)return reject(Status.CLASS_FULL,id,member.selected);
                members.remove(displaced);
            }
        }
        return deploy(id,member,displaced);
    }

    /** Releases the class slot. Duplicate or stale events have no effect. */
    public synchronized boolean death(String id,long life) {
        if(!isCurrent(id,life))return false;
        members.get(id).active=null;
        return true;
    }

    /** Releases both the team seat and any class slot. */
    public synchronized boolean leave(String id) { return members.remove(id)!=null; }

    /** Returns false and changes nothing if current occupancy exceeds the new cap. */
    public synchronized boolean setSpecialPercent(int value) {
        if(value<0 || value>100)throw new IllegalArgumentException("Percent must be 0 to 100");
        if(specialCount()>cap(value))return false;
        percent=value;
        return true;
    }

    public synchronized boolean isCurrent(String id,long life) {
        var member=members.get(id);
        return member!=null && member.active!=null && member.life==life;
    }
    public synchronized int specialPercent() { return percent; }
    public synchronized int specialCap() { return cap(percent); }
    public synchronized int specialCount() {
        return (int)members.values().stream().filter(m->specials.contains(m.active)).count();
    }
    public synchronized int size() { return members.size(); }

    private int cap(int value) { return (int)((long)capacity*value/100); }
    private boolean available(String unit) { return faction.roster().containsKey(unit); }
    private String role(String unit) { return catalog.unit(unit).role(); }

    private boolean full(String unit) {
        if(specials.contains(unit) && specialCount()>=specialCap())return true;
        var role=role(unit);
        return members.values().stream().filter(m->m.active!=null && role(m.active).equals(role))
                .count()>=faction.limits().get(role);
    }

    private String lastBot(String unit) {
        String found=null;
        for(var entry:members.entrySet()) {
            var m=entry.getValue();
            if(m.bot && (unit==null || m.active!=null && role(m.active).equals(role(unit))))
                found=entry.getKey();
        }
        return found;
    }

    private String botUnit() {
        String best=null;
        long bestWeight=0,bestDivisor=1;
        for(var entry:faction.roster().entrySet()) {
            var unit=entry.getKey();
            long weight=entry.getValue();
            if(weight==0 || full(unit))continue;
            long divisor=1+members.values().stream().filter(m->m.selected.equals(unit)).count();
            if(best==null || weight*bestDivisor>bestWeight*divisor) {
                best=unit; bestWeight=weight; bestDivisor=divisor;
            }
        }
        return best;
    }

    private Result deploy(String id,Member member,String displaced) {
        member.active=member.selected;
        member.life=++nextLife;
        members.put(id,member);
        return new Result(Status.DEPLOYED,id,member.active,member.life,displaced);
    }

    private static Result reject(Status status,String id,String unit) {
        return new Result(status,id,unit,0,null);
    }
}
