package dev.sectorfall;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.util.time.GunTime;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class Fighter extends PathfinderMob {
    private static final EntityDataAccessor<Integer> LOST = SynchedEntityData.defineId(Fighter.class, EntityDataSerializers.INT);
    Battle battle;
    LivingEntity enemy;
    private int ready, acquire, fire, burst, step, path;
    private boolean drawn;
    private int linger = 20;

    public Fighter(EntityType<? extends Fighter> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCanPickUpLoot(false);
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setDropChance(EquipmentSlot.OFFHAND, 0);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LOST, 0);
    }
    boolean droid() { return getType() == Sectorfall.DROID.get(); }
    int lost() { return entityData.get(LOST); }
    void deploy(Battle b, ItemStack gun) {
        battle = b;
        setItemSlot(EquipmentSlot.MAINHAND, gun);
        var helmet = droid() ? net.minecraft.world.item.Items.GOLDEN_HELMET : net.minecraft.world.item.Items.IRON_HELMET;
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
        setDropChance(EquipmentSlot.HEAD,0);
        if (!droid()) {
            setItemSlot(EquipmentSlot.CHEST, new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
            setDropChance(EquipmentSlot.CHEST,0);
        }
        if (!IGun.getIGunOrNull(gun).hasHeatData(gun))
            setItemSlot(EquipmentSlot.OFFHAND, Armory.ammo(gun, 60));
        ready = 25 + random.nextInt(30);
        acquire = random.nextInt(12);
        if(b.campaign.active())path=random.nextInt(10);
        step = random.nextBoolean() ? 1 : -1;
    }
    @Override public boolean isAlliedTo(Entity other) {
        return other instanceof Fighter f ? f.droid() == droid() : other instanceof Player && !droid();
    }
    @Override protected void customServerAiStep() {
        if (battle == null || battle.paused || battle.lastOutcome!=0 || !isAlive()) return;
        var stack = getMainHandItem();
        var op = IGunOperator.fromLivingEntity(this);
        if (!drawn) {
            op.initialData();
            op.draw(this::getMainHandItem);
            drawn = true;
        }
        if (acquire-- <= 0) {
            enemy = battle.nearest(this);
            acquire = 10 + random.nextInt(10);
        }
        boolean objective=battle.campaign.active();
        if(objective){
            var dest=battle.campaign.destination(this);
            if(distanceToSqr(dest)<2.25) getNavigation().stop();
            else if(path--<=0){
                getNavigation().moveTo(dest.x,dest.y,dest.z,1.1);
                path=18+random.nextInt(14);
            }
        }
        if (enemy == null || !battle.isTarget(this, enemy)) {
            enemy = null;
            if (!objective && !getNavigation().isDone()) getNavigation().stop();
            return;
        }
        Vec3 from = getEyePosition();
        Vec3 to = enemy.position().add(0, enemy.getBbHeight() * 0.61, 0);
        Vec3 aim = to.subtract(from);
        double range = aim.horizontalDistance();
        float yaw = (float)Math.toDegrees(Math.atan2(-aim.x, aim.z));
        float pitch = (float)-Math.toDegrees(Math.atan2(aim.y, range));
        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
        setXRot(pitch);
        if (objective) {
            if(range>52)return;
        } else if (range > (droid() ? 25 : 36)) {
            if (path-- <= 0) {
                getNavigation().moveTo(enemy, 1.02);
                path = 28 + random.nextInt(12);
            }
            if (range > 52) return;
        } else if (!getNavigation().isDone()) getNavigation().stop();
        if (tickCount < ready || tickCount < fire || op.getSynReloadState().getStateType().isReloading()) return;
        var gun = IGun.getIGunOrNull(stack);
        if (gun == null) return;
        if (!gun.hasHeatData(stack) && gun.getCurrentAmmoCount(stack) < 1 && !gun.hasBulletInBarrel(stack)) {
            if (getOffhandItem().isEmpty()) setItemSlot(EquipmentSlot.OFFHAND, Armory.ammo(stack, 60));
            op.reload();
            fire = tickCount + 15;
            return;
        }
        if (!hasLineOfSight(enemy) || allyInLane(from, to)) {
            if(!objective || getNavigation().isDone())getMoveControl().strafe(0, step * 0.8f);
            if (random.nextInt(5) == 0) step = -step;
            fire = tickCount + 4 + random.nextInt(5);
            return;
        }
        float spread = droid() ? 3.6f : 1.1f;
        float x = Mth.clamp(pitch + (float)random.nextGaussian()*spread, -89, 89);
        float y = yaw + (float)random.nextGaussian()*spread;
        var result = op.shoot(() -> x, () -> y, GunTime.nowMillis() - op.getDataHolder().baseTimestamp);
        fire = tickCount + 4;
        if (result == ShootResult.SUCCESS) {
            battle.fired.add(getId());
            if (++burst >= (droid() ? 2 : 3)) {
                burst = 0;
                fire += (droid() ? 22 : 10) + random.nextInt(12);
            }
        } else if (result == ShootResult.OVERHEATED) {
            op.reload();
            fire += 18;
        }
    }
    private boolean allyInLane(Vec3 a, Vec3 b) {
        return !level().getEntities(this, new AABB(a,b).inflate(0.4), e ->
                e.isAlive() && isAlliedTo(e) && !e.isSpectator()
                && e.getBoundingBox().inflate(0.08).clip(a,b).isPresent()).isEmpty();
    }
    void halt() {
        getNavigation().stop();
        setXxa(0); setZza(0);
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }
    @Override public boolean hurt(DamageSource source, float amount) {
        boolean applied = super.hurt(source, amount);
        if (applied && battle != null && battle.effects && isAlive() && amount >= 2) {
            battle.effects(this, false);
        }
        return applied;
    }
    @Override public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        if (!wasDead && dead && battle != null) {
            if (battle.effects) {
                entityData.set(LOST, 1 + random.nextInt(4));
                battle.effects(this, true);
            }
            linger = battle.corpseTicks;
            battle.killed(this);
        }
    }
    @Override protected void tickDeath() {
        deathTime++;
        if (!level().isClientSide && deathTime >= linger) discard();
    }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override public boolean shouldDropExperience() { return false; }
}
