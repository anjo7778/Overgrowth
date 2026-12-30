package dev.sectorfall;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Single-use handoff for a newly created integrated world. No multiplayer or save-file channel. */
final class ConquestLaunch {
    private record Launch(String world,int size,Conquest.Role role){}
    private static volatile Launch pending;

    static void request(String name,int size,Conquest.Role role){
        pending=new Launch(name,size,role);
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
            Conquest.start(b,pos,ConquestSettings.standard(request.size));
            p.sendSystemMessage(Component.literal(b.round.deploy(p,request.role)));
        }catch(IllegalArgumentException|IllegalStateException ex){
            p.sendSystemMessage(Component.literal(ex.getMessage()));
        }
    }
}
