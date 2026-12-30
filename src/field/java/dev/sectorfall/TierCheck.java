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
    static boolean cached;
    // The candidate is confined to the hosted field harness. Normal gameplay uses Rig.render.
    static final class TrialRig extends Rig {
        final IdentityHashMap<Bone,Face[][]> tiers=new IdentityHashMap<>();
        TrialRig(Path path,String name) throws java.io.IOException {super(path,name);}
        Face[] batch(Bone bone){
            var choices=tiers.get(bone);
            if(choices==null){choices=new Face[12][];tiers.put(bone,choices);}
            int slot=3*(mask>>1)+tier;
            if(choices[slot]==null)
                choices[slot]=bone.faces.stream().filter(face->face.visible(mask,cutoff)).toArray(Face[]::new);
            return choices[slot];
        }
        @Override void render(com.mojang.blaze3d.vertex.PoseStack stack,com.mojang.blaze3d.vertex.VertexConsumer out,
                              int light,int overlay,int color){
            if(!cached){super.render(stack,out,light,overlay,color);return;}
            long t=Meter.sampling?System.nanoTime():0;
            var base=stack.last();
            int sent=0;
            for(var bone:parts.values()){
                if(bone.faces.isEmpty())continue;
                joint.set(base.pose()).scale(1f/16).mul(bone.world);
                var selected=batch(bone);
                for(var face:selected)emit(bone,face,base,out,light,overlay,color);
                sent+=selected.length;
            }
            if(t!=0){
                Meter.models+=System.nanoTime()-t;Meter.draws++;Meter.quads+=sent;
                if(tier==0)Meter.near++;else if(tier==1)Meter.mid++;else Meter.far++;
            }
        }
    }
    static int pass,frameCount,ageTicks;
    static long prior;
    static final int WARM=24, FRAMES=80;
    static final ArrayList<Long> renderTimes=new ArrayList<>();

    static void client(Minecraft mc) throws Exception {
        if(!attach || mc.level==null || mc.player==null)return;
        attach=false;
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
                    var cache=r.batch(bone);
                    check(cache==r.batch(bone),"uncached tier");
                    int at=0;
                    for(var face:bone.faces){
                        if((face.layer()&gear)==0 || !face.keep() && face.area()<r.cutoff)continue;
                        check(at<cache.length && cache[at++]==face,"face identity or ordering changed");
                        if(face.layer()==Fighter.BODY)check(face.u()<.5f,"base skin UV");
                        else check(face.u()>=.5f,"equipment UV");
                        seen|=face.layer();total++;
                    }
                    check(at==cache.length,"extra faces");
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
                        for(var bone:r.parts.values())for(var face:r.batch(bone))
                            for(var p:face.verts()){
                                bone.world.transformPosition(p,v);
                                if(group.contains(bone))part=Math.max(part,v.x);
                                else body=Math.max(body,v.x);
                            }
                        check(Math.abs(body)<.01f && Math.abs(part)<.01f,"missing or floating damaged layer");
                    }
                    socket.world.transformPosition(socket.pivot,v);
                    BlendCheck.itemOrigin(renderer,u);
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
        check(++ageTicks<7200,"render comparison timeout");
        if(ageTicks==1){
            Meter.tuned=true;attach=true;return;
        }
        if(!readyToPlace)return;
        if(++phase==1){
            command(p,"conquest 100");
            check(b.round!=null,"render setup");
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
            command(p,"clear");ConquestCheck.clean(b);
            check(b.layers[0]==7 && b.layers[1]==7,"appearance cleanup");
            log("PASS tier benchmark cleanup heapMiB="+heap());
            phase=0;stage++;FieldTest.ready=false;ConquestCheck.menu=true;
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
                && mc.options.simulationDistance().get()==6 && !mc.options.enableVsync().get(),"tier settings changed");
            if(pass==0)log("TIER settings 1920x1080 view=6 sim=6 vsync=false cap="+mc.options.framerateLimit().get()
                    +" graphics="+mc.options.graphicsMode().get()+" frozen=true warmup="+WARM);
            cached=pass==1 || pass==2;
        }
        frameCount++;
        if(frameCount==WARM){
            ticks.clear();renderTimes.clear();initial=peak=heap();startTime=prior=now;
            Meter.reset();Meter.sampling=true;sampleTicks=true;
        }else if(frameCount>WARM){
            renderTimes.add(now-prior);prior=now;
            if(frameCount==WARM+FRAMES){
                sampleTicks=false;Meter.sampling=false;
                var work=new ArrayList<>(ticks);
                double sec=(now-startTime)/1e9;
                Collections.sort(work);Collections.sort(renderTimes);
                check(!work.isEmpty() && Meter.quads>0 && Meter.near>0 && Meter.mid>0 && Meter.far>0,"missing render tier");
                check(Meter.draws==Meter.near+Meter.mid+Meter.far,"unaccounted tier");
                log(String.format(Locale.ROOT,"TIER proxy pass=%d cached=%s N=%d units=100+100 frames=%d quads/frame=%.1f draws/frame=%.1f near/mid/far=%d/%d/%d modelMs/frame=%.3f fps=%.2f p50=%.2f p95=%.2f p99=%.2f tps=%.2f mspt=%.2f tick95=%.2f heapMiB=%d/%d/%d",
                    pass,cached,work.size(),FRAMES,Meter.quads/(double)FRAMES,Meter.draws/(double)FRAMES,
                    Meter.near,Meter.mid,Meter.far,Meter.models/1e6/FRAMES,FRAMES/sec,
                    renderTimes.get(FRAMES/2)/1e6,renderTimes.get((int)(FRAMES*.95))/1e6,renderTimes.get((int)(FRAMES*.99))/1e6,
                    work.size()/sec,work.stream().mapToLong(Long::longValue).average().orElseThrow()/1e6,work.get((int)(work.size()*.95))/1e6,
                    initial,peak,heap()));
                frameCount=0;
                if(++pass==4){cached=false;running=false;finish=true;}
            }
        }
    }
}
