package dev.sectorfall;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Single-use handoff for a newly created integrated world. No multiplayer or save-file channel. */
final class ConquestLaunch {
    private record Launch(String world,int size,Conquest.Role role,Conquest.Brain brain,ConquestSettings.Length length){}
    private static volatile Launch pending;

    // Immutable view across the integrated server/client boundary. Only the server mutates a round.
    record Prompt(java.util.UUID user,int outcome,int blue,int orange,int size,Conquest.Role role,boolean waiting){}
    static volatile Prompt prompt;
    static void close(Conquest r){
        var view=prompt;
        if(view!=null && r!=null && view.user.equals(r.host))prompt=null;
    }
    static void show(Conquest r,net.minecraft.server.level.ServerPlayer p,boolean waiting){
        if(!r.local(p))return;
        prompt=new Prompt(r.host,r.b.lastOutcome,r.rules.tickets(0),r.rules.tickets(1),r.settings.teamSize(),
            waiting?r.queued:r.next.getOrDefault(r.host,Conquest.Role.ASSAULT),waiting);
    }
    static void retry(Conquest r){
        var p=r.b.level.getServer().getPlayerList().getPlayer(r.host);
        if(p!=null && r.local(p) && r.rules.waiting(r.host) && p.isAlive() && p.level()==r.b.level)
            r.deploy(p,r.queued);
    }
    static void select(net.minecraft.server.MinecraftServer server,Prompt view,Conquest.Role choice){
        if(!server.isSingleplayer() || prompt!=view || choice==null)return;
        var p=server.getPlayerList().getPlayer(view.user);
        var b=Battle.current(server.overworld());
        if(p==null || !p.isAlive() || b==null || p.level()!=b.level || b.round==null || !b.round.local(p)
                || b.lastOutcome!=view.outcome)return;
        var r=b.round;
        if(view.outcome!=0){
            if(!r.loaded()){p.sendSystemMessage(Component.literal("Waiting for the field to load."));return;}
            for(var point:r.points)if(!r.floor(net.minecraft.core.BlockPos.containing(point))){
                p.sendSystemMessage(Component.literal("The field is blocked. Clear the capture points first."));return;
            }
            b.clear();
            try{
                Conquest.start(b,r.origin,r.rules.rematch(),r.brain);
                b.round.bindHost(p);
                p.setHealth(p.getMaxHealth());p.clearFire();
                p.sendSystemMessage(Component.literal(b.round.deploy(p,choice)));
            }catch(IllegalArgumentException|IllegalStateException ex){
                p.sendSystemMessage(Component.literal(ex.getMessage()));
            }
        }else if(r.rules.waiting(view.user) && !view.waiting){
            r.deploy(p,choice);
            if(r.rules.waiting(view.user)){r.queued=choice;show(r,p,true);}
        }
    }

    static void request(String name,int size,Conquest.Role role,Conquest.Brain brain,ConquestSettings.Length length){
        prompt=null;
        pending=new Launch(name,size,role,brain,length);
    }
    static void prepare(ServerTickEvent.Post event){
        var request=pending;
        if(request==null)return;
        var server=event.getServer();
        if(!server.isSingleplayer() || !server.getWorldData().getLevelName().equals(request.world) || server.getPlayerCount()!=1)return;
        var p=server.getPlayerList().getPlayers().getFirst();
        var level=server.overworld();
        var pos=p.blockPosition();
        if(p.tickCount<20)return;
        if(!p.onGround() || !level.hasChunksAt(pos.offset(-54,0,-40),pos.offset(54,0,40))){
            if(p.tickCount>600){
                pending=null;p.sendSystemMessage(Component.literal("Move to loaded, level ground and run /og conquest "+request.size));
            }
            return;
        }
        pending=null;
        try{
            var b=Battle.get(level);
            Conquest.start(b,pos,new ConquestRules(SectorfallField.OPENING,ConquestSettings.forLength(request.size,request.length)),request.brain);
            b.round.bindHost(p);
            p.sendSystemMessage(Component.literal(b.round.deploy(p,request.role)));
        }catch(IllegalArgumentException|IllegalStateException ex){
            p.sendSystemMessage(Component.literal(ex.getMessage()));
        }
    }
}
