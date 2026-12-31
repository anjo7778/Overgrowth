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
        if(!key.getNamespace().equals(Overgrowth.ID)) return "";
        return key.getPath().equals("civilian")?"rifleman":key.getPath();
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
    public static boolean lost(Mob m,String id) {
        CompoundTag t=read(m);
        return t.getBoolean("lost."+id) || Physiology.disconnected(profile(m),id,t);
    }
    public static boolean torn(Mob m,String id) { return read(m).getBoolean("tear."+id) && !lost(m,id); }
    public static Balance balance(Mob m) { return Balance.read(read(m)); }
    public static List<CompoundTag> history(Mob m) {
        var list=read(m).getList("history",net.minecraft.nbt.Tag.TAG_COMPOUND);
        var result=new ArrayList<CompoundTag>();
        for(int i=0;i<list.size();i++) result.add(list.getCompound(i).copy());
        return List.copyOf(result);
    }
    public static boolean canFire(Mob m) {
        if(!m.getPersistentData().contains(KEY)) return true;
        return !disabled(condition(m)) && !balance(m).prone() && !lost(m,"right_arm")
                && !torn(m,"right_arm") && !lost(m,"launcher") && !lost(m,"pressure_sac")
                && !lost(m,"pod_main") && !lost(m,"seed_chamber_main");
    }
    public static boolean canGrab(Mob m) {
        return m.isAlive() && !balance(m).prone() && !lost(m,"tongue_1") && !lost(m,"root_tongue");
    }
    public static boolean canHeal(Mob m) {
        return m.isAlive() && !balance(m).prone() && !lost(m,"balm_reservoir")
                && !(lost(m,"pod_a") && lost(m,"pod_b") && lost(m,"pod_c"));
    }
    @SubscribeEvent
    public static void tick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post e) {
        if(e.getEntity() instanceof Mob m && m.level() instanceof ServerLevel && m.isAlive()
                && m.getPersistentData().contains(KEY)) Balance.tick(m,read(m));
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
            v=m.getBoundingBox().getCenter().subtract(d instanceof LivingEntity attacker?
                    attacker.getBoundingBox().getCenter():s.getSourcePosition());
        return v.normalize().scale(.22);
    }
    private static String region(Mob m,Impact hit) {
        double h=hit.point().y/m.getBbHeight();
        double x=hit.point().x/m.getBbWidth();
        String side=x>0?"left":"right";
        return switch(profile(m)) {
            case "rifleman" -> h>.83?"head":h<.43?side+"_leg":Math.abs(x)>.31?side+"_arm":h>.61?"lung":"liver";
            case "dewcradle" -> h>.65?"canopy":"pod_a";
            case "gutmaw" -> h>.7?Math.abs(x)<.12?"tongue_1":"jaw_lobe_"+side:"stomach";
            case "ironbark" -> h>.8?"head":"heartwood";
            case "thornmaw" -> h>.75?"jaw_upper":"throat_sac";
            case "sunveil" -> h<.28?"leg_front_"+side+"_lower":"balm_reservoir";
            case "rattlepod" -> h>.7?"pod_main":h<.3?"leg_front_"+side+"_lower":"pressure_sac";
            default -> h>.8?"launcher":h<.29?"claw_front_"+side+"_lower":"sap_bladder";
        };
    }

    private static void hit(Mob m,DamageSource source,float amount) {
        if (!(amount>0) || !Float.isFinite(amount) || !(m.level() instanceof ServerLevel)) return;
        var t=create(m);
        String species=profile(m);
        Impact impact=Impact.resolve(m,source,amount);
        Locate location=new Locate(m,source,region(m,impact));
        NeoForge.EVENT_BUS.post(location);
        String id=location.part();
        String cover=Physiology.cover(id,impact.point().x>0,t);
        if(!cover.isEmpty() && !lost(m,cover)) id=cover;
        float fraction=m.getHealth()/m.getMaxHealth();
        int stage=m instanceof Brambleback b?b.damageStage(m.getHealth()):
                fraction<=.15f?3:fraction<=.45f?2:fraction<=.75f?1:0;
        t.putString("wound",id);
        Set<String> affected=new LinkedHashSet<>();
        affected.add(id);
        List<Anatomy.Part> losses=new ArrayList<>();
        for(var part:Anatomy.profiles.get(species)) {
            String key=part.id();
            if(t.getBoolean("lost."+key) || Physiology.disconnected(species,key,t)) continue;
            boolean staged=part.stage()>0 && part.stage()<=stage;
            if(!staged && !key.equals(id)) continue;
            if(key.equals(id)) {
                float total=t.getFloat("damage."+key)+impact.tissue(m,part.organ());
                t.putFloat("damage."+key,total);
                float threshold=m.getMaxHealth()*part.fraction();
                if(m instanceof Rifleman && key.equals("head") && m.isAlive()) continue;
                if(!staged && total<threshold) {
                    if(!part.organ() && total>=threshold*.55f) t.putBoolean("tear."+key,true);
                    continue;
                }
            }
            t.remove("tear."+key);
            t.putBoolean("lost."+key,true);
            losses.add(part);
            affected.add(key);
        }
        // A severed parent takes its attached children with it. Only the root spawns debris.
        for(var part:losses) if(Physiology.disconnected(species,part.id(),t))
            t.remove("lost."+part.id());
        for(var p:Anatomy.profiles.get(species)) if(Physiology.disconnected(species,p.id(),t)) {
            if(!t.getBoolean("lost."+p.id())) affected.add(p.id());
            t.remove("tear."+p.id());
        }
        impact.save(t,id,affected,m.level().getGameTime());
        if(m instanceof Rifleman r && m.isAlive())
            Medicine.wound(r,t,!losses.isEmpty() || lost(m,"lung") || lost(m,"liver"),amount);
        Balance.strike(m,t,impact);
        apply(m);
        for(var part:losses) if(!Physiology.disconnected(species,part.id(),t))
            NeoForge.EVENT_BUS.post(new Injury(m,part,source));
        TraumaSync.send(m,impact.impulse(),1);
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
        float legs=Balance.supports(profile(m),read(m));
        double slow=Math.min(.85,legs*.35+(lost(m,"lung")?.18:0));
        modifier(m.getAttribute(Attributes.MOVEMENT_SPEED),Math.max(slow,balance(m).slow));
        if (!profile(m).equals("rifleman")) modifier(m.getAttribute(Attributes.ATTACK_DAMAGE),
                lost(m,"launcher")||lost(m,"jaw_upper")||lost(m,"head")?.75:
                lost(m,"jaw_lobe_left")||lost(m,"jaw_lobe_right")||lost(m,"jaw")?.55:
                lost(m,"sap_bladder")||lost(m,"heartwood")||lost(m,"stomach")||lost(m,"throat_sac")?.4:0);
        if (m instanceof Rifleman && !canFire(m)) {
            m.setTarget(null);
            m.setAggressive(false);
        }
        if (balance(m).prone() || (m instanceof Rifleman && disabled(condition(m)))) {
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
