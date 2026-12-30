package dev.sectorfall;

import java.util.*;
import dev.sectorfall.factions.*;
import dev.sectorfall.factions.FactionRelations.Relation;
import dev.sectorfall.factions.FactionRoster.Status;
import dev.sectorfall.medical.MedicalContract.*;

public final class FactionsV04Test {
    private static final String UNION="example:union",COLLECTIVE="example:collective";

    public static void main(String[] args) {
        var catalog=FactionCatalog.load(List.of(ExampleFactions.pack()),Set.of(ExampleFactions.PACK));
        for(int n:List.of(50,100)){
            var data=ExampleFactions.TEXT.replace("size=12","size="+n)
                .replace("limits=example:rifleman*6,","limits=example:rifleman*"+(n-6)+",")
                .replace("limits=example:rifleman*9,","limits=example:rifleman*"+(n-3)+",");
            var large=FactionCatalog.load(List.of(FactionPackParser.parse("scale",data)),Set.of(ExampleFactions.PACK));
            for(String faction:List.of(UNION,COLLECTIVE)){
                var team=new FactionRoster(large,faction,n);
                check(team.fillBots(n).size()==n,"fill "+faction+" "+n);
                check(team.join("player","example:engineer").status()==Status.ACCEPTED,"replace bot");
                check(team.size()==n && team.count("example:engineer")==1,"one engineer");
            }
        }
        definitions(catalog);
        roster(catalog);
        bots(catalog);
        relations();
        validation();
        adapter(catalog);
        medical(catalog);
        System.out.println("FactionsV04Test passed");
    }

    private static void definitions(FactionCatalog catalog) {
        check(catalog.all(FactionPack.Faction.class).size()==2,"standalone factions");
        check(catalog.all(FactionPack.Role.class).size()==6,"six roles");
        check(catalog.faction(UNION).name().equals("Free Union"),"display name");
        check(catalog.capabilities("example:medic").contains("example:treat_injury"),"role capability");
        check(catalog.capabilities("example:rifle_unit").contains("example:sealed"),"unit capability");
        check(catalog.get(FactionPack.Squad.class,"example:mixed_squad").units().size()==5,"mixed squad");
    }

    private static void roster(FactionCatalog catalog) {
        var roster=new FactionRoster(catalog,UNION,12);
        check(roster.join("a","example:rifleman").status()==Status.ACCEPTED,"join");
        check(roster.join("b","example:medic").status()==Status.ACCEPTED,"medic");
        check(roster.join("c","example:medic").status()==Status.ROLE_FULL,"role limit");
        check(roster.join("c","example:heavy_unit").status()==Status.UNIT_UNAVAILABLE,"foreign unit");
        roster.deploy("a");
        check(roster.select("a","example:heavy").status()==Status.PENDING,"pending change");
        check(roster.unit("a").equals("example:rifleman"),"unchanged in field");
        roster.undeploy("a");
        check(roster.deploy("a").status()==Status.ACCEPTED,"redeploy");
        check(roster.unit("a").equals("example:heavy"),"changed on redeploy");
        roster.select("a","example:medic");
        roster.undeploy("a");
        check(roster.deploy("a").status()==Status.ROLE_FULL,"full on redeploy");
        check(roster.unit("a").equals("example:heavy"),"old class kept");
        roster.leave("b");
        roster.undeploy("a");
        check(roster.deploy("a").status()==Status.ACCEPTED,"pending retry");
        check(roster.unit("a").equals("example:medic"),"retry applied");
        var small=new FactionRoster(catalog,UNION,1);
        small.join("a","example:rifleman");
        check(small.join("b","example:heavy").status()==Status.TEAM_FULL,"team limit");
    }

    private static void bots(FactionCatalog catalog) {
        var roster=new FactionRoster(catalog,UNION,12);
        var ids=roster.fillBots(12);
        check(ids.size()==12 && roster.size()==12,"filled");
        catalog.faction(UNION).limits().forEach((role,limit)->check(roster.count(role)==limit,"count "+role));
        check(ids.stream().filter(id->roster.unit(id).equals("example:rifle_unit")).count()==2,"weights");
        var joined=roster.join("player","example:medic");
        check(joined.status()==Status.ACCEPTED && ids.contains(joined.displacedBot()),"bot yields");
        check(roster.size()==12 && roster.count("example:medic")==1,"limits after displacement");
        check(roster.fillBots(12).isEmpty(),"already full");
    }

    private static void relations() {
        var relations=new FactionRelations();
        check(relations.get(UNION,COLLECTIVE)==Relation.NEUTRAL,"neutral default");
        relations.set(UNION,COLLECTIVE,Relation.HOSTILE);
        check(relations.get(COLLECTIVE,UNION)==Relation.HOSTILE,"symmetric");
        relations.set(COLLECTIVE,UNION,Relation.ALLIED);
        check(relations.get(UNION,COLLECTIVE)==Relation.ALLIED,"mutable");
        check(relations.get(UNION,UNION)==Relation.ALLIED,"self");
    }

