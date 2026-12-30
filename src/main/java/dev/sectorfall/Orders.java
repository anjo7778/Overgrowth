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
            .executes(c->msg(c,"/og battle|hold|front|city 10 40 · sector · spawn humans|droids N · stats · kit · join · leave · pause · resume · clear · effects on|off · corpses N · lifetime seconds · particles N"));
        for(String mode:new String[]{"hold","front","city"}) root.then(literal(mode)
            .then(argument("humans",IntegerArgumentType.integer(1,Battle.LIMIT))
            .then(argument("droids",IntegerArgumentType.integer(1,Battle.LIMIT)).executes(c->{
                var battle=b(c);var s=c.getSource();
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
    private static int spawn(CommandContext<CommandSourceStack> c,int humans,int bots,boolean fresh) {
        var b=b(c);
        if(b.campaign.active())return failed(c,"Use /og clear to end the sector match first.");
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
