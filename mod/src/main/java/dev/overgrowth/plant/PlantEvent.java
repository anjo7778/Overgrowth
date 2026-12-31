package dev.overgrowth.plant;

import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.Event;

/** Server game bus only. Snapshot entity state immediately if deferring work. */
public abstract class PlantEvent extends Event {
    public final Brambleback plant;
    public final DamageSource source;

    private PlantEvent(Brambleback plant, DamageSource source) {
        this.plant = plant;
        this.source = source;
    }

    public static final class Hit extends PlantEvent {
        public final float healthLost;

        Hit(Brambleback plant, DamageSource source, float healthLost) {
            super(plant, source);
            this.healthLost = healthLost;
        }
    }

    public static final class Death extends PlantEvent {
        Death(Brambleback plant, DamageSource source) {
            super(plant, source);
        }
    }
}
