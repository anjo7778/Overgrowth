package dev.sectorfall;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.IntFunction;
import dev.sectorfall.DeploymentRoster.*;
import dev.sectorfall.SevenClass.Army;
import dev.sectorfall.factions.*;

public final class SevenClassesTest {
    private static final FactionCatalog CATALOG=SevenClass.catalog();

    public static void main(String[] args) throws Exception {
        mapping();
        for(var army:Army.values())for(int size:new int[]{50,100}) {
            deployment(army,size);
            bots(army,size);
            capRace(army,size);
        }
        System.out.println("SevenClassesTest passed");
    }

    private static void mapping() {
        String[][] names={
            {"Rifleman","Clone Trooper","B1 Battle Droid"},
            {"Heavy","Heavy Clone Trooper","B2 Super Battle Droid"},
            {"Medic","Clone Medic","Repair Droid"},
            {"Engineer","Clone Engineer","B1 Engineer"},
            {"Recon","ARF Trooper","B1 Sniper"},
            {"Squad Leader","Clone Sergeant","OOM Command Droid"},
            {"Special Forces","ARC Trooper","BX Commando Droid"}};
        check(SevenClass.values().length==names.length,"seven classes");
        for(var c:SevenClass.values())for(var army:Army.values()) {
            var row=names[c.ordinal()];
            var unit=c.unit(army);
            check(c.label().equals(row[0]),"label");
            check(CATALOG.get(FactionPack.Role.class,CATALOG.unit(unit).role()).name()
                    .equals(row[army.ordinal()+1]),"role name "+unit);
            check(CATALOG.treatment(unit).kind()==(army==Army.REPUBLIC
                    ?FactionPack.TreatmentKind.INJURY:FactionPack.TreatmentKind.REPAIR),"treatment");
        }
    }

    private static void deployment(Army army,int size) throws Exception {
        var special=SevenClass.SPECIAL_FORCES.unit(army);
        var rifle=SevenClass.RIFLEMAN.unit(army);
        int cap=size*5/100;
        var joins=roster(army,size);
        var joined=race(size*2,i->joins.join("p"+i,special));
        check(deployed(joined)==cap && joins.size()==cap,"join race");

        var r=roster(army,size);
        var lives=race(size,i->r.join("p"+i,rifle));
        check(deployed(lives)==size,"full team");
        check(r.join("extra",rifle).status()==Status.TEAM_FULL,"team full");
        for(var life:lives) {
            check(r.select(life.member(),special).status()==Status.SELECTED,"select");
            check(r.death(life.member(),life.life()),"death");
            check(!r.death(life.member(),life.life()),"duplicate death");
        }
        var spawned=race(size,i->r.respawn("p"+i));
        check(deployed(spawned)==cap && r.specialCount()==cap,"respawn race");
        var active=spawned.stream().filter(s->s.status()==Status.DEPLOYED).toList();
        var waiting=spawned.stream().filter(s->s.status()==Status.CLASS_FULL).toList();
        check(waiting.size()==size-cap,"class full");
        check(!r.setSpecialPercent(0) && r.specialPercent()==5 && r.specialCount()==cap,"atomic decrease");
        r.leave(active.get(0).member());
        check(r.respawn(waiting.get(0).member()).status()==Status.DEPLOYED,"slot reused");
        r.leave(waiting.get(0).member());
        for(var life:active)r.death(life.member(),life.life());
        check(r.setSpecialPercent(0) && r.specialCap()==0,"decrease retry");
        var last=waiting.get(1).member();
        check(r.respawn(last).status()==Status.CLASS_FULL,"zero respawn");
        check(r.join("zero",special).status()==Status.CLASS_FULL,"zero join");
        r.select(last,rifle);
        check(r.respawn(last).status()==Status.DEPLOYED,"other class");
        check(r.setSpecialPercent(100) && r.specialCap()==size,"hundred percent");
        for(int bad:new int[]{-1,101}) {
            boolean failed=false;
            try { r.setSpecialPercent(bad); } catch(IllegalArgumentException e) { failed=true; }
            check(failed && r.specialPercent()==100,"percent range");
        }
    }

    private static void bots(Army army,int size) {
        var special=SevenClass.SPECIAL_FORCES.unit(army);
        var r=roster(army,size);
        int cap=r.specialCap();
        check(r.fillBots(size).size()==size && r.specialCount()==0,"no special quota");
        var player=r.join("player",special);
        check(player.status()==Status.DEPLOYED && player.displacedBot()!=null && r.size()==size,"bot yields");

        var b=roster(army,size);
        var first=b.joinBot(special);
        for(int i=1;i<cap;i++)check(b.joinBot(special).status()==Status.DEPLOYED,"special bot");
        check(b.joinBot(special).status()==Status.CLASS_FULL,"bots share cap");
        check(b.join("player",special).displacedBot()!=null && b.specialCount()==cap,"special bot yields");
        check(b.death(first.member(),first.life()),"bot death");
        check(b.joinBot(special).status()==Status.DEPLOYED,"bot takes slot");
        var again=b.respawn(first.member());
        check(again.status()==Status.DEPLOYED && !again.unit().equals(special),"bot fallback");
    }

    private static void capRace(Army army,int size) throws Exception {
        var special=SevenClass.SPECIAL_FORCES.unit(army);
        var r=roster(army,size);
        race(size*10,i->{
            Result result=null;
            if(i%3==0)r.setSpecialPercent(i%11);
            else result=i%3==1?r.join("p"+i,special):r.joinBot(special);
            synchronized(r) {
                check(r.specialCount()<=r.specialCap() && r.size()<=size,"race invariant");
            }
            if(result!=null && i%2==0)r.leave(result.member());
            return result;
        });
    }

    private static DeploymentRoster roster(Army army,int size) {
        return new DeploymentRoster(CATALOG,army.id(),size);
    }

    private static long deployed(List<Result> results) {
        return results.stream().filter(r->r.status()==Status.DEPLOYED).count();
    }

    private static List<Result> race(int count,IntFunction<Result> action) throws Exception {
        try(var pool=Executors.newFixedThreadPool(16)) {
            var gate=new CountDownLatch(1);
            var futures=new ArrayList<Future<Result>>();
            for(int i=0;i<count;i++) {
                int index=i;
                futures.add(pool.submit(()->{ gate.await(); return action.apply(index); }));
            }
            gate.countDown();
            var results=new ArrayList<Result>();
            for(var future:futures)results.add(future.get());
            return results;
        }
    }

    private static void check(boolean condition,String message) {
        if(!condition)throw new AssertionError(message);
    }
}
