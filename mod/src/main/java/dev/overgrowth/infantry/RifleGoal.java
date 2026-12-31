package dev.overgrowth.infantry;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

final class RifleGoal extends Goal {
    private final Rifleman soldier;
    private int nextPath;
    private int nextShot;

    RifleGoal(Rifleman soldier) {
        this.soldier = soldier;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = soldier.getTarget();
        return target != null && target.isAlive() && soldier.canAttack(target);
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void stop() {
        soldier.getNavigation().stop();
        soldier.setAggressive(false);
    }

    @Override
    public void tick() {
        LivingEntity target = soldier.getTarget();
        if (target == null || !target.isAlive() || !soldier.canAttack(target)) return;
        Vec3 origin = soldier.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter();
        Vec3 delta = aim.subtract(origin);
        soldier.getLookControl().setLookAt(aim.x, aim.y, aim.z, 45F, 45F);
        if (delta.lengthSqr() > 24 * 24 || !soldier.getSensing().hasLineOfSight(target)) {
            soldier.setAggressive(false);
            if (soldier.tickCount >= nextPath) {
                soldier.getNavigation().moveTo(target, 1.0);
                nextPath = soldier.tickCount + 10;
            }
            return;
        }

        soldier.getNavigation().stop();
        soldier.setAggressive(true);
        if (soldier.tickCount < nextShot) return;
        nextShot = soldier.tickCount + 4;
        if (soldier.level().clip(new ClipContext(origin, aim, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, soldier)).getType() != HitResult.Type.MISS) return;
        for (LivingEntity other : soldier.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, aim).inflate(0.15), e -> e != soldier && e != target
                        && e.isAlive() && !e.isSpectator() && !soldier.canAttack(e))) {
            AABB bounds = other.getBoundingBox().inflate(0.15);
            if (bounds.contains(origin) || bounds.clip(origin, aim).isPresent()) return;
        }

        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance()));
        soldier.setYRot(yaw);
        soldier.setYHeadRot(yaw);
        soldier.setXRot(pitch);
        soldier.rifle.trigger(soldier, pitch, yaw);
    }
}
