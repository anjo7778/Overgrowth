package dev.overgrowth.plant;

import dev.overgrowth.battle.SectorMoveGoal;
import dev.overgrowth.combat.Faction;
import dev.overgrowth.combat.Combatant;
import dev.overgrowth.ai.CombatMind;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import java.util.HashSet;
import java.util.Set;

public final class Brambleback extends Monster implements Combatant {
    private final CombatMind mind = new CombatMind();

    @Override
    public CombatMind mind() { return mind; }

    private int stageBeforeDeath = -1;
    // Only the current impact's changes. Trauma owns persistent anatomy and damage.
    private final Set<String> detached = new HashSet<>();

    void noteLoss(String id) { detached.add(id); }

    Set<String> takeLosses() {
        Set<String> losses = Set.copyOf(detached);
        detached.clear();
        return losses;
    }

    public int damageStage(float health) {
        float fraction = health / getMaxHealth();
        return fraction <= .15F ? 3 : fraction <= .45F ? 2 : fraction <= .75F ? 1 : 0;
    }

    int previousStage() {
        return stageBeforeDeath < 0 ? damageStage(getHealth()) : stageBeforeDeath;
    }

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
        goalSelector.addGoal(1, new SectorMoveGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        targetSelector.addGoal(1, Faction.targetGoal(this));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return Faction.operational(target) && Faction.enemies(this, target) && super.canAttack(target);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        float lost = before - getHealth();
        if (!level().isClientSide && lost > 0) {
            detached.clear();
            stageBeforeDeath = isAlive() ? -1 : damageStage(before);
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
        stageBeforeDeath = -1;
        detached.clear();
    }
}
