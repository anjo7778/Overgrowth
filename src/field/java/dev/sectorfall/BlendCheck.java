package dev.sectorfall;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Vector3f;
import static dev.sectorfall.FieldTest.check;

/** Synthetic inputs to the production pose solver. No entity is added to the world. */
final class BlendCheck {
    private static final int TICKS=96, STEPS=8;

    private static PoseStack heldItem(FieldRenderer renderer){
        var item=new PoseStack();
        renderer.getModel().translateToHand(HumanoidArm.RIGHT,item);
        item.mulPose(Axis.XP.rotationDegrees(-90));
        item.mulPose(Axis.YP.rotationDegrees(180));
        item.translate(1f/16,.125f,-.625f);
        return item;
    }
    static void itemOrigin(FieldRenderer renderer,Vector3f out){
        heldItem(renderer).last().pose().getTranslation(out).mul(16);
    }

    private record State(float pace,float aim,float shot,float service){
        void apply(Fighter f,State next){
            f.prevPace=pace; f.pace=next.pace;
            f.prevAim=aim; f.aimWeight=next.aim;
            f.prevShot=shot; f.shotWeight=next.shot;
            f.prevService=service; f.serviceWeight=next.service;
        }
        State mix(State next,float t){
            float s=1-t;
            return new State(s*pace+t*next.pace,s*aim+t*next.aim,
                    s*shot+t*next.shot,s*service+t*next.service);
        }
        int changed(State next){
            return (pace!=next.pace?1:0)|(aim!=next.aim?2:0)|(shot!=next.shot?4:0)|(service!=next.service?8:0);
        }
    }
    private static float ramp(int tick,int start,int length){
        return Math.clamp((tick-start)/(float)length,0f,1f);
    }
    private static State state(int tick){
        // Rest, walk, run, walk, stop. Raise the weapon, fire, service, fire and lower.
        float pace=.5f*(ramp(tick,4,8)+ramp(tick,16,8)-ramp(tick,40,8)-ramp(tick,64,8));
        float aim=ramp(tick,12,8)-ramp(tick,68,8);
        float shot=ramp(tick,29,1)-ramp(tick,30,8)+ramp(tick,61,1)-ramp(tick,62,8);
        return new State(pace,aim,shot,ramp(tick,38,8)-ramp(tick,50,8));
    }

    private static void snapshot(Rig rig,float[] out){
        int index=0;
        for(var bone:rig.parts.values()){
            bone.world.get(out,index);
            index+=16;
        }
        for(float value:out)check(Float.isFinite(value),"non-finite bone matrix");
    }
    private static float difference(float[] a,float[] b){
        float max=0;
        for(int i=0;i<a.length;i++)max=Math.max(max,Math.abs(a[i]-b[i]));
        return max;
    }

    static void run(Fighter f,FieldRenderer renderer,Rig rig){
        var socket=rig.require("weapon_socket");
        var position=new Vector3f();
        var previous=new Vector3f();
        var item=new Vector3f();
        float[] actual=new float[16*rig.parts.size()],reference=new float[actual.length];
        float maxGap=0,maxStep=0,maxSeam=0,maxError=0;
        int blended=0,samples=0,responsive=0;
        f.strideDistance=0;
        f.travelX=.6f;f.travelZ=.8f;
        for(int tick=0;tick<TICKS;tick++){
            State before=state(tick),after=state(tick+1);
            f.tickCount=tick;
            f.stepTravel=after.pace*3;
            f.strideDistance+=f.stepTravel;
            f.hurtTime=tick>=52?Math.max(0,62-tick):0;
            f.deathTime=Math.max(0,tick-78);
            for(int j=0;j<=STEPS;j++){
                float t=j/(float)STEPS,age=tick+t;
                float yaw=32*(float)Math.sin(age*.08),pitch=18*(float)Math.cos(age*.09);
                State mixed=before.mix(after,t);
                before.apply(f,after);
                rig.motion.pose(f,0,mixed.pace,age,yaw,pitch);
                snapshot(rig,actual);
                socket.world.transformPosition(socket.pivot,position);
                itemOrigin(renderer,item);
                if(rig instanceof TierCheck.TrialRig trial)trial.shapes.verifyBasis(heldItem(renderer).last().pose());
                maxGap=Math.max(maxGap,item.distance(position));
                if(samples++>0){
                    float displacement=position.distance(previous);
                    // Death starts at deathTime=1, with a discrete first step.
                    if(j==0 && f.deathTime!=1)maxSeam=Math.max(maxSeam,displacement);
                    else maxStep=Math.max(maxStep,displacement);
                }
                previous.set(position);
                if(j==0 || j==STEPS || before.equals(after))continue;
                // At identical age, stride, look and injury, premixed inputs must give
                // the same transforms as interpolation between unequal tick states.
                mixed.apply(f,mixed);
                rig.motion.pose(f,0,mixed.pace,age,yaw,pitch);
                snapshot(rig,reference);
                maxError=Math.max(maxError,difference(actual,reference));
                blended++;
                // Confirm each channel actually changes the pose in isolation.
                int changed=before.changed(after);
                if(j==STEPS/2 && Integer.bitCount(changed)==1){
                    before.apply(f,before);
                    rig.motion.pose(f,0,mixed.pace,age,yaw,pitch);
                    snapshot(rig,reference);
                    if(difference(actual,reference)>.001f)responsive|=changed;
                }
            }
        }
        check(blended>0,"no changing states");
        check(responsive==15,"missing blend response, observed mask "+responsive);
        check(maxError<.001f,"interpolation mismatch "+maxError);
        check(maxGap<.001f,"blended held item origin "+maxGap);
        check(maxSeam<.001f,"socket tick boundary "+maxSeam);
        check(maxStep>.01f && maxStep<1,"stationary or discontinuous socket "+maxStep);
        FieldTest.log("PASS synthetic blends "+BuiltInRegistries.ENTITY_TYPE.getKey(f.getType())
                +" headParent="+rig.require("head").parent.name+" samples="+samples+" blended="+blended
                +" channels="+Integer.bitCount(responsive)+" matrixError="+maxError
                +" itemOriginGap="+maxGap+" maxStep="+maxStep+" tickGap="+maxSeam);
        aimAndGround(f,renderer,rig);
    }

