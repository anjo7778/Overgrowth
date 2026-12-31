package dev.overgrowth.infantry;

import dev.overgrowth.combat.Faction;
import dev.overgrowth.combat.Combatant;
import dev.overgrowth.ai.CombatMind;
import dev.overgrowth.casualties.Trauma;
import dev.overgrowth.battle.SectorMoveGoal;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;

public final class Rifleman extends PathfinderMob implements Combatant {
    private final CombatMind mind = new CombatMind();

    @Override
    public CombatMind mind() { return mind; }

    final TaczRifle rifle = new TaczRifle();

    public Rifleman(EntityType<? extends Rifleman> type, Level level) {
        super(type, level);
        setDropChance(EquipmentSlot.MAINHAND, 0F);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return Trauma.canFire(this) && Faction.enemies(this, target) && super.canAttack(target);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SectorMoveGoal(this));
        goalSelector.addGoal(1, new RifleGoal(this));
        targetSelector.addGoal(1, Faction.targetGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (Trauma.canFire(this)) rifle.prepare(this);
    }
}
