package dev.overgrowth.casualties;

import dev.overgrowth.Overgrowth;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import java.util.Set;

/**
 * Client presentation boundary only. Never registers a damage listener or changes other mods' options.
 * Configuring the other mod's exclusions is independent of this switch. No automatic opt-in.
 */
public final class HumanPresentation {
    public enum Owner { OVERGROWTH, EXTERNAL, UNMANAGED }
    private static final Set<String> HUMAN_NPCS=Set.of("rifleman","civilian");
    private HumanPresentation() {}

    private static final class Probe {
        static final boolean PINNED=ModList.get().getModContainerById("activeragdoll")
                .map(mod->"0.6.1".equals(mod.getModInfo().getVersion().toString())).orElse(false);
        static final boolean QA=PINNED && Boolean.getBoolean("overgrowth.qa.goreRagdollIsolationConfirmed");
        static final String NPC=System.getProperty("overgrowth.qa.goreRagdollNpc","");
        static final boolean PLAYERS=Boolean.getBoolean("overgrowth.qa.goreRagdollPlayers");
    }

    public static Owner owner(Entity entity) {
        if(entity instanceof Player) return Probe.QA && Probe.PLAYERS?Owner.EXTERNAL:Owner.UNMANAGED;
        var key=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if(!key.getNamespace().equals(Overgrowth.ID)) return Owner.UNMANAGED;
        if(!HUMAN_NPCS.contains(key.getPath())) return Owner.OVERGROWTH;
        return Probe.QA && key.toString().equals(Probe.NPC)?Owner.EXTERNAL:Owner.OVERGROWTH;
    }
}
