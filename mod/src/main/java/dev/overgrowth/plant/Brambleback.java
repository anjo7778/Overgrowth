package dev.overgrowth.plant;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import dev.overgrowth.combat.Faction;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

public final class Brambleback extends Monster {
    public Brambleback(EntityType<? extends Brambleback> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false));
        targetSelector.addGoal(1, Faction.targetGoal(this));
    }

    @Override
    public boolean canAttack(net.minecraft.world.entity.LivingEntity target) {
        return Faction.enemies(this, target) && super.canAttack(target);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        float lost = before - getHealth();
        if (!level().isClientSide && lost > 0) {
            NeoForge.EVENT_BUS.post(new PlantEvent.Hit(this, source, lost));
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean previouslyDead = dead;
        super.die(source);
        if (!level().isClientSide && !previouslyDead && dead) {
            NeoForge.EVENT_BUS.post(new PlantEvent.Death(this, source));
        }
    }
}
