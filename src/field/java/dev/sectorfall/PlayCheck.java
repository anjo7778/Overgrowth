package dev.sectorfall;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static dev.sectorfall.FieldTest.*;
import static dev.sectorfall.ConquestCheck.press;

/** Menu-driven path in disposable worlds. No outcome, roster or score injection in the main match. */
final class PlayCheck {
    static final boolean enabled="true".equals(System.getenv("SECTORFALL_PLAY"));
    static final boolean solo=System.getenv("SF_SOLO")!=null;
    static final int teamSize=Integer.parseInt(System.getenv().getOrDefault("SF_SOLO","50"));
    static final EnumSet<Conquest.Role> allyFire=EnumSet.noneOf(Conquest.Role.class);
    static volatile int liveTick;
    static int frozenAt;
    static long pauseStart;
    static volatile boolean resumed;
    static boolean pausing;
    static boolean pauseCheck(Minecraft mc){
        if(!solo || resumed || step!=Step.PLAY || liveTick<25)return false;
        if(!pausing){
            if(mc.screen!=null || mc.player==null || !mc.player.isAlive())return false;
            check(mc.hasSingleplayerServer() && !mc.getSingleplayerServer().isPublished(),"not private singleplayer");
            pausing=true;mc.options.keyUp.setDown(false);mc.pauseGame(false);return true;
        }
        check(mc.screen instanceof PauseScreen,"pause screen");
        if(!mc.isPaused())return true;
        long now=System.nanoTime();
        if(pauseStart==0 || now-pauseStart<500_000_000L){
            if(pauseStart==0)pauseStart=now;
            frozenAt=liveTick;return true;
        }
        check(liveTick==frozenAt,"integrated battle ran through pause");
        if(now-pauseStart>=2_000_000_000L){
            resumed=true;mc.screen.onClose();
            log("PASS solo pause held at "+frozenAt+" for at least 1.5s");
        }
        return true;
    }
    enum Step { TITLE, PLAY, QUIT, REOPEN, SAVED, BACK, LARGE, LARGE_PLAY, END }
    static volatile Step step=Step.TITLE;
    static volatile String save;
    static volatile Vec3 target;
    static volatile boolean resultSeen;
    static Conquest previous;
    static ConquestLaunch.Prompt clicked;
    static int clientTicks,slow,waiting,respawnClicks,deployClicks,spread,seenPoints;
    static boolean death,redeployed,capture,largeChecked;
    static int initialTickets,changes;
    static int playerDeaths;
    static boolean wasWaiting;
    static void account(Conquest r,ServerPlayer p){
        boolean waitingNow=r.rules.waiting(p.getUUID());
        if(waitingNow && !wasWaiting)playerDeaths++;
        wasWaiting=waitingNow;
    }
    static final int[] owners={1,0,0,0,0,0,2};
    static void client(Minecraft mc){
        check(++clientTicks<(solo?100000:23000),"client timeout "+step+" "+mc.screen);
        if(mc.getOverlay()!=null || pauseCheck(mc))return;
        if(mc.screen instanceof TitleScreen){
            if(++slow<15)return;
            slow=0;
            if(step==Step.TITLE || step==Step.LARGE){
                boolean big=step==Step.LARGE;
                if(!big)log("PLAY Sodium renderer="+org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER)
                    +" size="+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight());
                press(mc.screen,"Conquest");
                check(mc.screen instanceof ConquestMenu,"setup");
                if(solo){
                    if(teamSize==100){press(mc.screen,"50 vs 50");press(mc.screen,"AI · RC12");}
                    press(mc.screen,"assault");
                }else if(big)press(mc.screen,"50 vs 50");
                else {press(mc.screen,"AI · RC12");press(mc.screen,"assault");}
                if(!solo && !big)for(String mode:new String[]{"Standard ~15 min","Extended ~30 min","Marathon ~60 min"})press(mc.screen,mode);
                log("PASS length menu "+(solo?teamSize+" Standard":big?"100 Standard":"50 Quick"));
                step=big?Step.LARGE_PLAY:Step.PLAY;
                press(mc.screen,"Create new arena");
                log("PLAY menu "+(solo?teamSize+" heavy":big?"100 assault":"default heavy"));
            }else if(step==Step.REOPEN){
                check(ConquestLaunch.prompt==null,"stale prompt");
                step=Step.SAVED;
                mc.createWorldOpenFlows().openWorld(save,()->{log("FAIL saved arena");closing=true;});
            }else if(step==Step.END){
                check(ConquestLaunch.prompt==null && mc.level==null,"exit leaked state");
                log("PASS player path returned to title, respawnClicks="+respawnClicks+" deployClicks="+deployClicks);
                if(solo)log("PASS solo Standard "+teamSize+" exit and reload");
                else check(PressureCheck.index==10 && PressureCheck.failures.isEmpty(),"pressure failures "+PressureCheck.failures);
                log("PASS");closing=true;
            }
            return;
        }
        if(step==Step.BACK && mc.level!=null && mc.screen==null){
            step=solo?Step.END:Step.LARGE;mc.level.disconnect();mc.disconnect(new TitleScreen());return;
        }
        if(step==Step.QUIT && mc.level!=null){
            if(mc.screen==null){mc.pauseGame(false);return;}
            if(mc.screen instanceof PauseScreen){
                for(var child:mc.screen.children())if(child instanceof Button b && b.active
                    && b.getMessage().getString().toLowerCase(Locale.ROOT).contains("quit")){
                    step=Step.REOPEN;b.onPress();log("PASS player quit through pause screen");return;
                }
            }
        }
        if(step!=Step.PLAY && step!=Step.LARGE_PLAY)return;
        if(mc.screen instanceof DeathScreen){
            for(var child:mc.screen.children())if(child instanceof Button b && b.active
                    && b.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("deathScreen.respawn").getString())){
                respawnClicks++;b.onPress();return;
            }
            return;
        }
        if(mc.screen instanceof ConquestRoundScreen screen && screen.view!=clicked){
            var view=screen.view;
            clicked=view;
            if(step==Step.LARGE_PLAY){
                step=Step.END;press(screen,"Exit arena");log("PASS large arena exit button");return;
            }
            if(view.waiting()){log("PLAY waiting on safe friendly point");return;}
            if(view.outcome()!=0){
                check(view.size()==teamSize && view.outcome()>=1 && view.outcome()<=3,"result screen");
                resultSeen=true;log("PLAY displayed "+screen.getTitle().getString()+" "+view.blue()+"/"+view.orange());
                press(screen,"Rematch");return;
            }
            if(deployClicks++==0)press(screen,"heavy");
            press(screen,"Deploy");
        }
        if(mc.player!=null && step==Step.PLAY){
            Vec3 goal=target;
            boolean move=mc.screen==null && mc.player.isAlive() && goal!=null && mc.player.position().distanceToSqr(goal)>6;
            if(move){
                Vec3 dir=goal.subtract(mc.player.position());
                mc.player.setYRot((float)Math.toDegrees(Math.atan2(-dir.x,dir.z)));
                mc.player.setXRot(0);
            }
            mc.options.keyUp.setDown(move);
        }
    }
    static void checkTeam(Conquest r,ServerPlayer p,int n,Conquest.Role role){
        var b=r.b;
        check(r.command==null && r.brain==((solo?n==100:n==50)?Conquest.Brain.SQUADS:Conquest.Brain.RC12),"brain selection or rematch");
        check(r.side(0).stream().allMatch(unit->(unit.team!=null && unit.cover!=null)==r.usesSquads()),"squad activation");
        check(r.heldChunkCount()>0 && r.local(p) && r.active(p) && r.settings.teamSize()==n && r.currentRole(p.getUUID())==role,"title role");
        check(b.troops.size()==n-1 && b.bots.size()==n && r.rules.playerCount(0)==1,"player-inclusive cap");
        check(r.points.length==7 && new HashSet<>(Arrays.asList(r.points)).size()==7,"objectives");
        for(int i=0;i<7;i++)check(r.rules.owner(i)==(i==0?1:i==6?2:0),"opening sector "+i);
        var length=!solo && n==50?ConquestSettings.Length.QUICK:ConquestSettings.Length.STANDARD;
        check(r.settings.equals(ConquestSettings.forLength(n,length)) && r.settings.durationTicks()==0,"effective setup");
        for(int side=0;side<2;side++)check(r.rules.tickets(side)==r.settings.startingTickets() &&
                r.rules.controlSpent(side)==0 && r.rules.casualtySpent(side)==0,"initial state");
        check(com.tacz.guns.api.item.IGun.getIGunOrNull(p.getMainHandItem())!=null,"equipped player kit");
        for(int s=0;s<2;s++){
            Map<Integer,Integer> orders=new HashMap<>(),sizes=new HashMap<>();
            for(var unit:r.side(s)){
                check(unit.squad>0 && unit.order>=0 && unit.order<7,"missing order");
                Integer prior=orders.put(unit.squad,unit.order);
                check(prior==null || prior==unit.order,"split group");
                check(sizes.merge(unit.squad,1,Integer::sum)<=4,"oversize group");
            }
            int distinct=new HashSet<>(orders.values()).size();
            check(distinct>=4 && sizes.values().stream().anyMatch(k->k>=2),"no distributed groups");
            log("PLAY side="+s+" size="+n+" squads="+orders.size()+" objectives="+distinct);
        }
        checkSpawn(r,p);
    }
    static void checkSpawn(Conquest r,ServerPlayer p){
        double nearest=Double.MAX_VALUE;
        for(var enemy:r.b.bots)if(enemy.isAlive())nearest=Math.min(nearest,enemy.distanceTo(p));
        check(nearest>=15 && r.floor(p.blockPosition()),"unsafe arrival "+nearest);
        log("PLAY arrival role="+r.currentRole(p.getUUID())+" nearestEnemy="+nearest);
    }
    static void verifyRear(Battle b){
        for(int side=0;side<2;side++){
            var rules=new ConquestRules(SectorfallField.OPENING,ConquestSettings.forLength(50,ConquestSettings.Length.QUICK));
            Conquest.start(b,ConquestCheck.CENTER,rules);
            var r=b.round;
            PressureCheck.trim(r.side(side),0);
            int[] all={1,1,1,1,1,1,1},none=new int[7];
            for(int t=1;t<=60;t++)rules.advance(t,side==0?none:all,side==0?all:none);
            check(Math.abs(rules.lead())==7 && r.refill(side,16)==16 && r.rearDeployments[side]==16,"rear reserve");
            for(var unit:r.side(side)){
                check(r.inside(unit.position()) && r.floor(unit.blockPosition()),"rear ground");
                for(var point:r.points)check(!Campaign.inside(unit.position(),point),"rear scoring");
                for(var enemy:r.side(1-side))check(unit.distanceToSqr(enemy)>=r.settings.clearanceSquared(),"rear clearance");
            }
            while(rules.tickets(side)>0)rules.casualty(side);
            check(r.spawn(side)==null,"depleted rear");
            b.clear();log("PASS lost all sectors side="+side+" safeRear=16 depleted=blocked");
        }
    }
    static void tick(MinecraftServer server){
        if(server.getPlayerCount()!=1)return;
        var p=server.getPlayerList().getPlayers().getFirst();
        if(step==Step.SAVED){
            if(!server.getWorldData().getLevelName().equals(save) || stage==0 && p.tickCount<40)return;
            var b=Battle.get(server.overworld());
            if(stage==0){
                check(b.round==null && b.troops.isEmpty() && b.bots.isEmpty() && b.bodies.isEmpty()
                    && b.projectiles.isEmpty() && b.enlisted.isEmpty() && b.reserves.isEmpty() && !b.campaign.active(),"save contamination");
                check(com.tacz.guns.api.item.IGun.getIGunOrNull(p.getInventory().getItem(0))!=null,"lost kit on reopen");
                check(server.overworld().getForcedChunks().isEmpty(),"persisted forced chunks");
                log("PASS saved arena reopened without match or ghost units, inventory retained");
                if(solo){step=Step.BACK;return;}
                // The reopened player may be a full flank away. Let chunk tracking catch up
                // before creating a command field that deliberately has no title-host tickets.
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                p.teleportTo(b.level,.5,-40,.5,0,0);
                stage=10;phase=0;
                log("PLAY separate mirrored pressure and rule regressions begin");
            }
            if(stage==10){
                check(++phase<400,"field failed to load");
                if(phase<50 || !b.level.hasChunksAt(new net.minecraft.core.BlockPos(-54,-60,-40),
                        new net.minecraft.core.BlockPos(54,-60,40)))return;
                stage=11;phase=0;
            }
            if(stage==11){
                if(!PressureCheck.tick(p,b))return;
                stage=14;phase=0;
            }
            if(stage==14){
                if(!DutyCheck.tick(b))return;
                log("PASS squad and individual AI, commander disabled in tactical drills");
                verifyRear(b);
                stage=12;phase=0;
            }
            if(stage==12)ConquestCheck.play(p,b);
            if(stage==13)step=Step.BACK;
            return;
        }
        if(step!=Step.PLAY && step!=Step.LARGE_PLAY)return;
        var b=Battle.current(server.overworld());
        if(b==null || b.round==null){check((previous==null || step==Step.LARGE_PLAY) && p.tickCount<750,"startup stalled or active round unloaded");return;}
        var r=b.round;
        if(step==Step.LARGE_PLAY){
            if(!largeChecked){
                checkTeam(r,p,100,Conquest.Role.ASSAULT);largeChecked=true;
                log("PASS selectable 100 per team, one player plus 99 vs 100");
            }
            if(b.ticks==80 && r.active(p))p.hurt(p.damageSources().genericKill(),Float.MAX_VALUE);
            check(b.ticks<800,"large exit");return;
        }
        if(previous==null){
            checkTeam(r,p,teamSize,Conquest.Role.HEAVY);
            previous=r;save=server.getWorldData().getLevelName();target=r.points[1];initialTickets=r.rules.tickets(0);
            if(solo)log("PASS single player plus "+(teamSize-1)+" allies, AI="+r.brain+" pool="+initialTickets);
            else log("PASS default 50, heavy, seven sectors, TaCZ, one player plus 49 vs 50");
        }
        if(r!=previous){
            check(previous.heldChunkCount()==0 && resultSeen && r.rules!=previous.rules && r.settings.equals(previous.settings),"rematch reuse");
            checkTeam(r,p,teamSize,Conquest.Role.MARKSMAN);
            check(b.projectiles.isEmpty() && b.bodies.isEmpty() && b.shots==0,"stale rematch");
            log("PASS rematch full roster, class retained, fresh rules and projectiles");
            step=Step.QUIT;return;
        }
        if(solo){
            liveTick=b.ticks;
            if(b.ticks%10==0)for(var u:b.troops)if(b.fired.contains(u.getId()))allyFire.add(u.role);
            if(b.lastOutcome!=0 && waiting==0){
                check(resumed && b.ticks>frozenAt+100,"did not resume");
                check(allyFire.size()==Conquest.Role.values().length,"missing active teammate role "+allyFire);
                log("PASS solo resumed and AI allies fired as "+allyFire);
            }
        }
        if(r.brain==Conquest.Brain.SQUADS)check(r.localOnly(),"unexpected commander");
        account(r,p);
        if(b.lastOutcome!=0){
            target=null;
            if(waiting++==0){
                log("PLAY finish outcome="+b.lastOutcome+" ticks="+b.ticks+" tickets="+r.rules.tickets(0)+"/"+r.rules.tickets(1)
                    +" shots="+b.shots+" deaths="+b.lostTroops+"/"+b.lostBots+" maxOccupied="+spread
                    +" visited="+Integer.bitCount(seenPoints)+" captures="+changes+" control="+r.rules.controlSpent(0)+"/"+r.rules.controlSpent(1)+" playerDeaths="+playerDeaths);
                check(capture && spread>=4 && b.shots>0 && death && redeployed,"incomplete battle coverage");
                check(r.rules.outcome()==b.lastOutcome && b.projectiles.isEmpty() && b.enlisted.isEmpty()
                    && b.troops.isEmpty() && b.bots.isEmpty() && b.bodies.isEmpty() && b.reserves.isEmpty(),"result cleanup");
                log("PASS ordinary ticket result and cleanup");
            }
            check(waiting<600,"stuck result");return;
        }
        check(b.troops.size()+r.rules.playerCount(0)<=teamSize && b.bots.size()<=teamSize,"over cap");
        int occupied=0;
        for(int i=0;i<7;i++){
            if(r.counts[0][i]+r.counts[1][i]>0){occupied++;seenPoints|=1<<i;}
            if(r.rules.owner(i)!=owners[i]){
                capture=true;changes++;owners[i]=r.rules.owner(i);
                log("PLAY captured "+(char)('A'+i)+" owner="+owners[i]+" tick="+b.ticks
                    +" tickets="+r.rules.tickets(0)+"/"+r.rules.tickets(1)
                    +" losses="+b.lostTroops+"/"+b.lostBots+" alive="+b.troops.size()+"/"+b.bots.size());
            }
        }
        if(r.active(p) && r.rules.owner(1)==1)target=r.points[3];
        spread=Math.max(spread,occupied);
        if(r.rules.waiting(p.getUUID())){
            if(!death){
                check(r.rules.tickets(0)<initialTickets,"unpaid casualty");
                log("PASS player death with reserved seat tick="+b.ticks);
            }
            death=true;target=null;
        }else if(death && !redeployed && r.active(p)){
            check(r.currentRole(p.getUUID())==Conquest.Role.MARKSMAN && r.rules.playerCount(0)==1
                && com.tacz.guns.api.item.IGun.getIGunOrNull(p.getMainHandItem())!=null,"respawn class or kit");
            checkSpawn(r,p);redeployed=true;target=r.points[3];
            log("PASS safe marksman redeployment after vanilla respawn");
        }
        if(b.ticks%400==0)log("PLAY tick="+b.ticks+" tickets="+r.rules.tickets(0)+"/"+r.rules.tickets(1));
        check(b.ticks<(solo?88000:18000),"field watchdog");
    }
}
