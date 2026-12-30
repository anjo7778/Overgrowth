package dev.sectorfall;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Read match state for the scoreboard, objective markers and command output. */
final class ConquestDisplay {
    private ConquestDisplay() {}

    static String status(Conquest r){
        StringBuilder out=new StringBuilder("§b"+r.rules.tickets(0)+"  ");
        for(int i=0;i<SectorfallField.COUNT;i++){
            out.append(r.rules.owner(i)==1?"§b":r.rules.owner(i)==2?"§6":"§f").append((char)('A'+i));
            if(r.contested(i))out.append("§c!");
            else if(r.rules.progress(i)!=0)out.append(r.rules.progress(i)>0?"§b":"§6").append(Math.abs(r.rules.progress(i))*100/r.settings.captureTicks()).append('%');
            out.append(' ');
        }
        if(r.settings.durationTicks()==0)return out+" §6"+r.rules.tickets(1)+" §f "+r.settings.length().label;
        int left=Math.max(0,(r.settings.durationTicks()-r.b.ticks)/20);
        return out+" §6"+r.rules.tickets(1)+" §f "+left/60+"m "+left%60+"s";
    }
    static String map(Conquest r){
        StringBuilder out=new StringBuilder(status(r));
        for(int i=0;i<SectorfallField.COUNT;i++)out.append("\n").append((char)('A'+i)).append("   ").append(BlockPos.containing(r.points[i]).toShortString());
        return out.toString();
    }
    static void announce(Conquest r,String msg){
        for(var p:r.b.level.players())if(p.distanceToSqr(r.points[3])<128*128 || r.rules.waiting(p.getUUID()))
            p.displayClientMessage(Component.literal(msg),false);
    }
    static void hud(Conquest r){
        String label=status(r);
        for(var p:r.b.level.players()){
            if(p.distanceToSqr(r.points[3])>128*128)continue;
            int closest=0;
            for(int i=1;i<SectorfallField.COUNT;i++)if(p.distanceToSqr(r.points[i])<p.distanceToSqr(r.points[closest]))closest=i;
            p.displayClientMessage(Component.literal(label+"   §f"+(char)('A'+closest)+" "+Math.round(Math.sqrt(p.distanceToSqr(r.points[closest])))+"m"),true);
            for(int i=0;i<SectorfallField.COUNT;i++){
                var c=r.points[i];
                var dust=Campaign.COLORS[r.rules.owner(i)];
                r.b.level.sendParticles(p,dust,true,c.x,c.y+3,c.z,18,.15,1.6,.15,0);
                if(p.distanceToSqr(c)>32*32)continue;
                for(int k=0;k<16;k++){
                    double a=Math.PI*k/8;
                    r.b.level.sendParticles(p,dust,true,c.x+Campaign.RADIUS*Math.cos(a),c.y+.2,c.z+Campaign.RADIUS*Math.sin(a),1,0,0,0,0);
                }
            }
        }
    }
}
