package dev.overgrowth;

import dev.overgrowth.infantry.Rifleman;

import dev.overgrowth.plant.Brambleback;
import dev.overgrowth.plant.PlantImpact;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

@Mod(Overgrowth.ID)
public final class Overgrowth {
    public static final String ID = "overgrowth";
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final Supplier<EntityType<Brambleback>> BRAMBLEBACK =
            TYPES.register("brambleback", () -> EntityType.Builder
                    .of(Brambleback::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.4F).clientTrackingRange(8)
                    .build("overgrowth:brambleback"));

    public static final Supplier<EntityType<Rifleman>> RIFLEMAN =
            TYPES.register("rifleman", () -> EntityType.Builder
                    .of(Rifleman::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).clientTrackingRange(8)
                    .build("overgrowth:rifleman"));

    public Overgrowth(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(Overgrowth::attributes);
        bus.addListener(PlantImpact::register);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(BRAMBLEBACK.get(), Brambleback.attributes().build());
        event.put(RIFLEMAN.get(), Rifleman.attributes().build());
    }
}
