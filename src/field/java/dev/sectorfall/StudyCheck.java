package dev.sectorfall;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.*;
import static dev.sectorfall.FieldTest.*;
import static dev.sectorfall.ConquestCheck.press;
import static dev.sectorfall.ConquestSettings.Length;

/** Integrated client benchmark only. Never compiled into the playable jar. */
final class StudyCheck {
    static final String mode=System.getenv("SF_STUDY");
    static final boolean enabled=mode!=null;
    static final boolean localStudy="LOCAL".equals(mode);
    static final boolean paired=System.getenv("SF_FACTION")!=null && !localStudy;
    static final String leg=System.getenv().getOrDefault("SF_LEG","both");
    static int worldSeed(){return paired?Integer.parseInt(System.getenv("SF_SEED")):7262;}
    static final int size=Integer.parseInt(System.getenv().getOrDefault("SF_SIZE","50"));
    static final int pair=Integer.parseInt(System.getenv().getOrDefault("SF_PAIR","0"));
    static final BlockPos origin=new BlockPos(0,-60,0);
    static final List<Trial> trials=new ArrayList<>();
    record Trial(Conquest.Brain brain,Length length,int seed,boolean load,boolean east){
        Trial(Conquest.Brain brain,Length length,int seed,boolean load){this(brain,length,seed,load,false);}
    }
    static int step,wait,rendered,warming;
    static volatile StudyCheck current;
    static void setup(Minecraft mc) {
        check((size==50 || size==100) && pair>=0 && pair<=1,"invalid study");
        // Exercise the actual setup controls without attaching the observer to either team.
        var title=mc.screen;
        press(title,"Conquest");
        var setup=(ConquestMenu)mc.screen;
        if(size==100)press(setup,"50 vs 50");
        int[] targets=size==50?new int[]{15,30,60,5}:new int[]{25,45,90,10};
        for(var length:Length.values()){
            var effective=setup.selectedSettings();
            check(effective.length()==length && effective.equals(ConquestSettings.forLength(size,length)),"menu settings");
            if(length!=Length.RC12)check(effective.durationTicks()==0 && length.minutes(size)==targets[length.ordinal()],"target");
            press(setup,length.description(size));
        }
        check(setup.selectedSettings().length()==Length.STANDARD,"wrap");
        press(setup,"Back");check(mc.screen==title,"title");
        log("STUDY menu size="+size+" default=STANDARD allTargets=ok");
        if(paired){
            var brain=Conquest.Brain.valueOf(System.getenv("SF_FACTION"));
            var length=Length.valueOf(mode);
            check(length!=Length.RC12,"scoring changed");
            for(int i=0;i<2;i++){
                boolean east=(worldSeed()+i)%2==0;
                if(leg.equals("both") || leg.equals(east?"E":"W"))
                    trials.add(new Trial(brain,length,worldSeed(),false,east));
            }
            check(!trials.isEmpty(),"side assignment");
        }else if(mode.equals("AI") || localStudy){
            for(boolean load:new boolean[]{false,true})for(int i=0;i<4;i++){
                boolean alt=(i==1 || i==2)^(size==100)^load;
                var candidate=localStudy?Conquest.Brain.SQUADS:Conquest.Brain.COORDINATED;
                trials.add(new Trial(alt?candidate:Conquest.Brain.RC12,Length.RC12,(localStudy?7201:711)+i/2,load));
            }
        }else{
            var length=Length.valueOf(mode);
            check(length!=Length.RC12,"use baseline from AI");
            trials.add(new Trial(Conquest.Brain.RC12,length,711+pair,false));
        }
    }
    static long heap(){
        var rt=Runtime.getRuntime();return (rt.totalMemory()-rt.freeMemory())>>20;
    }
    static void tick(ServerPlayer p,Battle b){
        if(warming>0){
            if(--warming==0){
                check(b.shots>0 && b.round!=null,"cold start");
                b.clear();wait=0;warming=-1;
            }
            return;
        }
        if(current==null){
            if(++wait==1){
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(b.level,.5,-14,.5,0,90);
                b.level.setDayTime(1000);
                b.level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,p.server);
                b.level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,p.server);
            }
            if(wait<50)return;
            check(wait<400,"map unavailable");
            if(!b.level.hasChunksAt(origin.offset(-54,0,-40),origin.offset(54,0,40)))return;
            if(warming==0 && (mode.equals("AI") || localStudy)){
                // Prewarm shared combat, pathfinding, coordinated orders and the renderer.
                Conquest.start(b,origin,new ConquestRules(SectorfallField.OPENING,
                    ConquestSettings.forLength(size,Length.RC12)),localStudy?Conquest.Brain.SQUADS:Conquest.Brain.COORDINATED);
                warming=220;
                return;
            }
            current=new StudyCheck(b,trials.get(step));return;
        }
        var study=current;
        check(b.round==study.r && !b.paused,"round lost");
        study.observe();
        if(b.lastOutcome!=0 || study.job.load && b.ticks>=700){
            current=null;study.finish();
            if(++step==trials.size()){log("PASS");closing=true;}
            wait=0;
        }
    }
    static void frame(){
        var s=current;
        if(s!=null)s.addFrame(System.nanoTime(),rendered);
        rendered=0;
    }
    final int[] kills=new int[2],captures=new int[2],waveCount=new int[2],startRoles=new int[6];
    final long[] liveTicks=new long[2];
    int uncredited;
    final Trial job;
    final Conquest r;
    final Battle b;
    final int[] owner={1,0,0,0,0,0,2},hold=new int[14],leading=new int[3],deployed=new int[2];
    final List<Long> mspt=new ArrayList<>(),frameTimes=new ArrayList<>();
    final StringBuilder timeline=new StringBuilder();
    long opened=System.nanoTime(),begin,previousFrame,renderSum,liveSum,peakHeap,baseHeap;
    int changes,recaptures,leadSwaps,prevLead,emptyTicks,firstEmpty,nearFull,low=1000,framesSeen;
    volatile boolean counting;
    StudyCheck(Battle battle,Trial trial){
        job=trial;b=battle;
        var settings=ConquestSettings.forLength(size,job.length);
        Conquest.start(b,origin,new ConquestRules(job.east?SectorfallField.REVERSED:SectorfallField.OPENING,settings),job.brain);
        r=b.round;
        for(int i=0;i<7;i++)owner[i]=r.rules.owner(i);
        seed();
        if(paired)verifyOpening();
        if(job.brain==Conquest.Brain.SQUADS){
            check(r.localOnly(),"commander active");
            for(int side=0;side<2;side++)for(var f:r.side(side))
                check(f.team!=null && f.team.members.contains(f) && f.cover!=null,"missing local AI");
            log("TWOLEVEL "+tag()+" commander=off bothSides=true");
        }
        check(b.troops.size()==size && b.bots.size()==size && r.rules.tickets(0)==settings.startingTickets(),"initial deployment");
        log("START "+tag()+" pool="+settings.startingTickets()+" warm=100 world="+worldSeed()+" camera=0.5,-14,0.5,0,90");
    }
    String tag(){return "size="+size+" length="+job.length+" brain="+job.brain+" seed="+job.seed+" load="+job.load+(paired?" blue="+(job.east?"E":"W"):"");}
    void verifyOpening(){
        check(owner[0]==(job.east?2:1) && owner[6]==3-owner[0] && r.reversed==job.east,"wrong ownership");
        for(int i=1;i<6;i++)check(owner[i]==0,"non-neutral opening");
        for(int side=0;side<2;side++){
            var base=r.points[owner[0]==side+1?0:6];
            for(var f:r.side(side)){
                check(f.droid()==(side==1) && f.distanceToSqr(base)<=201,"wrong faction deployment");
                startRoles[side*3+f.role.ordinal()]++;
            }
            check(deployed[side]==size && r.rearDeployments[side]==0,"incomplete opening");
        }
        for(int role=0;role<3;role++)check(startRoles[role]==startRoles[role+3],"role mismatch");
        log("ORIENTATION "+tag()+" ownerAG="+owner[0]+"/"+owner[6]+" roles="+Arrays.toString(startRoles)
                +" sides="+b.troops.getFirst().getX()+"/"+b.bots.getFirst().getX());
    }
    void seed(){
        for(int side=0;side<2;side++)for(var f:r.side(side)){
            if(f.tickCount!=0)continue;
            if(paired){
                // Identical role sequences for both teams, at launch and on each reinforcement.
                f.role=Conquest.Role.values()[deployed[side]%Conquest.Role.values().length];
                if(b.ticks>0){
                    boolean eligible=false;
                    for(int j=0;j<7;j++)if(r.rules.owner(j)==side+1 && f.distanceToSqr(r.points[j])<=201)eligible=true;
                    double dx=f.getX()-r.points[3].x,dz=Math.abs(f.getZ()-r.points[3].z);
                    boolean rear=(side==0)==job.east?dx>=44:dx<=-44;
                    check(eligible || (rear && dz>=21 && dz<=35),"wrong end reinforcement");
                }
            }
            f.getRandom().setSeed(job.seed*1000003L+side*100003L+deployed[side]++);
            f.deploymentTimers();
            if(job.load){f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);f.setHealth(1000);}
        }
    }
    synchronized void addFrame(long now,int visible){
        if(!counting)return;
        if(previousFrame!=0){frameTimes.add(now-previousFrame);renderSum+=visible;framesSeen++;}
        previousFrame=now;
    }
    void observe(){
        int t=b.ticks;
        if(t%r.settings.waveTicks()==0){
            int a0=deployed[0],a1=deployed[1];seed();
            if(deployed[0]>a0)waveCount[0]++;
            if(deployed[1]>a1)waveCount[1]++;
        }
        if(paired && t%100==0){
            var p=b.level.getServer().getPlayerList().getPlayers().getFirst();
            check(p.isSpectator() && p.distanceToSqr(.5,-14,.5)<.01 && r.rules.participants().isEmpty(),"observer");
        }
        if(job.load && t%5==0)for(int s=0;s<2;s++)for(var f:r.side(s))f.setHealth(1000);
        int a=b.troops.size(),d=b.bots.size();
        liveTicks[0]+=a;liveTicks[1]+=d;
        if(a==0 || d==0){emptyTicks++;if(firstEmpty==0)firstEmpty=t;}
        for(int i=0;i<7;i++){
            int next=r.rules.owner(i);
            if(next!=0)hold[i+7*(next-1)]++;
            if(owner[i]!=next){
                if(owner[i]!=0)recaptures++;
                captures[next-1]++;
                owner[i]=next;
                if(++changes<=18)timeline.append(t).append((char)('A'+i)).append(next).append(',');
            }
        }
        int lead=Integer.signum(r.rules.lead());
        leading[1+lead]++;
        if(lead!=0){if(prevLead!=0 && prevLead!=lead)leadSwaps++;prevLead=lead;}
        if(t==100){begin=System.nanoTime();baseHeap=heap();counting=true;}
        if(t>100){
            var server=b.level.getServer();
            mspt.add(server.getTickTimesNanos()[Math.floorMod(server.getTickCount()-1,100)]);
            low=Math.min(low,a+d);liveSum+=a+d;
            if(a+d>=size*1.8)nearFull++;
            peakHeap=Math.max(peakHeap,heap());
        }
        if(t%6000==0)log("PROGRESS "+tag()+" t="+t+" live="+a+"/"+d+" remaining="+r.rules.tickets(0)+"/"+r.rules.tickets(1)
            +" captures="+changes+" lost="+b.lostTroops+"/"+b.lostBots+" emptyTicks="+emptyTicks);
        check(t<Math.max(13000,job.length.minutes(size)*3600),"watchdog without result");
    }
    static double pct(List<Long> x,double p){return x.get((int)Math.ceil(p*x.size())-1)*1e-6;}
    synchronized void finish(){
        counting=false;
        long end=System.nanoTime();double seconds=(end-begin)*1e-9;
        int n=mspt.size();
        if(!paired)check(n>0 && framesSeen>0 && renderSum>0 && b.shots>0,"no render or play samples");
        Collections.sort(mspt);Collections.sort(frameTimes);
        var q=r.rules;var nav=r.routes;
        int control=q.controlSpent(0)+q.controlSpent(1),casualty=q.casualtySpent(0)+q.casualtySpent(1);
        String id=tag();
        if(paired){
            var p=b.level.getServer().getPlayerList().getPlayers().getFirst();
            check(p.isSpectator() && p.distanceToSqr(.5,-14,.5)<.01,"final observer");
            check(q.outcome()>0 && b.lastOutcome==q.outcome() && Math.min(q.tickets(0),q.tickets(1))==0,"incomplete");
            for(int side=0;side<2;side++)check(q.controlSpent(side)+q.casualtySpent(side)+q.tickets(side)==r.settings.startingTickets(),"ticket sums");
            log("FACTIONS "+id+" kills="+kills[0]+"/"+kills[1]+" other="+uncredited+" takes="+captures[0]+"/"+captures[1]
                +" controlBy="+q.controlSpent(1)+"/"+q.controlSpent(0)+" waves="+waveCount[0]+"/"+waveCount[1]
                +" reinforcements="+(deployed[0]-size)+"/"+(deployed[1]-size)+" rosterTicks="+liveTicks[0]+"/"+liveTicks[1]);
        }
        log("RESULT "+id+" ticks="+b.ticks+" outcome="+b.lastOutcome+" timeout="+(r.settings.durationTicks()>0 && b.ticks>=r.settings.durationTicks())
            +" remaining="+q.tickets(0)+"/"+q.tickets(1)+" control="+control+" casualty="+casualty+" deaths="+b.lostTroops+"/"+b.lostBots
            +" shots="+b.shots+" captures="+changes+" flips="+recaptures+" leadChanges="+leadSwaps+" rear="+r.rearDeployments[0]+"/"+r.rearDeployments[1]+" empty="+emptyTicks+" firstEmpty="+firstEmpty);
        log("HOLDS "+id+" leadTicks2Tie1="+Arrays.toString(leading)+" pointTicks1Then2="+Arrays.toString(hold)+" first18="+timeline);
        if(paired)log("NATURAL "+id);
        if(n>0 && framesSeen>0)log(String.format(Locale.ROOT,"PERF %s ticks=%d frames=%d wall=%.2f tps=%.2f mspt=%.3f/%.3f fps=%.2f framesMs=%.2f/%.2f/%.2f live=%.2f min=%d nearFull=%.3f visible=%.2f heapMiB=%d/%d/%d",
            id,n,framesSeen,(end-opened)*1e-9,n/seconds,mspt.stream().mapToLong(Long::longValue).average().orElseThrow()*1e-6,pct(mspt,.95),
            framesSeen/seconds,pct(frameTimes,.5),pct(frameTimes,.95),pct(frameTimes,.99),liveSum*1./n,low,nearFull*1./n,renderSum*1./framesSeen,baseHeap,peakHeap,heap()));
        log("PATH "+id+" count="+nav.count+" peak="+nav.peak+" cap="+(!r.usesSquads()?0:nav.limit)+" queue="+nav.highWater
            +" waitSumP95Max="+nav.delay+"/"+nav.p95()+"/"+nav.maxDelay+" dropped="+nav.dropped+" nanos="+nav.totalNanos);
        if(job.brain==Conquest.Brain.SQUADS){
            check(r.localOnly() && nav.peak<=nav.limit && nav.count>0,"squad path or authority");
            log("LOCAL "+id+" updates="+r.localUpdates[0]+"/"+r.localUpdates[1]+" assessments="+r.commanderAssessments
                    +" losses="+r.commanderLosses+" globalPlans="+r.legacyPlans);
        }
        if(r.command!=null)for(int i=0;i<2;i++){
            var c=r.command.teams[i];
            log("PLANS "+id+" side="+i+" total="+c.updates+" threat="+c.threatPlans+" losses="+c.lossPlans+" late="+c.lowTicketPlans);
            check(nav.peak<=nav.limit,"path budget exceeded");
        }
        if(!job.load)check(q.outcome()!=0 && (job.length==Length.RC12 || Math.min(q.tickets(0),q.tickets(1))==0),"invalid finish");
        else check(b.ticks==700 && b.lostTroops+b.lostBots==0,"sustained load thinned");
        for(int side=0;side<2;side++)check(q.controlSpent(side)+q.casualtySpent(side)+q.tickets(side)==r.settings.startingTickets(),"ticket sums");
        var fresh=q.rematch();
        b.clear();
        check(b.round==null && b.shots==0 && b.troops.isEmpty() && b.bots.isEmpty() && b.bodies.isEmpty() && b.projectiles.isEmpty(),"clear");
        Conquest.start(b,origin,fresh,r.brain);
        check(b.round.settings.equals(r.settings) && b.round.brain==r.brain && fresh.outcome()==0 && b.ticks==0 && b.troops.size()==size && b.bots.size()==size,"rematch");
        for(int i=0;i<7;i++)check(fresh.owner(i)==fresh.definition().points().get(i).initialOwner() && fresh.progress(i)==0,"ownership");
        for(int s=0;s<2;s++)check(fresh.tickets(s)==r.settings.startingTickets() && fresh.controlSpent(s)+fresh.casualtySpent(s)==0,"reset");
        b.clear();
        log("PASS study "+id+" freshRematch=true cleanup=true");
    }
}
