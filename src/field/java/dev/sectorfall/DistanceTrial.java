package dev.sectorfall;

import java.util.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import static dev.sectorfall.FieldTest.*;
import static dev.sectorfall.TierCheck.Mode.*;

/** Render-only comparison on generated actors in disposable field worlds. */
final class DistanceTrial {
    // Four balanced blocks. Every setting occupies each position once.
    static final TierCheck.Mode[] PLAN={
        FULL,LOD,COMBINED,DISTANT,
        LOD,DISTANT,FULL,COMBINED,
        DISTANT,COMBINED,LOD,FULL,
        COMBINED,FULL,DISTANT,LOD
    };
    static long humanoid,mechanical,propQuads,signature;
    static long identity,bodyQuads,nearH,nearM,farH,farM,farQuads;
    static final Set<Fighter> far=Collections.newSetFromMap(new WeakHashMap<>());
    static Fighter pending;
    private static ItemStack original;
    static boolean reduced(float distance,boolean previouslyFar){
        return distance>=(previouslyFar?32:36);
    }
    static void thresholds(){
        int changes=0;
        boolean previous=false;
        for(float d:new float[]{8,31,35,36,35,34,33,35,32,31.9f,32,33,34,35,12}){
            boolean next=reduced(d,previous);
            if(previous!=next)changes++;
            if(d<32)check(!next,"near item changed");
            previous=next;
        }
        check(changes==2 && !previous,"weapon chatter");
        log("PASS weapon hysteresis enter=36 exitBelow=32 changes="+changes);
    }
    // Isolate the normal item layer for one client render only, after pose evaluation.
    // Restore the exact stack object in RenderLivingEvent.Post before the next render.
    static boolean begin(Fighter actor,float distance){
        if(!actor.isAlive() || actor.isInvisible() || actor.deathTime>0 || actor.hurtTime>0)return false;
        var stack=actor.getMainHandItem();
        if(stack.isEmpty())return false;
        boolean use=reduced(distance,far.contains(actor));
        if(!use){far.remove(actor);return false;}
        var gun=com.tacz.guns.api.item.IGun.getIGunOrNull(stack);
        if(gun==null || !gun.getGunId(stack).equals(Armory.id(actor.droid())))return false;
        check(actor.level().isClientSide() && pending==null && distance>=32,"invalid item scope");
        far.add(actor);pending=actor;original=stack;
        actor.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        return true;
    }
    static void restore(){
        if(pending==null)return;
        var actor=pending;
        actor.setItemSlot(EquipmentSlot.MAINHAND,original);
        check(actor.getMainHandItem()==original,"item restoration");
        pending=null;original=null;
    }
    static void reset(){
        humanoid=mechanical=propQuads=signature=0;
    }
    static void verify(int pass){
        var mode=TierCheck.mode;
        boolean bodies=mode==LOD || mode==COMBINED;
        boolean weapons=mode==DISTANT || mode==COMBINED;
        if(pass==0)identity=signature;
        if(pass==1)bodyQuads=Meter.quads;
        if(pass==2){
            nearH=TierCheck.trooperDraws;nearM=TierCheck.droidDraws;
            farH=humanoid;farM=mechanical;farQuads=propQuads;
        }
        check(identity==signature && signature!=0,"formation changed");
        check(Meter.quads==(bodies?bodyQuads:TierCheck.referenceQuads) && (!bodies || bodyQuads>0
                && bodyQuads<TierCheck.referenceQuads),"body sample mismatch");
        check(TierCheck.armed+TierCheck.proxies==TierCheck.poses && humanoid+mechanical==TierCheck.proxies,
                "duplicate or missing hand");
        if(weapons){
            check(nearH>0 && nearM>0 && farH>0 && farM>0 && farQuads>0 && farH==humanoid && farM==mechanical
                && nearH==TierCheck.trooperDraws && nearM==TierCheck.droidDraws && farQuads==propQuads,
                "weapon mix changed");
        }else check(TierCheck.proxies==0 && propQuads==0,"unexpected proxy");
        log(String.format(Locale.ROOT,"DISTANCE pass=%d farH=%.1f farM=%.1f propQuads=%.1f",
            pass,humanoid/(double)TierCheck.FRAMES,mechanical/(double)TierCheck.FRAMES,propQuads/(double)TierCheck.FRAMES));
    }
}
