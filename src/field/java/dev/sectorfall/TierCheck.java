package dev.sectorfall;

import java.util.*;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import org.joml.Vector3f;
import static dev.sectorfall.FieldTest.*;

/** Fixed-camera paired render samples. No real rigs, no user worlds. */
final class TierCheck {
    static volatile boolean attach,readyToPlace,running,finish;
    // Only the generated RGB boxes in ci/fixture.py qualify. The normal renderer is untouched.
    static final class TrialRig extends Rig {
        final IdentityHashMap<Bone,Integer> shell=new IdentityHashMap<>();
        final ShapeTrial shapes;
        boolean mechanical,hasGun,proxy,original;
        float distance;
        TrialRig(Path path,String name) throws java.io.IOException {
            super(path,name);
            check(name.equals("trooper6") || name.equals("droid6"),"expected generated fixture");
            for(var bone:parts.values()){
                // A six-face solid, same-bone, always-on shell strictly encloses the first body box.
                if(bone.faces.size()<12)continue;
                var outer=bone.faces.stream().filter(face->face.keep() && face.layer()!=Fighter.BODY
                        && face.u()==.5f && face.u2()==68f/128 && face.v()==0 && face.v2()==4f/64).toList();
                if(outer.size()!=6)continue;
                int layer=outer.getFirst().layer();
                var normals=new HashSet<Vector3f>();
                for(var wall:outer){
                    check(layer==wall.layer() && normals.add(wall.normal()),"shell faces");
                    for(int i=0;i<6;i++){
                        var body=bone.faces.get(i);
                        check(body.layer()==Fighter.BODY && body.keep(),"base box");
                        for(var corner:body.verts())
                            check(new Vector3f(corner).sub(wall.verts()[0]).dot(wall.normal())<-.01f,"exposed base");
                    }
                }
                shell.put(bone,layer);
            }
            check(shell.size()==10,"synthetic opaque shells "+shell.size());
            mechanical=name.equals("droid6");
            shapes=new ShapeTrial(this,mechanical);
        }

