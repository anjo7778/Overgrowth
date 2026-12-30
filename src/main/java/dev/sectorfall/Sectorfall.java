package dev.sectorfall;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.*;

@Mod(Sectorfall.ID)
public final class Sectorfall {
    public static final String ID = "sectorfall";
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredHolder<EntityType<?>, EntityType<Fighter>> TROOPER = unit("trooper");
    static final DeferredHolder<EntityType<?>, EntityType<Fighter>> DROID = unit("droid");

    private static DeferredHolder<EntityType<?>, EntityType<Fighter>> unit(String name) {
        return TYPES.register(name, () -> EntityType.Builder.<Fighter>of(Fighter::new, MobCategory.MISC)
                .sized(0.6f, 1.9f).clientTrackingRange(8).updateInterval(3)
                .noSave().noSummon().build(ID + ":" + name));
    }

    public Sectorfall(IEventBus bus) {
        TYPES.register(bus);
        CampaignRules.install(bus);
        Conquest.install();
        bus.addListener(Sectorfall::attributes);
        var events = NeoForge.EVENT_BUS;
        events.addListener(ConquestLaunch::prepare);
        events.addListener((RegisterCommandsEvent e) -> Orders.register(e.getDispatcher()));
        events.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level) Battle.tick(level);
        });
        events.addListener((LevelEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel level) Battle.release(level);
        });
        events.addListener((GunFirePostEvent e) -> {
            if (e.getShooter() instanceof Fighter f && f.battle != null) f.battle.shots++;
        });
        events.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity() instanceof EntityKineticBullet bullet
                    && bullet.getOwner() instanceof Fighter f && f.battle != null) {
                if (f.battle.paused || f.isRemoved()) e.setCanceled(true);
                else f.battle.projectiles.add(bullet);
            }
        });
        // A friend can move into the lane after the shooter has committed to a shot.
        events.addListener((EntityHurtByGunEvent.Pre e) -> {
            if (Battle.blocked(e.getAttacker(), e.getHurtEntity())) e.setCanceled(true);
        });
        events.addListener((LivingIncomingDamageEvent e) -> {
            if (Battle.blocked(e.getSource().getEntity(), e.getEntity())) e.setCanceled(true);
        });
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        for (var type : java.util.List.of(TROOPER, DROID)) {
            event.put(type.get(), Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, type == TROOPER ? 90 : 38)
                    .add(Attributes.MOVEMENT_SPEED, 0.24)
                    .add(Attributes.FOLLOW_RANGE, 96).build());
        }
    }
}
