package dev.overgrowth.battle;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import dev.overgrowth.Overgrowth;
import dev.overgrowth.casualties.*;
import dev.overgrowth.plant.PlantImpact;
import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.plant.Brambleback;

@EventBusSubscriber(modid="overgrowth",value=Dist.CLIENT)
public final class ClientProbe {
    static boolean launched, profile, humanBody, plantCollapse;
    static int ticks, age, humanPackets, plantPackets;
    static volatile boolean done;
    static volatile boolean ok=true;
    static volatile int bodiesAfterHuman;
    static final String mode=System.getenv("OG_PROFILE");

    // Query only public, read-only diagnostics from the optional runtime dependency.
    // The production mod never links these classes, and tests do not create external bodies.
    static void report(String phase) {
        if (mode.equals("control")) return;
        try {
            Class<?> config=Class.forName("dev.bibble.activeragdoll.mob.VoxelMobConfig");
            Class<?> manager=Class.forName("dev.bibble.activeragdoll.mob.VoxelMobManager");
            var applies=config.getMethod("appliesTo",net.minecraft.world.entity.Entity.class);
            var tracked=manager.getMethod("isVoxel",net.minecraft.world.entity.Entity.class);
            int count=((Collection<?>)manager.getMethod("all").invoke(null)).size();
            Integration.log("manager "+phase+" count="+count+" humanApplies="+applies.invoke(null,human)
                +" humanTracked="+tracked.invoke(null,human)+" plantApplies="+applies.invoke(null,plant)
                +" plantTracked="+tracked.invoke(null,plant)+" report="+manager.getMethod("diagnosticReport").invoke(null));
            check(!(boolean)applies.invoke(null,plant) && !(boolean)tracked.invoke(null,plant),"plant outside manager "+phase);
            if (phase.equals("afterHuman")) bodiesAfterHuman=count;
            if (phase.equals("afterPlant")) check(count<=bodiesAfterHuman,"no additional plant body");
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    static volatile Rifleman human;
    static volatile Brambleback plant;

    @SubscribeEvent public static void human(TraumaSync.Received e) {
        if(e.value.effect()==2 && human!=null && e.value.uuid().equals(human.getUUID())) humanPackets++;
    }
    @SubscribeEvent public static void plant(PlantImpact.Received e) {
        if(e.hit.lethal() && plant!=null && e.hit.entityId()==plant.getId()) plantPackets++;
    }
    static boolean present(Class<?> owner, String field, UUID id) {
        try {
            var f=owner.getDeclaredField(field);
            f.setAccessible(true);
            var entries=f.get(null);
            return entries instanceof Map<?,?> m ? m.containsKey(id) : ((Set<?>)entries).contains(id);
        } catch(ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    @SubscribeEvent public static void client(ClientTickEvent.Post event) {
        Minecraft mc=Minecraft.getInstance();
        if(++ticks%400==0) Integration.log("screen="+mc.screen+" age="+age);
        if(!launched && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
            launched=true;
            profile=Profile.verify("client");
            var settings=new LevelSettings("OGQA",GameType.SURVIVAL,false,Difficulty.NORMAL,
                true,new GameRules(),WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("OGQA",settings,new WorldOptions(312L,false,false),
                access->access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),mc.screen);
        }
        if(mc.level!=null && human!=null && plant!=null) {
            humanBody |= present(CasualtyView.class,"corpses",human.getUUID());
            plantCollapse |= present(dev.overgrowth.client.PlantDebris.class,"collapses",plant.getUUID());
        }
        if(done || ticks>3000) {
            Integration.log("client evidence humanPackets="+humanPackets+" fallbackHuman="+humanBody+
                " plantPackets="+plantPackets+" plantCollapse="+plantCollapse+" age="+age);

            Integration.log("external counts "+Profile.external);
            boolean plantClean=Profile.external.keySet().stream().noneMatch(k->k.startsWith("plant.")||k.startsWith("init."));
            boolean externalHuman=Profile.external.containsKey("human.server") || bodiesAfterHuman==1;
            boolean externalPlayer=Profile.external.containsKey("player.server");
            check(plantClean,"plant exclusion");
            check(externalPlayer==mode.equals("players") && externalHuman==mode.equals("gore"),"external selection "+mode);
            check(humanBody!=mode.equals("gore") && bodiesAfterHuman<=1,"single presentation owner");
            if(done && ok && profile && humanPackets==1 && plantPackets==1 && plantCollapse)
                Integration.log("PASS integrated fixture");
            mc.stop();
        }
    }
    static void check(boolean result,String name) {
        if(!result) ok=false;
        Integration.log("client "+name+" ok="+result);
    }
    @SubscribeEvent public static void server(ServerTickEvent.Post event) {
        if(done || event.getServer().getPlayerList().getPlayers().isEmpty()) return;
        ServerPlayer p=event.getServer().getPlayerList().getPlayers().getFirst();
        var level=p.serverLevel();
        if(++age==1) {
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,event.getServer());
            level.setDayTime(1000);
        }
        if(age==60) {
            human=Overgrowth.RIFLEMAN.get().create(level);
            plant=Overgrowth.BRAMBLEBACK.get().create(level);
            for(Mob m:List.of(human,plant)) {
                m.moveTo(p.getX()+(m==human?-2:2),p.getY(),p.getZ()+4,180,0);
                m.setNoAi(true);
                m.setPersistenceRequired();
                level.addFreshEntity(m);
                Integration.log("owner "+m.getType()+" "+HumanPresentation.owner(m));
                Integration.log("client fixture "+m.getType()+" id="+m.getUUID());
            }
        }
        if(age==100) {
            report("alive");
            check(HumanPresentation.owner(plant)==HumanPresentation.Owner.OVERGROWTH &&
                (HumanPresentation.owner(human)==HumanPresentation.Owner.EXTERNAL)==mode.equals("gore") &&
                (HumanPresentation.owner(p)==HumanPresentation.Owner.EXTERNAL)==mode.equals("players"),"ownership selection");
            human.hurt(human.damageSources().generic(),16f);
            plant.hurt(plant.damageSources().generic(),2f);
            check(human.getHealth()==4 && Trauma.condition(human)==Trauma.Condition.DOWN &&
                  !Trauma.canFire(human) && plant.getHealth()==10,"one damage and DOWN");
            report("down");
            check(Medicine.stabilize(human) && Medicine.treat(human),"stabilize treat");
        }
        if(age==320) {
            check(Trauma.condition(human)==Trauma.Condition.FIT && human.getHealth()>5 &&
                Profile.damage.getOrDefault(human.getUUID(),0)==1 && Profile.damage.getOrDefault(plant.getUUID(),0)==1 &&
                !Profile.deaths.containsKey(human.getUUID()),"recovered before death");
            report("recovered");
            Profile.phase="human";
            human.hurt(human.damageSources().generic(),human.getHealth()+1f);
        }
        if(age==355) {
            report("afterHuman");
            Profile.phase="plant";
            plant.hurt(plant.damageSources().generic(),100f);
        }
        if(age==395) {
            for(Mob m:List.of(human,plant)) {
                int d=Profile.damage.getOrDefault(m.getUUID(),0), kills=Profile.deaths.getOrDefault(m.getUUID(),0);
                check(d==2 && kills==1 && m.isRemoved(),m.getType()+" damage="+d+" deaths="+kills);
            }
            report("afterPlant");
            Profile.phase="player";
            p.hurt(p.damageSources().generic(),100f);
        }
        if(age>=425) {
            report("afterPlayer");
            check(Profile.deaths.getOrDefault(p.getUUID(),0)==1 && p.isDeadOrDying(),"player death");
            done=true;
        }
    }
}