        int hidden(Bone bone) {
            return (mask & shell.getOrDefault(bone,0))==0?0:6;
        }
        @Override void hand(com.mojang.blaze3d.vertex.PoseStack stack,boolean main){
            super.hand(stack,main);
            if(main && hasGun && Meter.sampling && running){
                if(mechanical)droidDraws++;else trooperDraws++;
            }
        }
        @Override void animate(Fighter actor,float walk,float amount,float age,float yaw,float pitch){
            super.animate(actor,walk,amount,age,yaw,pitch);
            distance=(float)Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(actor.position());
            original=ShapeTrial.original(distance,actor.deathTime>0 || actor.hurtTime>0);
            proxy=mode==Mode.PROP && held.containsKey(actor);
            if(mode==Mode.DISTANT || mode==Mode.COMBINED)proxy=DistanceTrial.begin(actor,distance);
            hasGun=!actor.getMainHandItem().isEmpty();
            if(Meter.sampling && running){
                poses++;if(hasGun)armed++;
                DistanceTrial.signature+=actor.getId()*1000003L+Double.doubleToLongBits(actor.getX())
                    +31L*Double.doubleToLongBits(actor.getZ());
            }
        }
        @Override void render(com.mojang.blaze3d.vertex.PoseStack stack,com.mojang.blaze3d.vertex.VertexConsumer out,
                              int light,int overlay,int color){
            if(mode==Mode.NO_BODY)return;
            if((mode==Mode.LOD || mode==Mode.COMBINED) && !original)shapes.draw(distance,stack.last(),out,light,overlay,color);
            else super.render(stack,out,light,overlay,color);
            if(proxy)shapes.weapon(stack.last(),out,light,overlay,color,distance);
        }
    }
    enum Mode { FULL, NO_BODY, NO_HAND, NO_FX, NO_TROOPER, NO_DROID, PROP, LOD, DISTANT, COMBINED }
    static final boolean ISOLATION=Boolean.getBoolean("field.isolation");
    static final Mode[] PLAN=ISOLATION?new Mode[]{Mode.FULL,Mode.NO_HAND,Mode.FULL,Mode.NO_TROOPER,Mode.NO_DROID,Mode.NO_BODY,Mode.NO_FX,
            Mode.NO_FX,Mode.NO_BODY,Mode.NO_DROID,Mode.NO_TROOPER,Mode.FULL,Mode.NO_HAND,Mode.FULL,
            Mode.FULL,Mode.PROP,Mode.PROP,Mode.FULL}:DistanceTrial.PLAN;
    static long trooperDraws,droidDraws,proxies;
    static volatile Mode mode=Mode.FULL;
    static final double[] median=new double[PLAN.length],submit=new double[PLAN.length];
    static long poses,armed,referenceQuads,referencePoses;
    static final Map<Fighter,net.minecraft.world.item.ItemStack> held=new IdentityHashMap<>();
    static final List<net.minecraft.client.particle.Particle> impacts=new ArrayList<>();
    static int fxTick,spawned;
    static final int LIFE=12;
    static void resetVisuals(){
        for(var entry:held.entrySet())entry.getKey().setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,entry.getValue());
        held.clear();
        impacts.forEach(net.minecraft.client.particle.Particle::remove);
        impacts.clear();
        fxTick=0;
    }
    static void prepare(Minecraft mc){
        resetVisuals();
        DistanceTrial.far.clear();
        mode=PLAN[pass];
        if(mode==Mode.NO_HAND || mode==Mode.NO_TROOPER || mode==Mode.NO_DROID || mode==Mode.PROP){
            // Change only the paused test client's display copies. No server packet, inventory or save edit.
            for(var entity:mc.level.entitiesForRendering())if(entity instanceof Fighter f && f.isAlive()){
                if(mode==Mode.NO_TROOPER && f.droid() || mode==Mode.NO_DROID && !f.droid())continue;
                if(mode==Mode.PROP && f.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition())<32*32)continue;
                var item=f.getMainHandItem();
                check(com.tacz.guns.api.item.IGun.getIGunOrNull(item)!=null,"unarmed test actor");
                held.put(f,item);
                f.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,net.minecraft.world.item.ItemStack.EMPTY);
            }
            check(!held.isEmpty(),"no weapons available for isolation");
        }
    }
    // Four nonfatal hit groups per client tick, matching the 200-unit block/spark mix.
    // Deterministic positions, velocities and lifetime. No hits, projectiles or AI are generated.
    static void effects(Minecraft mc){
        if(!running || frameCount==0 || mode==Mode.NO_FX)return;
        impacts.removeIf(p->!p.isAlive());
        int step=fxTick++;
        for(int i=0;i<4;i++){
            boolean metal=(i&1)==1;
            var block=metal?net.minecraft.world.level.block.Blocks.RAW_IRON_BLOCK:net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK;
            var debris=new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,block.defaultBlockState());
            int slot=(step*17+i*51)%200;
            for(int k=0;k<(metal?10:4);k++){
                double angle=(step+3*i+7*k)*2.399963;
                var part=mc.particleEngine.createParticle(k<4?debris:net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                        .5+1.4*(slot%10-4.5),-58.8,-21.5+2.8*(slot/10),0,.04,0);
                if(part!=null){
                    part.setParticleSpeed(.065*Math.cos(angle),.05+.005*k,.065*Math.sin(angle));
                    part.setLifetime(LIFE);
                    impacts.add(part);
                    if(sampleTicks)spawned++;
                }
            }
        }
    }
    static int pass,frameCount,ageTicks;
    static long prior;
    static final int WARM=ISOLATION?20:24, FRAMES=ISOLATION?80:100;
    static final ArrayList<Long> renderTimes=new ArrayList<>();

    static void client(Minecraft mc) throws Exception {
        if(!attach || mc.level==null || mc.player==null)return;
        attach=false;
        DistanceTrial.thresholds();
        for(var type:List.of(Sectorfall.TROOPER,Sectorfall.DROID)){
            var actor=type.get().create(mc.level);
            var renderer=(FieldRenderer)mc.getEntityRenderDispatcher().getRenderer(actor);
            var pose=(FieldRenderer.Pose)renderer.getModel();
            check(pose.rig!=null && !pose.rig.layered,"legacy fixture");
            pose.rig.select(Fighter.BODY,0);
            check(pose.rig.mask==Fighter.FULL,"legacy appearance changed");
            String name=actor.droid()?"droid6":"trooper6";
            var rig=new TrialRig(Path.of("config","sectorfall","rigs"),name);
            check(rig.skinApplied && rig.layered && rig.detailed,"layered fixture");
            pose.rig=rig;
            check(renderer.getTextureLocation(actor).equals(rig.texture),"wrong atlas");
            if(!actor.droid())AppearanceCheck.client(mc,renderer,actor,rig);
            rig.select(Fighter.FULL,0);
            BlendCheck.run(actor,renderer,rig);
            log("PASS layered item axes "+name+" samples=864");
            validate(actor,renderer,rig,name);
        }
        readyToPlace=true;
    }
    private static void validate(Fighter actor,FieldRenderer renderer,TrialRig r,String name){
        int[] full=new int[3];
        float worst=0;
        int cases=0;
        var socket=r.require("weapon_socket");
        var v=new Vector3f();var u=new Vector3f();
        for(int gear:new int[]{7,1,3,5,7}){
            actor.gear(gear);
            for(double range:new double[]{0,23.99,24,47.99,48,90}){
                r.select(actor.gear(),range*range);
                int expected=range<24?0:range<48?1:2;
                check(r.mask==gear && r.tier==expected,"state leaked between tiers or actors");
                int seen=0,total=0;
                for(var bone:r.parts.values()){
                    int hidden=r.hidden(bone);
                    check(hidden==0 || hidden==6 && (gear&r.shell.get(bone))!=0,"uncovered body skipped");
                    for(var face:bone.faces){
                        boolean visible=(face.layer()&gear)!=0 && (face.keep() || face.area()>=r.cutoff);
                        check(visible==face.visible(r.mask,r.cutoff),"visibility changed");
                        if(!visible)continue;
                        if(face.layer()==Fighter.BODY)check(face.u()<.5f,"base skin UV");
                        else check(face.u()>=.5f,"equipment UV");
                        seen|=face.layer();total++;
                    }
                }
                check(seen==gear,"missing body or equipment");
                if(gear==7)full[expected]=total;
                for(int limb=0;limb<=4;limb++){
                    actor.deathTime=limb==0?0:16;
                    actor.aimWeight=actor.prevAim=1;
                    actor.tickCount=40;
                    r.motion.pose(actor,0,0,40.5f,15,-12);
                    if(limb!=0){
                        var cut=r.require(switch(limb){case 1->"left_arm";case 2->"right_arm";case 3->"left_leg";default->"right_leg";});
                        float body=-Float.MAX_VALUE,part=-Float.MAX_VALUE;
                        var group=new HashSet<Rig.Bone>();
                        for(var bone:r.parts.values())if(bone==cut || group.contains(bone.parent)){
                            group.add(bone);bone.world.translateLocal(6,5,0);
                        }
                        r.motion.ground(16,limb);
                        for(var bone:r.parts.values())for(int i=r.hidden(bone);i<bone.faces.size();i++){
                            var face=bone.faces.get(i);
                            if(!face.visible(r.mask,r.cutoff))continue;
                            for(var p:face.verts()){
                                bone.world.transformPosition(p,v);
                                if(group.contains(bone))part=Math.max(part,v.x);
                                else body=Math.max(body,v.x);
                            }
                        }
                        check(Math.abs(body)<.01f && Math.abs(part)<.01f,"missing or floating damaged layer");
                    }
                    socket.world.transformPosition(socket.pivot,v);
                    BlendCheck.itemOrigin(renderer,u);
                    r.shapes.verifyGrip(u);
                    worst=Math.max(worst,v.distance(u));
                    for(var bone:r.parts.values())check(bone.world.isFinite(),"nonfinite V6 joint");
                    cases++;
                }
            }
        }
        check(worst<.001f && full[0]>full[1] && full[1]>full[2],"tier or weapon alignment");
        log("PASS layers "+name+" cases="+cases+" socket="+worst+" quads="+Arrays.toString(full));
    }
    static void tick(ServerPlayer p,Battle b){
        check(++ageTicks<23000,"render comparison timeout");
        if(ageTicks==1){
            Meter.tuned=true;attach=true;return;
        }
        if(!readyToPlace)return;
        if(++phase==1){
            b.level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false,p.server);
            b.level.setDayTime(1000);
            command(p,"conquest 100");
            check(b.round!=null,"render setup");
            AppearanceCheck.deployed(b);
            for(var side:List.of(b.troops,b.bots))for(var fighter:side){
                var item=fighter.getMainHandItem();
                var gun=com.tacz.guns.api.item.IGun.getIGunOrNull(item);
                check(gun!=null && gun.getGunId(item).equals(Armory.id(fighter.droid())),"test loadout drift");
            }
            log("COSTS issued "+Armory.id(false)+" "+Armory.id(true)+" actors=100+100");
            command(p,"pause");
            command(p,"gear troopers armor");command(p,"gear droids helmet");
            check(b.troops.getFirst().gear()==5 && b.bots.getFirst().gear()==3,"gear command");
            command(p,"gear troopers full");command(p,"gear droids full");
            p.teleportTo(b.level,.5,-50,-38,0,20);
            for(int i=0;i<200;i++){
                var unit=b.round.side(i%2).get(i/2);
                unit.teleportTo(.5+1.4*(i%10-4.5),-60,-21.5+2.8*(i/10));
                unit.setNoAi(true);
            }
        }
        if(phase==80)running=true;
        if(running && !finish){
            if(sampleTicks){
                var server=b.level.getServer();
                ticks.add(server.getTickTimesNanos()[Math.floorMod(server.getTickCount()-1,100)]);
                peak=Math.max(peak,heap());
            }
        }
        if(finish){
            check(b.paused && b.troops.size()==100 && b.bots.size()==100 && b.shots==0,"fixed roster");
            for(var side:List.of(b.troops,b.bots))for(var fighter:side){
                var stack=fighter.getMainHandItem();
                var gun=com.tacz.guns.api.item.IGun.getIGunOrNull(stack);
                check(gun!=null && gun.getGunId(stack).equals(Armory.id(fighter.droid())),"server equipment changed");
            }
            command(p,"clear");ConquestCheck.clean(b);
            check(b.layers[0]==7 && b.layers[1]==7,"appearance cleanup");
            check(b.level.getDayTime()==1000,"lighting drift");
            log("PASS cost isolation cleanup heapMiB="+heap());
            phase=0;stage++;
        }
    }
    static volatile boolean sampleTicks;
    static volatile long peak;
    static final Queue<Long> ticks=new java.util.concurrent.ConcurrentLinkedQueue<>();
    static long startTime,initial;
    static void frame(){
        if(!running || finish)return;
        long now=System.nanoTime();
        if(frameCount==0){
            var mc=Minecraft.getInstance();
            check(mc.getWindow().getWidth()==1920 && mc.getWindow().getHeight()==1080 && mc.options.renderDistance().get()==6
                && mc.options.simulationDistance().get()==6 && !mc.options.enableVsync().get(),"profile settings changed");
            if(pass==0)log("COSTS settings 1920x1080 view=6 sim=6 vsync=false cap="+mc.options.framerateLimit().get()
                    +" graphics="+mc.options.graphicsMode().get()+" frozen=true warmup="+WARM+" frames="+FRAMES);
            prepare(mc);
        }
        frameCount++;
        if(frameCount==WARM){
            ticks.clear();renderTimes.clear();initial=peak=heap();startTime=prior=now;
            DistanceTrial.reset();
            poses=armed=spawned=0;trooperDraws=droidDraws=proxies=0;
            Meter.reset();Meter.sampling=true;sampleTicks=true;
        }else if(frameCount>WARM){
            renderTimes.add(now-prior);prior=now;
            if(frameCount==WARM+FRAMES){
                sampleTicks=false;Meter.sampling=false;
                var work=new ArrayList<>(ticks);
                double sec=(now-startTime)/1e9;
                Collections.sort(work);Collections.sort(renderTimes);
                if(pass==0){referenceQuads=Meter.quads;referencePoses=poses;}
                check(!work.isEmpty() && referencePoses>0 && poses==referencePoses,"actor population drift "+poses+"/"+referencePoses);
                check(armed==trooperDraws+droidDraws,"item transform count "+trooperDraws+"/"+droidDraws+" vs "+armed);
                boolean handState=switch(mode){
                    case NO_HAND->armed==0;
                    case NO_TROOPER->trooperDraws==0 && droidDraws>0;
                    case NO_DROID->droidDraws==0 && trooperDraws>0;
                    case PROP,DISTANT,COMBINED->armed>0 && proxies>0 && armed+proxies==poses;
                    default->armed==poses && trooperDraws>0 && droidDraws>0;
                };
                check(handState,"held item mismatch");
                check(mode==Mode.NO_FX?spawned==0 && impacts.isEmpty():spawned>0,"effect state mismatch");
                long expected=mode==Mode.NO_BODY?0:referenceQuads;
                if(!ISOLATION)DistanceTrial.verify(pass);
                else check(Meter.quads==expected && referenceQuads>0,"geometry changed unexpectedly "+Meter.quads+"/"+expected);
                check(Meter.draws==Meter.near+Meter.mid+Meter.far,"unaccounted tier");
                median[pass]=renderTimes.get(FRAMES/2)/1e6;
                submit[pass]=Meter.models/1e6/FRAMES;
                log(String.format(Locale.ROOT,"COSTS pass=%d mode=%s frames=%d units=100+100 ticks=%d poses/frame=%.1f armed/frame=%.1f trooperDraws/frame=%.1f droidDraws/frame=%.1f proxies/frame=%.1f particles=%d quads/frame=%.1f draws/frame=%.1f modelMs=%.3f fps=%.2f p50=%.2f p95=%.2f p99=%.2f tps=%.2f mspt=%.2f tick95=%.2f heapMiB=%d/%d/%d",
                    pass,mode,FRAMES,work.size(),poses/(double)FRAMES,armed/(double)FRAMES,trooperDraws/(double)FRAMES,droidDraws/(double)FRAMES,proxies/(double)FRAMES,spawned,Meter.quads/(double)FRAMES,Meter.draws/(double)FRAMES,
                    submit[pass],FRAMES/sec,median[pass],renderTimes.get((int)(FRAMES*.95))/1e6,renderTimes.get((int)(FRAMES*.99))/1e6,
                    work.size()/sec,work.stream().mapToLong(Long::longValue).average().orElseThrow()/1e6,work.get((int)(work.size()*.95))/1e6,
                    initial,peak,heap()));
                frameCount=0;
                pass++;
                if(ISOLATION && pass==14){
                    double first=(median[0]+median[2])*.5-median[1],second=(median[11]+median[13])*.5-median[12];
                    boolean weaponTrial=first>=2 && second>=2;
                    double body1=median[2]-median[5],body2=median[11]-median[8];
                    log(String.format(Locale.ROOT,"COSTS bodyDeltaMs=%.2f/%.2f weaponDeltaMs=%.2f/%.2f proxyTrial=%s",
                        body1,body2,first,second,weaponTrial));
                    if(!weaponTrial)pass=PLAN.length;
                }
                if(pass==PLAN.length){
                    resetVisuals();DistanceTrial.far.clear();mode=Mode.FULL;running=false;finish=true;
                }
            }
        }
    }
}