    private static void validation() {
        var core=ExampleFactions.pack();
        fails("Missing pack",()->FactionCatalog.load(List.of(core),Set.of("other:pack")));
        fails("disabled pack",()->FactionCatalog.load(List.of(core),Set.of()).faction(UNION));
        var addon=FactionPackParser.parse("addon","""
                pack test:addon
                requires example:core
                faction test:guard name=Guard size=2 limits=example:rifleman*2 roster=example:rifleman*1
                """);
        check(FactionCatalog.load(List.of(core,addon),Set.of(core.id(),addon.id()))
                .faction("test:guard").size()==2,"external pack");
        fails("requires disabled pack",()->FactionCatalog.load(List.of(core,addon),Set.of(addon.id())));
        fails("requires missing pack",()->FactionCatalog.load(List.of(addon),Set.of(addon.id())));
        fails("Missing equipment",()->load("loadout test:x items=test:none*1"));
        fails("Duplicate equipment",()->load("equipment test:x slot=a\nequipment test:x slot=b"));
        fails("test:2: Unknown fields",()->load("equipment test:x slot=a typo=b"));
        var base="""
                treatment test:t kind=injury recoverable=true
                equipment test:e slot=primary
                loadout test:l items=test:e*1
                role test:r name=R
                unit test:u role=test:r loadout=test:l treatment=test:t
                """;
        fails("Impossible roster",()->load(base+"faction test:f name=F size=3 limits=test:r*2 roster=test:u*1"));
        fails("Impossible roster",()->load(base+"faction test:f name=F size=1 limits=test:r*2 roster=test:u*0"));
    }

    private static void adapter(FactionCatalog catalog) {
        var roles=List.of(new ConquestDefinition.Role("LEGACY",50));
        var legacy=new ConquestDefinition(new ConquestDefinition.Team("republic",roles),
                new ConquestDefinition.Team("cis",roles),List.of(new ConquestDefinition.Point("A",0,0,1)));
        check(SectorfallFactions.resolve(legacy,catalog,Optional.empty(),Map.of())==legacy,"legacy untouched");
        var match=new SectorfallFactions.Matchup(UNION,COLLECTIVE);
        var map=Map.of("example:rifleman","LEGACY");
        var normal=SectorfallFactions.resolve(legacy,catalog,Optional.of(match),map);
        var swapped=SectorfallFactions.resolve(legacy,catalog,Optional.of(match.swapped()),map);
        check(normal.first().roles().equals(swapped.second().roles()),"identity survives side swap");
        check(normal.first().id().equals("republic") && swapped.first().id().equals("republic"),"side keys");
        check(normal.points().equals(legacy.points()),"points");
        check(normal.first().roles().get(0).equals(new ConquestDefinition.Role("LEGACY",6)),"role mapping");
        check(match.swapped().faction(1).equals(UNION),"swapped faction");
        SectorfallFactions.resolve(legacy,catalog,
                Optional.of(new SectorfallFactions.Matchup(UNION,UNION)),Map.of());
    }

    private static void medical(FactionCatalog catalog) {
        check(Mode.DEFAULT==Mode.TACTICAL,"default mode");
        var organic=SectorfallFactions.care(catalog.treatment("example:rifleman"));
        var synthetic=SectorfallFactions.care(catalog.treatment("example:rifle_unit"));
        check(organic==Care.INJURY && synthetic==Care.REPAIR,"mixed profiles in one faction");
        var losses=new ArrayList<String>();
        var holder=new Life[1];
        var life=new Life("life-1",Mode.DEFAULT,synthetic,true,id->{ losses.add(id); holder[0].lose(); });
        holder[0]=life;
        check(life.incapacitate() && !life.recover(Care.INJURY),"wrong care");
        check(life.recover(Care.REPAIR) && life.state()==State.ACTIVE,"recovery");
        life.incapacitate();
        check(losses.isEmpty(),"incapacity is not loss");
        check(life.lose() && !life.lose() && !life.recover(Care.REPAIR),"final loss");
        check(losses.equals(List.of("life-1")),"exactly one notification");
        var casual=new Life("life-2",Mode.CASUAL,synthetic,true,losses::add);
        casual.incapacitate();
        check(casual.recover(Care.INJURY),"casual care");
        var fragile=new Life("life-3",Mode.SIMULATION,organic,false,losses::add);
        check(fragile.incapacitate() && fragile.state()==State.LOST && losses.size()==2,"unrecoverable");
    }

    private static void load(String body) {
        var pack=FactionPackParser.parse("test","pack test:pack\n"+body);
        FactionCatalog.load(List.of(pack),Set.of(pack.id()));
    }

    private static void fails(String expected,Runnable action) {
        try { action.run(); }
        catch(PackException error) {
            check(error.getMessage().contains(expected),"expected '"+expected+"', got: "+error.getMessage());
            return;
        }
        throw new AssertionError("Expected failure: "+expected);
    }

    private static void check(boolean condition,String message) {
        if(!condition)throw new AssertionError(message);
    }
}
