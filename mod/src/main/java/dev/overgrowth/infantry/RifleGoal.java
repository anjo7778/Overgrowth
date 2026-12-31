package dev.overgrowth.infantry;

import dev.overgrowth.battle.FirstContact;
import dev.overgrowth.battle.SectorMoveGoal;
import dev.overgrowth.casualties.Trauma;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

final class RifleGoal extends Goal {
    private final Rifleman soldier;
    private long nextPath;
    private long nextShot;

    RifleGoal(Rifleman soldier) {
        this.soldier = soldier;
        setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = soldier.getTarget();
        return target != null && target.isAlive() && Trauma.canFire(soldier) && soldier.canAttack(target)
                && !SectorMoveGoal.withdrawing(soldier);
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void stop() {
        if (!SectorMoveGoal.ordered(soldier)) soldier.getNavigation().stop();
        soldier.setAggressive(false);
    }

    @Override
    public void tick() {
        LivingEntity target = soldier.getTarget();
        if (target == null || !target.isAlive() || !Trauma.canFire(soldier) || !soldier.canAttack(target)
                || SectorMoveGoal.withdrawing(soldier)) return;
        boolean onOrders = SectorMoveGoal.ordered(soldier);
        // Entity age can advance during a canceled tick. Keep the same clock as suppression.
        long now = soldier.mind().activeTicks();
        Vec3 origin = soldier.getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter();
        Vec3 delta = aim.subtract(origin);
        soldier.getLookControl().setLookAt(aim.x, aim.y, aim.z, 45F, 45F);
        if (delta.lengthSqr() > 24 * 24 || !soldier.getSensing().hasLineOfSight(target)) {
            soldier.setAggressive(false);
            if (!onOrders && now >= nextPath) {
                soldier.getNavigation().moveTo(target, 1.0);
                nextPath = now + 10;
            }
            return;
        }

        if (!onOrders) soldier.getNavigation().stop();
        soldier.setAggressive(true);
        if (now < nextShot) return;
        nextShot = now + (soldier.mind().suppressed(soldier) ? 12 : 4);
        if (soldier.level().clip(new ClipContext(origin, aim, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, soldier)).getType() != HitResult.Type.MISS) {
            FirstContact.recordFireCheck(soldier, "BLOCKED_TERRAIN");
            return;
        }
        for (LivingEntity other : soldier.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, aim).inflate(0.15), e -> e != soldier && e != target
                        && e.isAlive() && !e.isSpectator() && !soldier.canAttack(e))) {
            AABB bounds = other.getBoundingBox().inflate(0.15);
            if (bounds.contains(origin) || bounds.clip(origin, aim).isPresent()) {
                FirstContact.recordFireCheck(soldier, "BLOCKED_BYSTANDER");
                return;
            }
        }

        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance()));
        soldier.setYRot(yaw);
        soldier.setYHeadRot(yaw);
        soldier.setXRot(pitch);
        soldier.rifle.trigger(soldier, pitch, yaw);
    }
}
