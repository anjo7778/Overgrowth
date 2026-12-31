package dev.overgrowth.casualties;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.plant.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import java.util.*;

@EventBusSubscriber(modid = Overgrowth.ID)
public final class Trauma {
    static final String KEY = "overgrowth:trauma_v1";
    static final ResourceLocation LOSS = ResourceLocation.fromNamespaceAndPath(Overgrowth.ID,"part_loss");
    public enum Condition { FIT, BLEEDING, DOWN, STABLE, RECOVERING, EVACUATED }
    public enum Change { SEVERED, ORGAN }
    /** Resolve an exact server hit without repeating damage or storing projectile references. */
    public static final class Locate extends Event {
        public final Mob victim;
        public final DamageSource source;
        private String part;
        private Locate(Mob m,DamageSource source,String fallback) {
            this.victim=m;
            this.source=source;
            this.part=fallback;
        }
        public String part() { return part; }
        public void select(String id) {
            for (var candidate:Anatomy.profiles.get(profile(victim))) {
                if (candidate.id().equals(id)) { part=id; return; }
            }
        }
    }
    public static final class Injury extends Event {
        public final Mob victim;
        public final String part;
        public final Change change;
        public final DamageSource source;
        private Injury(Mob m, Anatomy.Part p, DamageSource s) {
            victim=m; part=p.id(); source=s;
            change=p.organ()?Change.ORGAN:Change.SEVERED;
        }
    }

    static String profile(Mob m) {
        var key=BuiltInRegistries.ENTITY_TYPE.getKey(m.getType());
        return key.getNamespace().equals(Overgrowth.ID) ? key.getPath() : "";
    }
    static CompoundTag read(Mob m) { return m.getPersistentData().getCompound(KEY); }
    static CompoundTag create(Mob m) {
        var root=m.getPersistentData();
        if (!root.contains(KEY)) root.put(KEY,new CompoundTag());
        return read(m);
    }
    public static Condition condition(Mob m) { return condition(read(m)); }
    static Condition condition(CompoundTag t) {
        return switch(t.getString("state")) {
            case "BLEEDING" -> Condition.BLEEDING;
            case "DOWN" -> Condition.DOWN;
            case "STABLE" -> Condition.STABLE;
            case "RECOVERING" -> Condition.RECOVERING;
            case "EVACUATED" -> Condition.EVACUATED;
            default -> Condition.FIT;
        };
    }
    public static boolean lost(Mob m,String id) { return read(m).getBoolean("lost."+id); }
    public static boolean canFire(Mob m) {
        return !disabled(condition(m)) && !lost(m,"right_arm") && !lost(m,"launcher");
    }
    static boolean disabled(Condition c) { return c!=Condition.FIT && c!=Condition.BLEEDING; }

    @SubscribeEvent
    public static void bramble(PlantEvent.Hit e) {
        hit(e.plant,e.source,e.healthLost);
    }
    @SubscribeEvent
    public static void damage(LivingDamageEvent.Post e) {
        if (e.getEntity() instanceof Mob m && !(m instanceof Brambleback)
                && m.level() instanceof ServerLevel && !Medicine.bleedTick(m)
                && Anatomy.profiles.containsKey(profile(m))) hit(m,e.getSource(),e.getNewDamage());
    }

    static Vec3 impulse(Mob m,DamageSource s) {
        Entity d=s.getDirectEntity();
        Vec3 v=d!=null && d!=s.getEntity()?d.getDeltaMovement():Vec3.ZERO;
        if (v.lengthSqr()<1e-6 && s.getSourcePosition()!=null)
            v=m.getBoundingBox().getCenter().subtract(s.getSourcePosition());
        return v.normalize().scale(.22);
    }
    private static String region(Mob m,DamageSource s) {
        Entity d=s.getDirectEntity();
        Vec3 p=m.getBoundingBox().getCenter();
        if (d!=null && d!=s.getEntity()) {
            Vec3 v=impulse(m,s).scale(8);
            p=m.getBoundingBox().clip(d.position().subtract(v),d.position().add(v)).orElse(p);
        }
        double h=(p.y-m.getY())/m.getBbHeight();
        double yaw=Math.toRadians(m.yBodyRot);
        double x=((p.x-m.getX())*Math.cos(yaw)+(p.z-m.getZ())*Math.sin(yaw))/m.getBbWidth();
        String side=x>0?"left":"right";
        return switch(profile(m)) {
            case "rifleman" -> h>.83?"head":h<.43?side+"_leg":Math.abs(x)>.31?side+"_arm":h>.61?"lung":"liver";
            case "dewcradle" -> h>.65?"canopy":"pod_a";
            case "gutmaw" -> h>.7?"jaw_lobe_"+side:"stomach";
            case "ironbark" -> h>.8?"head":"heartwood";
            case "thornmaw" -> h>.75?"jaw_upper":"throat_sac";
            default -> h>.8?"launcher":h<.29?"claw_front_"+side+"_lower":"sap_bladder";
        };
    }

