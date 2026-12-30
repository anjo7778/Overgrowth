package dev.sectorfall;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.*;
import static dev.sectorfall.FieldTest.*;

final class ConquestCheck {
    static final BlockPos CENTER=new BlockPos(0,-60,0);
    static int startTick,pausedAt;
    static volatile boolean menu,launched;
    static int menuStep,clientWait;
    static void press(net.minecraft.client.gui.screens.Screen screen,String label){
        for(var child:screen.children())if(child instanceof net.minecraft.client.gui.components.Button button
                && button.getMessage().getString().contains(label)){
            button.onPress();return;
        }
        throw new IllegalStateException("missing menu control "+label);
    }
    static void menu(net.minecraft.client.Minecraft mc){
        if(++clientWait>2400)throw new IllegalStateException("menu timeout");
        if(mc.getOverlay()!=null)return;
        if(menuStep==0){
            menuStep++;
            mc.level.disconnect();
            mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen());
        }else if(menuStep==1 && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen){
            int controls=mc.screen.children().size();
            check(controls>=7,"lost standard title controls");
            press(mc.screen,"Conquest");
            check(mc.screen instanceof ConquestMenu,"no Conquest menu");
            menuStep++;
        }else if(menuStep==2 && mc.screen instanceof ConquestMenu){
            press(mc.screen,"Back");menuStep++;
        }else if(menuStep==3 && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen){
            press(mc.screen,"Conquest");menuStep++;
        }else if(menuStep==4 && mc.screen instanceof ConquestMenu){
            press(mc.screen,"assault");
            launched=true;
            press(mc.screen,"Create new arena");menuStep++;
        }
    }
    static void verifyLaunch(net.minecraft.server.MinecraftServer server){
        if(!launched || server.getPlayerCount()!=1 || NAME.equals(server.getWorldData().getLevelName()))return;
        var p=server.getPlayerList().getPlayers().getFirst();
        var b=Battle.current(server.overworld());
        if(p.tickCount>640)throw new IllegalStateException("fresh arena did not start");
        if(b==null || b.round==null || b.ticks<2)return;
        check(b.round.currentRole(p.getUUID())==Conquest.Role.HEAVY && b.troops.size()==7 && b.bots.size()==8,"title roster");
        check(com.tacz.guns.api.item.IGun.getIGunOrNull(p.getInventory().getItem(0))!=null,"title player kit");
        check(b.level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY),"arena inventory");
        b.clear();
        log("PASS Conquest title setup, back, fresh flat world, heavy, weapon and 8v8");
        log("PASS");closing=true;
    }
    static void play(ServerPlayer p,Battle b){
        if(stage==15){TierCheck.tick(p,b);return;}
        if(stage>=13){profile(p,b);return;}
        int t=++phase;
        if(t==1){
            RuleCheck.run(b.level);
            marker=net.minecraft.world.entity.EntityType.COW.create(b.level);
            marker.moveTo(.5,-60,-37.5,0,0);marker.setNoAi(true);b.level.addFreshEntity(marker);
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(b.level,.5,-60,.5,0,0);
            command(p,"conquest 3");
            check(b.round==null && b.troops.isEmpty() && b.bots.isEmpty(),"invalid team size changed world");
            command(p,"conquest 8");
            var r=b.round;
            check(r!=null && b.troops.size()==8 && b.bots.size()==8,"small deployment");
            for(var f:b.troops)f.setNoAi(true);
            for(var f:b.bots)f.setNoAi(true);
            check(b.troops.stream().map(f->f.order).distinct().count()>=4,"distributed orders");
            check(b.bots.stream().anyMatch(f->r.rules.owner(f.order)==2) && b.bots.stream().anyMatch(f->r.rules.owner(f.order)!=2),"attack/guard");
            check(!r.safe(b.bots.getFirst().position().add(0,0,2),0),"spawn near enemy");
            check(!r.safe(b.troops.getFirst().position(),0),"occupied spawn");
            Arrays.fill(r.counts[1],1);
            check(r.spawn(0)==null,"no uncontested friendly points");
            r.tally();
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0),"sf class heavy");
            check(r.currentRole(p.getUUID())==Conquest.Role.HEAVY && b.troops.size()==7,"player cap");
            check(CampaignRules.participant(p)==b,"arena rules");
            r.deploy(p,Conquest.Role.MARKSMAN);
            check(r.currentRole(p.getUUID())==Conquest.Role.HEAVY,"class changed mid-life");
            p.setRespawnPosition(b.level.dimension(),CENTER,0,true,false);
            b.level.getGameRules().getRule(GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(true,p.server);
            p.hurt(p.damageSources().genericKill(),Float.MAX_VALUE);
            check(r.rules.waiting(p.getUUID()) && r.rules.tickets(0)==39,"player death ticket");
            log("PASS Conquest 8v8 roles, replacement, enemy clearance, occupied and lost spawns, casualty");
        }
        if(t<2)return;
        var r=b.round;
        check(r!=null,"round unloaded");
        if(startTick==0){
            if(!p.isAlive()){
                check(t<200,"waiting for respawn");return;
            }
            command(p,"join");
            check(r.currentRole(p.getUUID())==Conquest.Role.MARKSMAN && b.troops.size()==7,"respawn role or player cap");
            command(p,"leave");
            check(CampaignRules.participant(p)==null,"Conquest leave");
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(b.level,.5,-40,-30,0,31);
            for(int i=0;i<b.troops.size();i++)b.troops.get(i).teleportTo(-38,-60,-15+i);
            for(int i=0;i<b.bots.size();i++)b.bots.get(i).teleportTo(38,-60,-15+i);
            b.troops.getFirst().teleportTo(.5,-60,.5);
            b.bots.getFirst().teleportTo(2.5,-60,.5);
            startTick=t;return;
        }
        int dt=t-startTick;
        // Keep a single controlled pair on D while exercising normal server ticks.
        for(var f:b.troops)f.setNoAi(true);
        for(var f:b.bots)f.setNoAi(true);
        if(dt==10){
            check(r.contested(3) && r.rules.progress(3)==0,"contest");
            b.bots.getFirst().teleportTo(15.5,-60,.5);
        }
        if(dt==110){
            check(r.rules.owner(3)==1 && r.rules.tickets(1)<40,"capture and ticket bleed");
            b.troops.getFirst().teleportTo(-15.5,-60,.5);
            b.bots.getFirst().teleportTo(.5,-60,.5);
        }
        if(dt==180){
            check(r.rules.owner(3)==2,"recapture");
            command(p,"pause");

            for(int n=r.rules.tickets(0)-1;n>0;n--)r.rules.casualty(0);
            pausedAt=((b.ticks/40)+1)*40-1;
            b.ticks=pausedAt;
        }
        if(dt==185){
            check(b.ticks==pausedAt && r.rules.tickets(0)==1,"paused bleed");command(p,"resume");
        }
        if(dt==186){
            check(b.lastOutcome==2 && r.rules.tickets(0)==0 && b.projectiles.isEmpty(),"ticket victory");
            command(p,"rematch");
            check(b.round!=null && b.round.settings.equals(r.settings) && b.round.rules!=r.rules && b.troops.size()==8 && b.round.rules.tickets(0)==40 && b.ticks==0,"rematch");
            for(int n=b.round.rules.tickets(1);n>0;n--)b.round.rules.casualty(1);
        }
        if(dt==187){
            check(b.lastOutcome==1,"trooper win");
            command(p,"rematch");b.ticks=b.round.settings.durationTicks()-1;
        }
        if(dt==188){
            check(b.lastOutcome==3,"timed draw");
            command(p,"clear");clean(b);
            log("PASS Conquest respawn, contest, capture, bleed, recapture, pause, both wins, rematches, draw and clear");
            stage=13;phase=0;
        }
    }
    static void clean(Battle b){
        check(b.round==null && b.bots.isEmpty() && b.troops.isEmpty() && b.bodies.isEmpty() && b.projectiles.isEmpty()
            && b.enlisted.isEmpty() && b.reserves.isEmpty() && !b.campaign.active() && marker.isAlive(),"Conquest cleanup");
    }
    static int minLive, maxSpread;
    static void profile(ServerPlayer p,Battle b){
        int t=++phase;
        boolean dense=stage==14;
        String mode=dense?"concentrated":"dispersed";
        if(t==1){
            Meter.tuned=true;
            command(p,"conquest 100");
            var r=b.round;
            check(r!=null && b.troops.size()==100 && b.bots.size()==100,"100v100 start");
            check(b.troops.stream().map(f->f.order).distinct().count()>=5,"100v100 distribution");
            for(var a:b.troops)for(var d:b.bots)check(a.distanceToSqr(d)>=256,"unsafe deployment");
            if(!dense){
                p.setGameMode(GameType.SURVIVAL);
                command(p,"join");
                check(r.active(p) && b.troops.size()==99 && b.bots.size()==100,"100 including player");
                command(p,"leave");p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(b.level,.5,-40,-30,0,31);
                check(r.refill(0,1)==1,"restore observer slot");
            }else for(int s=0;s<2;s++)for(int i=0;i<100;i++)
                r.side(s).get(i).teleportTo(.5+(s==0?-1:1)*(9+1.7*(i/10)),-60,-8+1.7*(i%10));
            command(p,"pause");
        }
        if(t==41){
            command(p,"resume");
            frames.clear();times.clear();display="";minLive=200;maxSpread=0;
            heapStart=heapPeak=heap();Meter.reset();Meter.sampling=true;
            began=System.nanoTime();active=true;
        }
        if(t>41 && t<=241){
            var server=b.level.getServer();
            times.add(server.getTickTimesNanos()[Math.floorMod(server.getTickCount()-1,100)]);
            heapPeak=Math.max(heapPeak,heap());
            minLive=Math.min(minLive,b.troops.size()+b.bots.size());
            int n=0;
            for(int i=0;i<7;i++)if(b.round.counts[0][i]+b.round.counts[1][i]>0)n++;
            maxSpread=Math.max(n,maxSpread);
            check(b.troops.size()<=100 && b.bots.size()<=100 && b.lastOutcome==0,"unexpected size or early finish");
        }
        if(t==241){
            active=false;Meter.sampling=false;
            double sec=(System.nanoTime()-began)/1e9;
            var f=new ArrayList<>(frames);Collections.sort(f);Collections.sort(times);
            check(f.size()>1 && Meter.draws>0 && b.shots>0 && (dense || maxSpread>=5),"missing Conquest render, combat or spread");
            check(times.size()==200 && times.get(199)>0 && sec>0 && Double.isFinite(sec)
                && minLive>0 && heapStart>0 && heapPeak>=heapStart && f.get(0)>0 && display.contains("1920x1080"),
                "invalid 1080p timing or heap sample");
            log(String.format(Locale.ROOT,"CONQUEST %s proxy %s start=100+100 end=%d+%d min=%d points=%d shots=%d fps=%.2f p50=%.1f p95=%.1f p99=%.1f tps=%.2f mspt=%.2f tick95=%.1f heapMiB=%d/%d/%d",
                mode,display,b.troops.size(),b.bots.size(),minLive,maxSpread,b.shots,f.size()/sec,
                f.get(f.size()/2)/1e6,f.get((int)(f.size()*.95))/1e6,f.get((int)(f.size()*.99))/1e6,200/sec,
                times.stream().mapToLong(Long::longValue).average().orElseThrow()/1e6,times.get(189)/1e6,heapStart,heapPeak,heap()));
            command(p,"clear");
        }
        if(t==275){
            clean(b);log("PASS Conquest "+mode+" cleanup heapMiB="+heap());
            phase=0;
            stage++;
        }
    }
}
