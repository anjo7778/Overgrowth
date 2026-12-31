package dev.overgrowth.battle;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid="overgrowth")
public final class Profile {
    static final Map<UUID,Integer> damage=new HashMap<>(), deaths=new HashMap<>();
    static volatile String phase="init";
    static final Map<String,Integer> external=new java.util.concurrent.ConcurrentHashMap<>();
    static boolean verify(String side) {
        boolean want=!"control".equals(System.getenv("OG_PROFILE"));
        boolean present=false;
        var mods=ModList.get();
        for(var m:mods.getMods()) {
            String name=m.getModId();
            if(name.contains("ragdoll") || m.getDisplayName().toLowerCase(Locale.ROOT).contains("gore ragdoll")) {
                Integration.log("runtime "+side+" "+name+" "+m.getVersion()+" "+m.getDisplayName());
                present=m.getVersion().toString().contains("0.6.1");
            }
        }
        String tacz=mods.getModContainerById("tacz").orElseThrow().getModInfo().getVersion().toString();
        var types=BuiltInRegistries.ENTITY_TYPE.keySet().stream()
            .filter(k->k.getNamespace().equals("overgrowth")).toList();
        Integration.log("profile "+side+" expected="+want+" present="+present+" tacz="+tacz+" registered="+types);
        if(!tacz.equals("1.2.0-hotfix2") || want!=present || types.isEmpty()) return false;
        // Fail closed if there is any new Overgrowth registration pending classification.
        for (var type : types) if (!Set.of("brambleback","rifleman").contains(type.getPath())) {
            Integration.log("FAIL classify and isolate new type "+type);
            return false;
        }
        Integration.log("PASS profile "+side);
        return true;
    }
    @SubscribeEvent public static void joined(EntityJoinLevelEvent e) {
        Entity x=e.getEntity();
        String ns=BuiltInRegistries.ENTITY_TYPE.getKey(x.getType()).getNamespace();
        if(ns.contains("ragdoll")) {
            String key=phase+(x.level().isClientSide?".client":".server");
            external.merge(key,1,Integer::sum);
            Integration.log("external entity "+key+" "+x.getType()+" "+x.getUUID());
        }
    }
    @SubscribeEvent public static void damage(LivingDamageEvent.Post e) {
        if(e.getNewDamage()>0 && !e.getEntity().level().isClientSide)
            damage.merge(e.getEntity().getUUID(),1,Integer::sum);
    }
    @SubscribeEvent public static void death(LivingDeathEvent e) {
        if(!e.getEntity().level().isClientSide)
            deaths.merge(e.getEntity().getUUID(),1,Integer::sum);
    }
}
