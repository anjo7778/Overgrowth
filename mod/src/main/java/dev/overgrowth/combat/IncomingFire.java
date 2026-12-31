package dev.overgrowth.combat;

import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import dev.overgrowth.Overgrowth;
import dev.overgrowth.battle.FirstContact;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = Overgrowth.ID)
public final class IncomingFire {
    private IncomingFire() {}

    @SubscribeEvent
    public static void damaged(LivingDamageEvent.Post event) {
        if (!(event.getNewDamage() > 0) || !(event.getEntity() instanceof PathfinderMob unit)
                || !(unit.level() instanceof ServerLevel) || !(unit instanceof Combatant combatant)
                || !unit.isAlive() || FirstContact.paused(unit)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        combatant.mind().pressure(unit, attacker, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void blockImpact(AmmoHitBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getAmmo().getOwner() instanceof LivingEntity shooter)) return;
        // TaCZ reports the current step's start before applying the bullet's movement.
        // Limit the search to the final four blocks of a confirmed block impact.
        Vec3 end = event.getHitResult().getLocation();
        Vec3 delta = end.subtract(event.getAmmo().position());
        if (delta.lengthSqr() < 1.0e-6) return;
        Vec3 start = delta.lengthSqr() > 16 ? end.subtract(delta.normalize().scale(4))
                : event.getAmmo().position();
        for (PathfinderMob unit : level.getEntitiesOfClass(PathfinderMob.class,
                new AABB(start, end).inflate(1.25), mob -> mob instanceof Combatant
                        && Faction.operational(mob) && Faction.enemies(mob, shooter) && !FirstContact.paused(mob))) {
            AABB box = unit.getBoundingBox();
            var last = unit.getLastDamageSource();
            if (last != null && last.getDirectEntity() == event.getAmmo()) continue;
            if (box.contains(start) || box.clip(start, end).isPresent()) continue;
            AABB nearby = box.inflate(1.25);
            if (nearby.contains(start) || nearby.clip(start, end).isPresent()) {
                ((Combatant) unit).mind().pressure(unit, shooter, false);
            }
        }
    }
}