    private static void hit(Mob m,DamageSource source,float amount) {
        if (!(amount>0) || !(m.level() instanceof ServerLevel)) return;
        var t=create(m);
        Locate location=new Locate(m,source,region(m,source));
        NeoForge.EVENT_BUS.post(location);
        String id=location.part();
        var parts=Anatomy.profiles.get(profile(m));
        float fraction=m.getHealth()/m.getMaxHealth();
        int stage=m instanceof Brambleback b?b.damageStage(m.getHealth()):
                fraction<=.15f?3:fraction<=.45f?2:fraction<=.75f?1:0;
        t.putString("wound",id);
        boolean severe=false;
        for (var part:parts) {
            String key=part.id();
            if (t.getBoolean("lost."+key)) continue;
            boolean staged=part.stage()>0 && part.stage()<=stage;
            if (!staged && !key.equals(id)) continue;
            if (key.equals(id)) {
                float total=t.getFloat("damage."+key)+amount;
                t.putFloat("damage."+key,total);
                // Living soldiers cannot lose their head.
                if (!staged && (total<m.getMaxHealth()*part.fraction() ||
                        (m instanceof Rifleman && key.equals("head") && m.isAlive()))) continue;
            }
            t.putBoolean("lost."+key,true);
            severe=true;
            NeoForge.EVENT_BUS.post(new Injury(m,part,source));
        }
        if (m instanceof Rifleman r && m.isAlive()) Medicine.wound(r,t,severe,amount);
        apply(m);
        TraumaSync.send(m,impulse(m,source),1);
    }

    @SubscribeEvent
    public static void target(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent e) {
        if (e.getEntity() instanceof Rifleman r && !r.level().isClientSide
                && e.getNewAboutToBeSetTarget()!=null && !canFire(r)) e.setCanceled(true);
    }

    static void modifier(AttributeInstance a,double penalty) {
        if (a==null) return;
        a.removeModifier(LOSS);
        if (penalty>0) a.addTransientModifier(new AttributeModifier(LOSS,-penalty,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
    static void apply(Mob m) {
        int legs=0;
        for (var p:Anatomy.profiles.get(profile(m))) {
            String id=p.id();
            if ((id.endsWith("_leg") || id.startsWith("leg_") || id.startsWith("claw_") || id.startsWith("root_")
                    || id.startsWith("grip_") || id.startsWith("stilt_")) && lost(m,id)) legs++;
        }
        modifier(m.getAttribute(Attributes.MOVEMENT_SPEED),Math.min(.85,legs*.35));
        if (!(m instanceof Rifleman)) modifier(m.getAttribute(Attributes.ATTACK_DAMAGE),
                lost(m,"launcher")||lost(m,"jaw_upper")?.75:
                lost(m,"sap_bladder")||lost(m,"heartwood")||lost(m,"stomach")||lost(m,"throat_sac")?.4:0);
        if (m instanceof Rifleman && !canFire(m)) {
            m.setTarget(null);
            m.setAggressive(false);
        }
        if (m instanceof Rifleman && disabled(condition(m))) {
            m.getNavigation().stop();
            if (!m.isNoAi()) {
                create(m).putBoolean("paused",true);
                m.setNoAi(true);
            }
        } else if (read(m).getBoolean("paused")) {
            read(m).remove("paused");
            m.setNoAi(false);
        }
    }
}
