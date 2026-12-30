package dev.sectorfall.factions;

import java.util.*;

/**
 * One team's class choices. Confine it to the host thread. Role limits include bots,
 * but a bot yields its place to a player.
 */
public final class FactionRoster {
    public enum Status { ACCEPTED, PENDING, ROLE_FULL, TEAM_FULL, UNIT_UNAVAILABLE }

    /** The host must remove displacedBot from the world when it is not null. */
    public record Result(Status status,String displacedBot) {}

    private static final class Member {
        final boolean bot;
        String unit,pending;
        boolean deployed;
        Member(String unit,boolean bot) { this.unit=unit; this.bot=bot; }
    }

    private final FactionCatalog catalog;
    private final FactionPack.Faction faction;
    private final int capacity;
    private final Map<String,Member> members=new LinkedHashMap<>();
    private long nextBot;

    public FactionRoster(FactionCatalog catalog,String faction,int capacity) {
        this.catalog=catalog;
        this.faction=catalog.faction(faction);
        if(capacity<1 || capacity>this.faction.size())
            throw new IllegalArgumentException("Team size must be 1 to "+this.faction.size());
        this.capacity=capacity;
    }

    public Result join(String id,String unit) {
        if(id==null || id.isBlank() || id.startsWith("bot:") || members.containsKey(id))
            throw new IllegalArgumentException("Invalid or existing member: "+id);
        if(!faction.roster().containsKey(unit))return result(Status.UNIT_UNAVAILABLE);
        String displaced=null;
        if(roleFull(unit,null)) {
            displaced=lastBot(role(unit),null);
            if(displaced==null)return result(Status.ROLE_FULL);
        } else if(members.size()>=capacity) {
            displaced=lastBot(null,null);
            if(displaced==null)return result(Status.TEAM_FULL);
        }
        if(displaced!=null)members.remove(displaced);
        members.put(id,new Member(unit,false));
        return new Result(Status.ACCEPTED,displaced);
    }

    /** Applies immediately while waiting, or on the next deployment while in the field. */
    public Result select(String id,String unit) {
        var member=member(id);
        if(!faction.roster().containsKey(unit))return result(Status.UNIT_UNAVAILABLE);
        if(!member.deployed)return change(id,member,unit);
        member.pending=unit;
        return result(Status.PENDING);
    }

    /**
     * Always deploys the member. If a pending class is full, the old class is used,
     * ROLE_FULL is returned and the request is retried on the following deployment.
     */
    public Result deploy(String id) {
        var member=member(id);
        if(member.deployed)throw new IllegalStateException("Already deployed: "+id);
        var result=member.pending==null?result(Status.ACCEPTED):change(id,member,member.pending);
        member.deployed=true;
        return result;
    }

    public void undeploy(String id) { member(id).deployed=false; }
    public boolean leave(String id) { return members.remove(id)!=null; }
    public String unit(String id) { return member(id).unit; }
    public int size() { return members.size(); }

    public int count(String role) {
        return (int)members.values().stream().filter(m->role(m.unit).equals(role)).count();
    }

    /** Adds weighted bots deterministically until the team reaches target; returns the new IDs. */
    public List<String> fillBots(int target) {
        if(target<0 || target>capacity)throw new IllegalArgumentException("Invalid bot target");
        var added=new ArrayList<String>();
        while(members.size()<target) {
            String best=null;
            long bestWeight=0,bestDivisor=1;
            for(var entry:faction.roster().entrySet()) {
                var unit=entry.getKey();
                if(entry.getValue()==0 || roleFull(unit,null))continue;
                long divisor=1+members.values().stream().filter(m->m.unit.equals(unit)).count();
                if(best==null || entry.getValue()*bestDivisor>bestWeight*divisor) {
                    best=unit; bestWeight=entry.getValue(); bestDivisor=divisor;
                }
            }
            if(best==null)throw new IllegalStateException("No bot role available");
            var id="bot:"+nextBot++;
            members.put(id,new Member(best,true));
            added.add(id);
        }
        return List.copyOf(added);
    }

    private Result change(String id,Member member,String unit) {
        String displaced=null;
        if(roleFull(unit,id)) {
            displaced=member.bot?null:lastBot(role(unit),id);
            if(displaced==null)return result(Status.ROLE_FULL);
            members.remove(displaced);
        }
        member.unit=unit;
        member.pending=null;
        return new Result(Status.ACCEPTED,displaced);
    }

    private boolean roleFull(String unit,String except) {
        var role=role(unit);
        long count=members.entrySet().stream().filter(e->!e.getKey().equals(except))
                .filter(e->role(e.getValue().unit).equals(role)).count();
        return count>=faction.limits().get(role);
    }

    private String lastBot(String role,String except) {
        String found=null;
        for(var entry:members.entrySet())
            if(entry.getValue().bot && !entry.getKey().equals(except)
                    && (role==null || role(entry.getValue().unit).equals(role)))found=entry.getKey();
        return found;
    }

    private Member member(String id) {
        var member=members.get(id);
        if(member==null)throw new IllegalArgumentException("Unknown member: "+id);
        return member;
    }

    private String role(String unit) { return catalog.unit(unit).role(); }
    private static Result result(Status status) { return new Result(status,null); }
}
