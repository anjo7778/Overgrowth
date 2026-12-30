package dev.sectorfall;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;

final class Orders {
    static void register(CommandDispatcher<CommandSourceStack> d) {
        var root=literal("og").requires(s->s.hasPermission(2))
            .executes(c->msg(c,"/og conquest [perTeam] · rematch · /sf join|class|leave|points · /og battle|hold|front|city 10 40 · sector · spawn humans|droids N · stats · kit · join · leave · pause · resume · clear · effects on|off · corpses N · lifetime seconds · particles N"));
        root.then(literal("conquest")
            .executes(c->conquest(c,SectorfallField.DEFAULT_TEAM_SIZE))
            .then(argument("perTeam",IntegerArgumentType.integer(ConquestSettings.MIN_TEAM,ConquestSettings.MAX_TEAM))
                .executes(c->conquest(c,getInteger(c,"perTeam")))
                .then(literal("squads").executes(c->conquest(c,getInteger(c,"perTeam"),Conquest.Brain.SQUADS)))
                .then(literal("coordinated").executes(c->conquest(c,getInteger(c,"perTeam"),Conquest.Brain.COORDINATED)))
                .then(literal("rc12").executes(c->conquest(c,getInteger(c,"perTeam"),Conquest.Brain.RC12)))));
        root.then(literal("rematch").executes(c->{
            var b=b(c);var prev=b.round;
            if(prev==null || b.lastOutcome==0)return failed(c,"Finish a Conquest round first.");
            b.clear();
            try{Conquest.start(b,prev.origin,prev.rules.rematch(),prev.brain);return msg(c,b.round.map());}
            catch(IllegalArgumentException|IllegalStateException ex){return failed(c,ex.getMessage());}
        }));
        var player=literal("sf").executes(c->msg(c,"/sf join · class assault|heavy|marksman · points · leave"));
        player.then(literal("points").executes(c->b(c).round==null?failed(c,"No Conquest round."):msg(c,b(c).round.map())));
        for(String action:new String[]{"join","leave"})player.then(literal(action).executes(c->participate(c,action,null)));
        var roles=literal("class");
        for(var role:Conquest.Role.values())roles.then(literal(role.name().toLowerCase(java.util.Locale.ROOT))
            .executes(c->participate(c,"join",role)));
        d.register(player.then(roles));
        for(String mode:new String[]{"hold","front","city"}) root.then(literal(mode)
            .then(argument("humans",IntegerArgumentType.integer(1,Battle.LIMIT))
            .then(argument("droids",IntegerArgumentType.integer(1,Battle.LIMIT)).executes(c->{
                var battle=b(c);var s=c.getSource();
                if(battle.round!=null)return failed(c,"Clear Conquest first.");
                try{
                    battle.campaign.start(battle,mode,net.minecraft.core.BlockPos.containing(s.getPosition()),
                        Direction.fromYRot(s.getRotation().y),getInteger(c,"humans"),getInteger(c,"droids"),
                        s.getEntity()==null?null:s.getEntity().getUUID());
                    return msg(c,(mode.equals("hold")?"Capture the ring 25 blocks ahead. ":"Take B, then the enemy base. Hold all three for 5s. ")+battle.campaign.status());
                }catch(IllegalArgumentException|IllegalStateException ex){return failed(c,ex.getMessage());}
            }))));
        root.then(literal("sector").executes(c->{
            var match=b(c).campaign;
            if(!match.active())return failed(c,"No active sector.");
            msg(c,match.status()+" · Center "+match.point(1).toShortString()+(b(c).reload?" · Use /og resume or /og clear":""));
            return match.owners[1];
        }));
        root.then(literal("battle").then(argument("humans",IntegerArgumentType.integer(1,Battle.LIMIT))
            .then(argument("droids",IntegerArgumentType.integer(1,Battle.LIMIT))
            .executes(c->spawn(c,getInteger(c,"humans"),getInteger(c,"droids"),true)))));
        root.then(literal("result").executes(c->{
            msg(c,b(c).stats());
            return b(c).lastOutcome;
        }));
        var spawn=literal("spawn");
        for (String name:new String[]{"humans","droids"}) {
            spawn.then(literal(name).then(argument("n",IntegerArgumentType.integer(1,Battle.LIMIT))
                    .executes(c->spawn(c,name.equals("humans")?getInteger(c,"n"):0,name.equals("droids")?getInteger(c,"n"):0,false))));
        }
        root.then(spawn);
        root.then(literal("stats").executes(c->msg(c,b(c).stats()+" · "+b(c).fired.size()+" shooters · "+b(c).bodies.size()+" bodies")));
        root.then(literal("clear").executes(c->{b(c).clear();return msg(c,"Battle cleared.");}));
        for (String action:new String[]{"pause","resume"}) root.then(literal(action).executes(c->{
            var battle=b(c);
            if(battle.lastOutcome!=0)return failed(c,"Match finished. Use /og clear.");
            if(action.equals("resume")){
                var e=c.getSource().getEntity();
                try{battle.campaign.restore(battle,e==null?null:e.getUUID());}
                catch(IllegalArgumentException|IllegalStateException ex){return failed(c,ex.getMessage());}
            }
            battle.pause(action.equals("pause"));return msg(c,battle.paused?"Battle paused.":"Battle resumed.");
        }));
        for (String action:new String[]{"join","leave"}) root.then(literal(action).executes(c->{
            if(b(c).round!=null)return participate(c,action,null);
            var id=c.getSource().getPlayerOrException().getUUID();
            if(action.equals("join")) {
                b(c).enlisted.add(id);
                return msg(c,"Joined troopers. Droids target Survival and Adventure players. /og leave to withdraw.");
            }
            b(c).enlisted.remove(id);
            CampaignRules.leave(c.getSource().getPlayerOrException(),true);
            return msg(c,"Withdrawn.");
        }));
        root.then(literal("kit").executes(c->{
            var p=c.getSource().getPlayerOrException();
            net.minecraft.world.item.ItemStack gun;
            try {gun=Armory.issue(p.registryAccess(),false);}
            catch(IllegalArgumentException e){return failed(c,e.getMessage());}
            var ammo=Armory.ammo(gun,48);
            if(!p.addItem(gun))return failed(c,"Make room in your inventory first.");
            if(!p.addItem(ammo))p.drop(ammo,false);
            return msg(c,"Trooper kit issued. Use /og join to enlist.");
        }));
        var gear=literal("gear");
        for(String faction:new String[]{"troopers","droids"}){
            var team=literal(faction);
            for(String choice:new String[]{"full","helmet","armor","body"}){
                team.then(literal(choice).executes(c->{
                    var battle=b(c);
                    boolean bot=faction.equals("droids");
                    int mask=switch(choice){
                        case "full"->Fighter.FULL;
                        case "helmet"->Fighter.HELMET|Fighter.BODY;
                        case "armor"->Fighter.ARMOR|Fighter.BODY;
                        default->Fighter.BODY;
                    };
                    battle.layers[bot?1:0]=mask;
                    for(var unit:bot?battle.bots:battle.troops)unit.gear(mask);
                    return msg(c,"V6 appearance for "+faction+" = "+choice+". Combat equipment unchanged.");
                }));
            }
            gear.then(team);
        }
        root.then(gear);
        root.then(literal("effects")
                .then(literal("on").executes(c->{b(c).effects=true;return msg(c,"Impact effects on.");}))
                .then(literal("off").executes(c->{b(c).effects=false;return msg(c,"Impact effects off.");})));
        root.then(literal("corpses").then(argument("n",IntegerArgumentType.integer(0,100)).executes(c->{
            b(c).corpseCap=getInteger(c,"n"); b(c).trim();return msg(c,"Body cap "+b(c).corpseCap);
        })));
        root.then(literal("lifetime").then(argument("seconds",IntegerArgumentType.integer(1,30)).executes(c->{
            b(c).corpseTicks=getInteger(c,"seconds")*20;return msg(c,"Body lifetime set for future casualties.");
        })));
        root.then(literal("particles").then(argument("n",IntegerArgumentType.integer(0,64)).executes(c->{
            b(c).effectCap=getInteger(c,"n");return msg(c,"Impact groups per tick "+b(c).effectCap);
        })));
        d.register(root);
    }
    private static int conquest(CommandContext<CommandSourceStack> c,int size){
        return conquest(c,size,Conquest.Brain.RC12);
    }
    private static int conquest(CommandContext<CommandSourceStack> c,int size,Conquest.Brain brain){
        try{
            var match=b(c);
            Conquest.start(match,net.minecraft.core.BlockPos.containing(c.getSource().getPosition()),SectorfallField.newRound(ConquestSettings.standard(size)),brain);
            return msg(c,match.round.map());
        }catch(IllegalArgumentException|IllegalStateException ex){return failed(c,ex.getMessage());}
    }
    private static int participate(CommandContext<CommandSourceStack> c,String action,Conquest.Role role)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var r=b(c).round;
        if(r==null)return failed(c,"No Conquest round.");
        var p=c.getSource().getPlayerOrException();
        if(action.equals("leave")){r.leave(p);return msg(c,"Withdrawn.");}
        return msg(c,r.deploy(p,role==null?r.next.getOrDefault(p.getUUID(),Conquest.Role.ASSAULT):role));
    }
    private static int spawn(CommandContext<CommandSourceStack> c,int humans,int bots,boolean fresh) {
        var b=b(c);
        if(b.round!=null || b.campaign.active())return failed(c,"Use /og clear to end the sector match first.");
        if(fresh && (!b.bots.isEmpty()||!b.troops.isEmpty()||b.ticks!=0))return failed(c,"Use /og clear before a new battle.");
        var s=c.getSource();
        try {
            b.spawn(s.getPosition(),Direction.fromYRot(s.getRotation().y),humans,bots,s.getEntity()==null?null:s.getEntity().getUUID());
            return msg(c,b.stats()+" · "+Armory.id(false)+" / "+Armory.id(true));
        } catch(IllegalArgumentException | IllegalStateException e){return failed(c,e.getMessage());}
    }
    private static Battle b(CommandContext<CommandSourceStack> c){return Battle.get(c.getSource().getLevel());}
    private static int msg(CommandContext<CommandSourceStack> c,String s){c.getSource().sendSuccess(()->Component.literal(s),false);return 1;}
    private static int failed(CommandContext<CommandSourceStack> c,String s){c.getSource().sendFailure(Component.literal(s));return 0;}
}
