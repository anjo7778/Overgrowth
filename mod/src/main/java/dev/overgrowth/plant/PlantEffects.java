package dev.overgrowth.plant;

import dev.overgrowth.Overgrowth;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Temporary torso effects. Vanilla particle packets create no server-side debris entities. */
@EventBusSubscriber(modid = Overgrowth.ID)
public final class PlantEffects {
    private static final BlockParticleOption FRAGMENTS =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState());

    private PlantEffects() {}

    @SubscribeEvent
    public static void hit(PlantEvent.Hit event) {
        // The lethal hit precedes die(). Wait for confirmed death before making a burst.
        if (!event.plant.isAlive() || !(event.plant.level() instanceof ServerLevel level)) return;
        Vec3 center = event.plant.getBoundingBox().getCenter();
        int drops = Math.min(6, 2 + (int) Math.ceil(event.healthLost * 0.5));
        level.sendParticles(ParticleTypes.ITEM_SLIME, center.x, center.y, center.z,
                drops, 0.14, 0.09, 0.14, 0.07);
    }

    @SubscribeEvent
    public static void death(PlantEvent.Death event) {
        if (!(event.plant.level() instanceof ServerLevel level)) return;
        Vec3 center = event.plant.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.ITEM_SLIME, center.x, center.y, center.z,
                9, 0.23, 0.14, 0.23, 0.12);
        level.sendParticles(FRAGMENTS, center.x, center.y, center.z,
                8, 0.26, 0.18, 0.26, 0.1);
    }
}