    private static void aimAndGround(Fighter f,FieldRenderer renderer,Rig rig){
        f.tickCount=0;
        f.hurtTime=f.deathTime=0;
        f.strideDistance=f.stepTravel=0;
        State ready=new State(0,1,0,0);
        ready.apply(f,ready);
        float angleError=0,groundError=0,originError=0;
        int aimCount=0,groundCount=0;
        var dir=new Vector3f();
        var vertex=new Vector3f();
        var socket=rig.require("weapon_socket");
        for(int yaw:new int[]{-60,-30,0,30,60,330,-330})for(int pitch:new int[]{-32,0,24}){
            rig.motion.pose(f,0,0,.5f,yaw,pitch);
            heldItem(renderer).last().pose().transformDirection(dir.set(0,0,-1));
            double h=Math.toRadians(yaw),p=Math.toRadians(pitch);
            var expected=new Vector3f((float)(-Math.sin(h)*Math.cos(p)),(float)Math.sin(p),
                    (float)(-Math.cos(h)*Math.cos(p)));
            angleError=Math.max(angleError,dir.distance(expected));
            rig.require("head").world.transformDirection(vertex.set(0,0,-1));
            check(vertex.dot(dir)>.99f,"head and rifle diverged "+yaw);
            aimCount++;
        }
        check(angleError<.001f,"rifle forward vector "+angleError);
        String[] limbs={"","left_arm","right_arm","left_leg","right_leg"};
        for(int lost=0;lost<limbs.length;lost++)for(int tick=1;tick<=18;tick++){
            f.tickCount=tick;f.deathTime=tick;
            rig.motion.pose(f,0,0,tick+.25f,15,-12);
            var part=lost==0?null:rig.require(limbs[lost]);
            // Displace the group deliberately so a single shared lift cannot pass.
            var group=new java.util.HashSet<Rig.Bone>();
            for(var b:rig.parts.values())if(b==part || group.contains(b.parent)){
                group.add(b);b.world.translateLocal(5,7,0);
            }
            rig.motion.ground(tick+.25f,lost);
            double roll=Math.min(1,Math.sqrt((tick+.25-1)/20*1.6))*Math.PI/2;
            var rotation=new org.joml.Matrix4f().rotateZ((float)roll).scale(-1,-1,1).translate(0,-24,0);
            float body=Float.POSITIVE_INFINITY,piece=Float.POSITIVE_INFINITY;
            for(var b:rig.parts.values())for(var face:b.faces)for(var corner:face.verts()){
                b.world.transformPosition(corner,vertex);
                rotation.transformPosition(vertex);
                if(group.contains(b))piece=Math.min(piece,vertex.y);
                else body=Math.min(body,vertex.y);
            }
            groundError=Math.max(groundError,Math.abs(body));
            if(lost!=0)groundError=Math.max(groundError,Math.abs(piece));
            socket.world.transformPosition(socket.pivot,vertex);
            itemOrigin(renderer,dir);
            originError=Math.max(originError,dir.distance(vertex));
            groundCount++;
        }
        check(groundError<.01f,"ground contact "+groundError);
        check(originError<.001f,"falling weapon contact "+originError);
        FieldTest.log("PASS synthetic aim and ground "+BuiltInRegistries.ENTITY_TYPE.getKey(f.getType())
                +" aimSamples="+aimCount+" forwardError="+angleError+" falls="+groundCount
                +" contactError="+groundError+" socketError="+originError);
    }
}
