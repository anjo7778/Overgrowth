package dev.sectorfall;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static dev.sectorfall.Rig.RAD;

/** Matrices map model-space bind coordinates to model-space animated coordinates. */
final class Motion {
    private final Rig rig;
    private final Rig.Bone torso,pelvis,head,neck,socket;
    private final Chain right,left,legR,legL;
    private final Vector3f handPos=new Vector3f(),support=new Vector3f();
    private final Quaternionf weapon=new Quaternionf(),handTurn=new Quaternionf();
    private final Vector3f target=new Vector3f(),a=new Vector3f(),d=new Vector3f(),
            bend=new Vector3f(),mid=new Vector3f(),end=new Vector3f(),rest=new Vector3f(),delta=new Vector3f();
    private final Quaternionf turn=new Quaternionf();
    private float travelX,travelZ;

    private static final class Chain {
        final Rig.Bone top,lower,tip;
        final float upperLength,lowerLength;
        Chain(Rig rig,String side,boolean arm){
            top=rig.require(side+(arm?"_arm":"_leg"));
            lower=rig.require(side+(arm?"_forearm":"_shin"));
            tip=rig.require(side+(arm?"_hand":"_foot"));
            upperLength=top.pivot.distance(lower.pivot);lowerLength=lower.pivot.distance(tip.pivot);
            if(upperLength<.01f||lowerLength<.01f)throw new IllegalArgumentException();
        }
    }
    Motion(Rig rig){
        this.rig=rig;
        pelvis=rig.require("pelvis");torso=rig.require("torso");
        neck=rig.parts.get("neck");head=rig.require("head");
        socket=rig.require("weapon_socket");
        right=new Chain(rig,"right",true);left=new Chain(rig,"left",true);
        legR=new Chain(rig,"right",false);legL=new Chain(rig,"left",false);
    }
    private void align(Rig.Bone bone,Vector3f next,Vector3f from,Vector3f to){
        rest.set(next).sub(bone.pivot).normalize();
        delta.set(to).sub(from).normalize();
        turn.rotationTo(rest,delta);
        bone.world.translation(from).rotate(turn).translate(-bone.pivot.x,-bone.pivot.y,-bone.pivot.z);
    }
    // Clamp to the reach annulus. The pole vector keeps elbows outside the chest and knees forward.
    private void solve(Chain c,Vector3f goal,float poleX,float poleY,float poleZ,Quaternionf tipRotation){
        c.top.parent.world.transformPosition(c.top.pivot,a);
        d.set(goal).sub(a);
        float length=d.length();
        if(length<.0001f)d.set(0,1,0);else d.div(length);
        float u=c.upperLength,v=c.lowerLength;
        float reach=Mth.clamp(length,Math.abs(u-v)+.001f,u+v-.001f);
        float along=(u*u-v*v+reach*reach)/(2*reach);
        bend.set(poleX,poleY,poleZ);
        bend.fma(-bend.dot(d),d);
        if(bend.lengthSquared()<.0001f){
            if(Math.abs(d.x)<.9f)bend.set(1,0,0);else bend.set(0,1,0);
            bend.fma(-bend.dot(d),d);
        }
        bend.normalize();
        mid.set(a).fma(along,d).fma((float)Math.sqrt(Math.max(0,u*u-along*along)),bend);
        end.set(a).fma(reach,d);
        align(c.top,c.lower.pivot,a,mid);align(c.lower,c.tip.pivot,mid,end);
        var t=c.tip.pivot;
        c.tip.world.translation(end).rotate(tipRotation).translate(-t.x,-t.y,-t.z);
    }
    private void foot(Chain c,float cycle,float weight,float run,float fall){
        float k=cycle-(float)Math.floor(cycle);
        float swing=Math.max(0,k*2-1);
        float stance=k<.5f?4*k-1:1-2*swing*swing*(3-2*swing);
        float lift=Mth.sin(swing*Mth.PI)*weight;
        // On the ground, displace the stance foot against actual movement, including strafing.
        float slide=stance*6*Mth.clamp(weight*3,0,1);
        target.set(c.tip.pivot).add(travelX*slide,-lift*(1.8f+run)-fall*2,travelZ*slide+fall*3);
        handTurn.rotationX((.26f+c.tip.pose.x*.002f)*lift+fall*.8f);
        solve(c,target,0,0,-1,handTurn);
    }
    private void arm(Chain c,boolean main,float service,float fall){
        float side=main?-1:1;
        handTurn.set(weapon).rotateX(-Mth.HALF_PI+service*.25f+fall*.8f);
        target.set(socket.pivot).sub(right.tip.pivot);
        if(!main)target.x=-target.x;
        target.rotate(handTurn).negate().add(main?handPos:support);
        solve(c,target,side*(neck==null?1.2f:.8f),1,.7f,handTurn);
    }
    void pose(Fighter f,float walk,float amount,float age,float yaw,float pitch){
        float partial=Mth.clamp(age-f.tickCount,0,1);
        float fall=f.deathTime>0?Mth.clamp((f.deathTime+partial)/15f,0,1):0;
        fall=fall*fall*(3-2*fall);
        float speed=Mth.lerp(partial,f.prevPace,f.pace);
        float w=Mth.clamp((speed+amount)*.6f,0,1)*(1-fall);
        float run=Mth.clamp((speed-.48f)*2.4f,0,1);
        float cycle=(f.strideDistance-(1-partial)*f.stepTravel)/24;
        travelX=f.travelX;travelZ=f.travelZ;
        float stride=Mth.sin(cycle*Mth.TWO_PI)*w;
        float bob=Mth.cos(cycle*2*Mth.TWO_PI)*w;
        float breath=Mth.sin(age*.095f+f.getId())*(1-w);
        float hit=Mth.sin(Mth.clamp((f.hurtTime-partial)/10f,0,1)*Mth.PI);
        float service=Mth.lerp(partial,f.prevService,f.serviceWeight)*(1-fall);
        float aim=Mth.lerp(partial,f.prevAim,f.aimWeight)*(1-service)*(1-fall);
        float kick=Mth.lerp(partial,f.prevShot,f.shotWeight)*(1-fall);
        float h=Mth.clamp(Mth.wrapDegrees(yaw),-65,65),p=Mth.clamp(pitch,-50,50);
        rig.require("root").world.identity();
        pelvis.inherit();
        pelvis.world.translate(0,.18f+Mth.clamp(w*3,0,1)*(1.1f+.85f*Mth.cos(cycle*2*Mth.TWO_PI)),0);
        pelvis.turn(0,stride*4,fall*7);
        torso.inherit();
        // Turn the shoulders with the raised rifle so the support arm stays in reach.
        float shoulders=h*(.16f+.56f*aim),remaining=h-shoulders;
        torso.turn(1.4f*breath+run*7*w-hit*11+fall*18,
                stride*(torso.pose.y*.2f-3)+shoulders,hit*5+fall*12);
        if(neck!=null){neck.inherit();neck.turn(.4f*p+.8f*breath,remaining*.36f,0);}
        head.inherit();
        head.turn((neck==null?1:.6f)*p-9*hit+22*fall,(neck==null?1:.64f)*remaining,-6*hit);
        foot(legR,cycle,w,run,fall);foot(legL,cycle+.5f,w,run,fall);

        float elevation=24*(1-aim)+p*aim-6*kick+service*20+fall*42;
        // Model forward is -Z. The head and held item share the same yaw convention.
        weapon.rotationYXZ(h*(.45f+.55f*aim)*RAD,elevation*RAD,(service*30+stride*2)*RAD);
        handPos.set(-2.5f,right.top.pivot.y+6.6f-4.6f*aim+service*2,
                -4.8f+kick*.95f+service*.8f+fall*3);
        torso.world.transformPosition(handPos);
        arm(right,true,service,fall);
        socket.inherit();
        socket.world.transformPosition(socket.pivot,handPos);
        // Slide the support contact back along the handguard if it would hyperextend the arm.
        float offset=(f.droid()?-4.4f:-5.8f)+service*3;
        left.top.parent.world.transformPosition(left.top.pivot,a);
        for(int i=0;i<10;i++){
            support.set(.45f+service*1.5f,.35f+service*2,offset).rotate(weapon).add(handPos);
            target.set(socket.pivot).sub(right.tip.pivot);
            target.x=-target.x;
            target.rotate(handTurn).negate().add(support);
            if(target.distance(a)<left.upperLength+left.lowerLength-.03f || offset>=-1)break;
            offset+=.45f;
        }
        arm(left,false,service,fall);

        if(f.lost()!=0 && fall>0){
            Chain c=switch(f.lost()){case 1->left;case 2->right;case 3->legL;default->legR;};
            c.top.world.translateLocal(0,10*fall,fall*9);
            c.lower.world.translateLocal(0,10*fall,fall*9);
            c.tip.world.translateLocal(0,10*fall,fall*9);
            if(c==right){socket.inherit();handPos.add(0,10*fall,fall*9);}
        }
        for(var b:rig.parts.values()){
            if(b==head||b==neck||b==pelvis||b==torso||b.parent==null||b==socket)continue;
            if(b.parent==pelvis||b.parent==torso||b==left.lower||b==right.lower||b==legL.lower||b==legR.lower
                    ||b==left.tip||b==right.tip||b==legL.tip||b==legR.tip)continue;
            b.inherit();
            if(b.name.endsWith("pauldron"))b.turn(0,0,b.name.startsWith("right")?5:-5);
            else if(b.name.endsWith("kneepad"))b.world.translateLocal(0,0,-.14f);
            else {
                float grip=1-service*.45f;
                float curl=b.name.contains("thumb")?-21:b.name.contains("index")?16:29;
                if(b.name.startsWith("left_"))curl=-curl;
                b.turn(b.pose.x*.32f+curl*grip,b.pose.y*.3f,b.pose.z*.3f);
            }
        }
    }
    // Vanilla rolls around the feet. Project the baked corners onto the ground normal
    // after that roll, keeping a separated limb independent of the rest of the body.
    private static boolean detached(Rig.Bone bone,Rig.Bone limb){
        if(limb==null)return false;
        for(var b=bone;b!=null;b=b.parent)if(b==limb)return true;
        return false;
    }
    void ground(float death,int lost){
        float roll=Mth.HALF_PI*Math.min(1,Mth.sqrt(Math.max(0,(death-1)*.08f)));
        float sx=Mth.sin(roll),cy=Mth.cos(roll);
        Rig.Bone limb=switch(lost){
            case 1->left.top; case 2->right.top; case 3->legL.top; case 4->legR.top;
            default->null;
        };
        float body=Float.NEGATIVE_INFINITY,part=Float.NEGATIVE_INFINITY;
        for(var b:rig.parts.values()){
            if(b.corners.isEmpty())continue;
            var m=b.world;
            float x=sx*m.m00()+cy*m.m01(),y=sx*m.m10()+cy*m.m11(),z=sx*m.m20()+cy*m.m21();
            float distance=Float.NEGATIVE_INFINITY;
            if(rig.layered){
                // Hidden plates and discarded detail must not lift the visible body.
                for(var face:b.faces)if(face.visible(rig.mask,rig.cutoff))for(var point:face.verts())
                    distance=Math.max(distance,x*point.x+y*point.y+z*point.z);
            }else{
                for(var box:b.corners)for(var point:box)
                    distance=Math.max(distance,x*point.x+y*point.y+z*point.z);
            }
            distance+=sx*m.m30()+cy*(m.m31()-24);
            if(detached(b,limb))part=Math.max(part,distance);
            else body=Math.max(body,distance);
        }
        if(!Float.isFinite(body))return;
        if(!Float.isFinite(part))part=body;
        for(var b:rig.parts.values()){
            float lift=detached(b,limb)?part:body;
            b.world.translateLocal(-sx*lift,-cy*lift,0);
        }
        socket.world.transformPosition(socket.pivot,handPos);
    }
    void hand(PoseStack stack,boolean main){
        if(!main){stack.scale(.0001f,.0001f,.0001f);return;}
        stack.translate(handPos.x/16,handPos.y/16,handPos.z/16);
        stack.mulPose(weapon);
        // ItemInHandLayer expects a shoulder transform. Undo its later (1,2,-10)
        // pixel translation in weapon space so the item origin lands on the socket.
        stack.translate(1f/16,2f/16,10f/16);
        stack.mulPose(turn.rotationX(-Mth.HALF_PI));
    }
}
