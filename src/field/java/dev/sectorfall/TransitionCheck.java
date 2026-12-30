package dev.sectorfall;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import static dev.sectorfall.FieldTest.*;

/** Separate disposable client, stock dependencies, no profiles or private art. */
final class TransitionCheck {
    static final boolean enabled="true".equals(System.getenv("SECTORFALL_TRANSITIONS"));
    static int t,exitAt,backAt,clearAt;
    static volatile boolean seen,hidden,returned,cleared;
    static volatile int observe;
    static Vec3 center;
    static CampaignRules.Reserve reserve;

    static void menu(Minecraft mc){
        var title=mc.screen;
        ConquestCheck.press(title,"Conquest");
        var screen=(ConquestMenu)mc.screen;
        // Actual layout widgets at logical resolutions, independent of window pixel size.
        for(var size:new int[][]{{320,240},{480,270},{640,360},{960,540},{1920,1080}}){
            int w=size[0],h=size[1];
            screen.resize(mc,w,h);
            var buttons=screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
            check(buttons.size()==6,"setup controls");
            for(var a:buttons){
                check(a.getX()>=0 && a.getY()>=0 && a.getX()+a.getWidth()<=w && a.getY()+a.getHeight()<=h,"clipped button");
                for(var b:buttons)if(a!=b)check(a.getX()+a.getWidth()<=b.getX() || b.getX()+b.getWidth()<=a.getX()
                    || a.getY()+a.getHeight()<=b.getY() || b.getY()+b.getHeight()<=a.getY(),"overlapping buttons");
            }
            for(String label:new String[]{"50 vs 50","100 vs 100","8 vs 8","25 vs 25","assault","heavy","marksman","AI · RC12","AI · Coordinated","Standard ~15 min","Extended ~30 min","Marathon ~60 min","Quick ~5 min","Legacy RC12"}){
                var b=buttons.stream().filter(v->v.getMessage().getString().equals(label)).findFirst().orElseThrow();
                check(mc.font.width(b.getMessage())+8<=b.getWidth(),"clipped option");
                ConquestCheck.press(screen,label);
            }
            log("PASS setup widgets "+w+"x"+h+" four sizes three classes");
        }
        ConquestCheck.press(screen,"Back");
        check(mc.screen==title,"title lost");
    }
    static void client(Minecraft mc){
        boolean hud=mc.player.getPersistentData().contains(CampaignRules.HUD);
        switch(observe){
            case 1->{if(hud)seen=true;}
            case 2->{if(!hud)hidden=true;}
            case 3->{if(hud)returned=true;}
            case 4->{if(!hud)cleared=true;}
        }
    }
    // Simulate a moving sprint on the server just before the real post-tick handler.
    // The field client owns the only player in a newly created, disposable world.
    static void input(ServerPlayer p){
        if(t<10 || t>=170 || center==null)return;
        p.setPos(center.x+((t&1)==0?.14:-.14),center.y,center.z);
        p.setSprinting(true);
    }
    static void tick(ServerPlayer p,Battle b){
        check(++t<550,"transition timeout stage "+observe);
        if(t==1){
            p.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
            b.level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false,p.server);
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(b.level,.5,-60,.5,0,0);
            command(p,"hold 1 1");
            check(b.campaign.active(),"missing hold arena");
            command(p,"join");
            command(p,"pause");
            center=b.campaign.center(1);
            p.teleportTo(b.level,center.x,center.y,center.z,0,0);
            p.getFoodData().setFoodLevel(0);
            observe=1;
        }
        if(t==10){
            reserve=b.reserves.get(p.getUUID());
            check(reserve!=null && reserve.value==160 && CampaignRules.participant(p)==b,"stamina setup");
        }
        if(t>10 && t<=170){
            check(reserve.value==170-t && p.getFoodData().getFoodLevel()==0,"drain or food at "+t+" reserve="+reserve.value);
        }
        if(t==170){
            check(seen && reserve.tired && !p.isSprinting(),"exhaustion or display");
            check(CampaignRules.arena(b.level,center.x+72,center.y,center.z)==b
                && CampaignRules.arena(b.level,center.x+72.01,center.y,center.z)==null,"horizontal boundary");
            check(CampaignRules.arena(b.level,center.x,center.y+32,center.z)==b
                && CampaignRules.arena(b.level,center.x,center.y+32.01,center.z)==null,"vertical boundary");
            p.setNoGravity(true);p.setDeltaMovement(Vec3.ZERO);
            p.teleportTo(b.level,center.x,center.y+48,center.z,0,0);
            check(CampaignRules.participant(p)==null,"outside eligibility");
            exitAt=t;observe=2;
        }
        if(observe==2 && t>exitAt){
            check(reserve.value==0 && reserve.tired && CampaignRules.participant(p)==null,"outside stamina refill");
            if(hidden && t>=exitAt+5){
                p.getFoodData().setFoodLevel(9);
                p.teleportTo(b.level,center.x,center.y,center.z,0,0);
                p.setNoGravity(false);p.fallDistance=0;
                check(CampaignRules.participant(p)==b,"reentry");
                backAt=t;observe=3;
            }
        }
        if(observe==3 && t>backAt){
            check(b.reserves.get(p.getUUID())==reserve && reserve.value>0 && reserve.value<=2*(t-backAt),"reentry refill");
            check(p.getFoodData().getFoodLevel()==9,"new food snapshot");
            if(returned && !reserve.tired && t>=backAt+22){
                check(reserve.value>=40,"early sprint unlock");
                command(p,"clear");observe=4;clearAt=t;
            }
        }
        if(observe==4 && t>=clearAt+5 && cleared){
            check(b.reserves.isEmpty() && CampaignRules.participant(p)==null && p.getFoodData().getFoodLevel()==9,"clear");
            log("PASS transition sprintTicks=160 outsideTicks="+(backAt-exitAt)+" recoveryTicks="+(clearAt-backAt)
                +" food=0/9 HUD=on/off/on/off reserve=preserved");
            log("PASS");closing=true;
        }
    }
}
