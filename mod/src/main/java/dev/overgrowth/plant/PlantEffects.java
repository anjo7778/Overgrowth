package dev.overgrowth.plant;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.battle.FirstContact;
import dev.overgrowth.casualties.Trauma;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Overgrowth.ID)
public final class PlantEffects {
    private PlantEffects() {}

    @SubscribeEvent
    public static void injury(Trauma.Injury injury) {
        if (injury.victim instanceof Brambleback plant) plant.noteLoss(injury.part);
    }

    // Collect all nested Trauma.Injury events before sending one cosmetic cue.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hit(PlantEvent.Hit event) {
        // Do not emit a second burst for lethal damage or assume that death was accepted.
        if (!event.plant.isAlive()) return;
        int drops = Math.min(6, 2 + (int) Math.ceil(event.healthLost * .5));
        send(event, event.plant.damageStage(event.plant.getHealth() + event.healthLost), drops, false);
    }

    @SubscribeEvent
    public static void death(PlantEvent.Death event) {
        send(event, event.plant.previousStage(), 9, true);
    }

    private static void send(PlantEvent event, int before, int drops, boolean lethal) {
        Brambleback plant = event.plant;
        Entity direct = event.source.getDirectEntity();
        Vec3 source = event.source.getSourcePosition();
        Vec3 impulse = direct != null && direct != event.source.getEntity()
                ? direct.getDeltaMovement() : Vec3.ZERO;
        if (impulse.lengthSqr() < 1.0e-6 && source != null) impulse = plant.position().subtract(source);
        impulse = impulse.normalize();
        int seed = plant.getUUID().hashCode() ^ plant.tickCount * 31 ^ drops;
        PacketDistributor.sendToPlayersTrackingEntity(plant, new PlantImpact(plant.getId(),
                FirstContact.encounterId(plant), before, lethal ? 3 : plant.damageStage(plant.getHealth()),
                drops, lethal, (float) impulse.x, (float) impulse.z, seed, plant.takeLosses()));
    }
}
