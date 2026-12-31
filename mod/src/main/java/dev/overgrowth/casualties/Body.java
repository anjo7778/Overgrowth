package dev.overgrowth.casualties;

import dev.overgrowth.infantry.Rifleman;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.*;
import java.util.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A hip, neck, skull, two hands and two feet. Shoulder sockets follow the torso. */
final class Body {
    static final String[] IDS={"chest","head","left_arm","right_arm","left_leg","right_leg"};
    static ModelPart[] bones(HumanoidModel<?> m) {
        return new ModelPart[]{m.body,m.head,m.leftArm,m.rightArm,m.leftLeg,m.rightLeg};
    }
    static Quaternionf[] capture(HumanoidModel<?> m,float yaw) {
        ModelPart[] bones=bones(m);
        Quaternionf[] pose=new Quaternionf[6];
        for(int i=0;i<6;i++) {
            ModelPart b=bones[i];
            pose[i]=new Quaternionf().rotationY((float)Math.toRadians(180-yaw)).rotateZ((float)Math.PI)
                    .rotateZYX(b.zRot,b.yRot,b.xRot);
        }
        return pose;
    }
    static Vec3 rotate(Quaternionf q,double x,double y,double z) {
        Vector3f v=q.transform(new Vector3f((float)x,(float)y,(float)z));
        return new Vec3(v.x,v.y,v.z);
    }
    final UUID owner,battle;
    final Quaternionf[] pose=new Quaternionf[6];
    final Vec3[] previous=new Vec3[7], point=new Vec3[7], velocity=new Vec3[7];
    final boolean[] show=new boolean[6];
    final int fragment;
    int life,quiet;
    boolean asleep;
    Body(Rifleman r,TraumaSync hit,Quaternionf[] initial,int fragment) {
        owner=r.getUUID();
        battle=hit.battle();
        this.fragment=fragment;
        life=fragment<0?360:110;
        for(int i=0;i<6;i++) {
            pose[i]=initial==null?new Quaternionf().rotationY((float)Math.toRadians(180-r.yBodyRot))
                    .rotateZ((float)Math.PI):new Quaternionf(initial[i]);
            show[i]=fragment<0?(i==0 || !hit.lost().contains(IDS[i])):fragment==i;
        }
        point[0]=r.position().add(0,.76,0);
        if(initial!=null && (Trauma.disabled(hit.state()) || hit.balance()==Balance.FALLEN))
            point[0]=r.position().add(0,.32,0).add(rotate(pose[0],0,-.76,0));
        point[1]=point[0].add(rotate(pose[0],0,-.75,0));
        for(int i=1;i<6;i++) point[i+1]=socket(i).add(rotate(pose[i],0,length(i),0));
        if(fragment>0) point[0]=socket(fragment);
        Vec3 drift=r.getDeltaMovement();
        if(drift.lengthSqr()>1) drift=drift.normalize();
        for(int i=0;i<7;i++) {
            previous[i]=point[i];
            velocity[i]=drift.add(hit.push().scale(i>0 && IDS[i-1].equals(hit.wound())?1.7:.55))
                    .add(0,fragment>0?.15:0,i==1?.06:0);
        }
    }
    static double length(int i) { return i==1?-.29:i<=3?.61:.7; }
    Vec3 socket(int i) {
        if(i==1) return point[1];
        double sign=i%2==0?1:-1;
        return (i<=3?point[1]:point[0]).add(rotate(pose[0],sign*(i<=3?.31:.12),i<=3?.125:0,0));
    }
    static void align(Quaternionf q,Vec3 direction,double sign) {
        if(direction.lengthSqr()<1e-7) return;
        Vec3 a=rotate(q,0,Math.signum(sign),0), b=direction.normalize();
        q.premul(new Quaternionf().rotationTo((float)a.x,(float)a.y,(float)a.z,
                (float)b.x,(float)b.y,(float)b.z)).normalize();
    }
    boolean active(int i) { return i==0 || show[i-1]; }
    /** Cosmetic follow-up only. A projectile may wake one existing body, never create a kill. */
    boolean strike(Vec3 from,Vec3 to) {
        if(fragment>=0 || life>355) return false;
        Vec3 delta=to.subtract(from);
        double length=delta.lengthSqr();
        if(length<.001) return false;
        double along=Math.clamp(point[0].subtract(from).dot(delta)/length,0d,1d);
        if(point[0].distanceToSqr(from.add(delta.scale(along)))>4) return false;
        int nearest=-1;
        double best=Double.MAX_VALUE;
        for(int i=0;i<7;i++) if(active(i)) {
            double u=Math.clamp(point[i].subtract(from).dot(delta)/length,0d,1d);
            double distance=point[i].distanceToSqr(from.add(delta.scale(u)));
            double radius=i<3?.26:.16;
            if(distance<radius*radius && distance<best) { nearest=i; best=distance; }
        }
        if(nearest<0) return false;
        asleep=false;
        quiet=0;
        velocity[nearest]=delta.normalize().scale(Math.min(.4,Math.sqrt(length)*.18)).add(0,.055,0);
        return true;
    }
    void solve(int i) {
        int root=fragment>0 || i==0 || i>=4?0:1;
        Vec3 anchor=fragment>0 || i==0?point[0]:socket(i);
        Vec3 delta=point[i+1].subtract(anchor);
        double span=i==0?-.75:length(i);
        Vec3 axis=delta.lengthSqr()<1e-8?rotate(pose[i],0,Math.signum(span),0):delta.normalize();
        if(i>0 && fragment<0) {
            Vec3 rest=rotate(pose[0],0,Math.signum(span),0);
            double limit=i==1?.63:i>=4?-.12:-.85;
            double dot=axis.dot(rest);
            if(dot<limit) {
                Vec3 tangent=axis.subtract(rest.scale(dot));
                if(tangent.lengthSqr()<1e-7) tangent=rotate(pose[0],0,0,1);
                axis=rest.scale(limit).add(tangent.normalize().scale(Math.sqrt(1-limit*limit)));
            }
        }
        Vec3 correction=delta.subtract(axis.scale(Math.abs(span)));
        double weight=i==0 || fragment>0?.5:.16;
        point[root]=point[root].add(correction.scale(weight));
        point[i+1]=point[i+1].subtract(correction.scale(1-weight));
        align(pose[i],axis,span);
    }
    void step(ClientLevel world) {
        if(asleep) return;
        for(int i=0;i<7;i++) if(active(i)) {
            previous[i]=point[i];
            point[i]=point[i].add(velocity[i].scale(.97)).add(0,-.055,0);
        }
        for(int pass=0;pass<4;pass++)
            for(int i=0;i<6;i++) if(show[i]) solve(i);
        double peak=0;
        for(int i=0;i<7;i++) if(active(i)) {
            Vec3 start=previous[i], move=point[i].subtract(start);
            double radius=i==2?.21:i<2?.15:.095;
            AABB box=new AABB(start,start).inflate(radius);
            Vec3 actual=net.minecraft.world.entity.Entity.collideBoundingBox(null,move,box,world,List.of());
            point[i]=start.add(actual);
            velocity[i]=actual.scale(actual.y>move.y+.0001?.56:.96);
            peak=Math.max(peak,actual.lengthSqr());
        }
        quiet=peak<.00018?quiet+1:0;
        if(quiet>=10) {
            asleep=true;
            System.arraycopy(point,0,previous,0,7);
        }
    }
}
