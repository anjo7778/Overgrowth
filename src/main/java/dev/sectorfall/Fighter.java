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
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(Fighter.class, EntityDataSerializers.BYTE);
    // Cosmetic layers only. Combat equipment and hit points are independent.
    static final int BODY=1, HELMET=2, ARMOR=4, FULL=BODY|HELMET|ARMOR;
    private static final EntityDataAccessor<Byte> GEAR = SynchedEntityData.defineId(Fighter.class, EntityDataSerializers.BYTE);
    int gear(){return entityData.get(GEAR)&FULL;}
    void gear(int mask){entityData.set(GEAR,(byte)(BODY|(mask&FULL)));}
    private int coolingUntil;
    float aimWeight,serviceWeight,shotWeight,pace;
    float prevAim,prevService,prevShot,prevPace,strideDistance,stepTravel,travelX,travelZ=1;
    private int seenShot;
    Battle battle;
    int order=3, squad=-1;
    CommandAI.Squad team;
    GuardCover cover;
    Vec3 routeGoal;
    int requestAt=-1;
    boolean covering;
    int coveringShots;
    void repath(){getNavigation().stop();routeGoal=null;path=0;}
    ConquestTactics.Duty duty=ConquestTactics.Duty.ADVANCE;
    void direct(int point,int group,ConquestTactics.Duty task){
        if(point!=order){
            repath();acquire=0;
            if(cover!=null)cover.reset();
        }
        order=point;squad=group;duty=task;
    }
    Conquest.Role role=Conquest.Role.ASSAULT;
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
        b.define(GEAR,(byte)FULL);
        b.define(ACTION,(byte)0);
    }
    @Override public void tick(){
        super.tick();
        if(!level().isClientSide)return;
        prevAim=aimWeight;prevService=serviceWeight;prevShot=shotWeight;prevPace=pace;
        double dx=getX()-xo,dz=getZ()-zo;
        double length=Math.sqrt(dx*dx+dz*dz);
        stepTravel=onGround() && length<.9 ? (float)length*16:0;
        if(stepTravel>.01f){
            float angle=yBodyRot*Mth.DEG_TO_RAD;
            float x=(float)(-(Mth.cos(angle)*dx+Mth.sin(angle)*dz)/length);
            float z=(float)((Mth.cos(angle)*dz-Mth.sin(angle)*dx)/length);
            float turn=pace<.08f?1:.55f;
            travelX=Mth.lerp(turn,travelX,x);
            travelZ=Mth.lerp(turn,travelZ,z);
            strideDistance+=stepTravel;
        }
        int action=entityData.get(ACTION)&255;
        aimWeight=Mth.approach(aimWeight,(action&1)!=0?1f:0f,.14f);
        serviceWeight=Mth.approach(serviceWeight,(action&2)!=0?1f:0f,.12f);
        shotWeight=(action>>2)!=seenShot?1f:shotWeight*.55f;
        seenShot=action>>2;
        pace=Mth.lerp(.35f,pace,Math.min(1f,walkAnimation.speed()));
    }
    private void action(boolean aiming,boolean servicing,boolean shot){
        int seq=(entityData.get(ACTION)&252)+(shot?4:0);
        entityData.set(ACTION,(byte)(seq|(aiming?1:0)|(servicing?2:0)));
    }
    boolean droid() { return getType() == Sectorfall.DROID.get(); }
    int lost() { return entityData.get(LOST); }
    void deploy(Battle b, ItemStack gun) {
        battle = b;
        gear(b.layers[droid()?1:0]);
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
        deploymentTimers();
        if(b.round!=null && b.round.command!=null)cover=new GuardCover();
        if(b.round!=null){
            getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40);
            setHealth(40);
            setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
            setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
        }
        step = random.nextBoolean() ? 1 : -1;
    }
    void deploymentTimers(){
        ready = 25 + random.nextInt(30);
        acquire = random.nextInt(12);
        if(battle.campaign.active() || battle.round!=null)path=random.nextInt(10);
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
        if(battle.round!=null){
            if(enemy!=null && (!battle.isTarget(this,enemy) || !ConquestTactics.relevant(this,enemy))){
                enemy=null;acquire=0;
            }
            if(ConquestTactics.wrongWay(this)){
                getNavigation().stop();path=0;
            }
        }
        if (acquire-- <= 0) {
            long t=Meter.sampling?System.nanoTime():0;
            enemy = team==null?battle.nearest(this):team.contact(this);
            acquire = (Meter.tuned && enemy!=null && battle.troops.size()+battle.bots.size()>200?15:10) + random.nextInt(10);
            if(t!=0)Meter.targeting+=System.nanoTime()-t;
        }
        boolean objective=battle.campaign.active() || battle.round!=null;
        if(objective){
            var dest=battle.round==null?battle.campaign.destination(this):battle.round.destination(this);
            if(cover!=null){
                dest=cover.choose(this,battle.round,dest);
                boolean brace=team!=null && team.covering(this,battle.round.points[order]);
                if(covering!=brace)repath();
                covering=brace;
            }
            // Vanilla path completion tolerates an offset wider than half a block.
            // Finish a short, unobstructed approach under normal movement and collision.
            if(cover!=null && cover.active() && distanceToSqr(dest)<=3.25*3.25 && Math.abs(getY()-dest.y)<.25
                    && level().noCollision(this,getBoundingBox().expandTowards(dest.subtract(position())))){
                getNavigation().stop();routeGoal=null;path=0;
                double distance=Math.sqrt(distanceToSqr(dest));
                if(distance>.12)getMoveControl().setWantedPosition(dest.x,dest.y,dest.z,Math.min(.8,distance*1.5));
            }else if(covering || (distanceToSqr(dest)<(cover!=null && cover.active()?.01:2.25) && (battle.round==null ||
                    Campaign.inside(position(),battle.round.points[order])))){
                getNavigation().stop();routeGoal=null;
            }
            else if(path--<=0){
                long t=Meter.sampling?System.nanoTime():0;
                var prev=getNavigation().getTargetPos();
                if(!Meter.tuned || getNavigation().isDone() || prev==null || !prev.closerToCenterThan(dest,cover!=null && cover.active()?.7:2)){
                    if(battle.round!=null)battle.round.routes.request(this,dest);
                    else getNavigation().moveTo(dest.x,dest.y,dest.z,1.1);
                }
                if(t!=0)Meter.paths+=System.nanoTime()-t;
                path=battle.round==null?18+random.nextInt(14):cover!=null && cover.active()?4:10+random.nextInt(6);
            }
        }
        if (enemy == null || !battle.isTarget(this, enemy)) {
            action(false,false,false);
            enemy = null;
            if (!objective && !getNavigation().isDone()) getNavigation().stop();
            return;
        }
        Vec3 from = getEyePosition();
        Vec3 to = enemy.position().add(0, enemy.getBbHeight() * 0.61, 0);
        Vec3 aim = to.subtract(from);
        double range = aim.horizontalDistance();
        boolean reloading=op.getSynReloadState().getStateType().isReloading();
        action(range<=52,reloading||tickCount<coolingUntil,false);
        float yaw = (float)Math.toDegrees(Math.atan2(-aim.x, aim.z));
        float pitch = (float)-Math.toDegrees(Math.atan2(aim.y, range));
        // MoveControl turns from the entity yaw with a limited turn per tick. Resetting
        // that yaw toward a shooter behind us every tick makes the path orbit the ring.
        // Keep travel heading while moving. TaCZ takes the shot angles explicitly below.
        if(battle.round==null || getNavigation().isDone() && (cover==null || !cover.active()))setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
        setXRot(pitch);
        if (objective) {
            if(range>52)return;
        } else if (range > (droid() ? 25 : 36)) {
            if (path-- <= 0) {
                long t=Meter.sampling?System.nanoTime():0;
                var prev=getNavigation().getTargetPos();
                if(!Meter.tuned || getNavigation().isDone() || prev==null || !prev.closerToCenterThan(enemy.position(),3))
                    getNavigation().moveTo(enemy, 1.02);
                if(t!=0)Meter.paths+=System.nanoTime()-t;
                path = 28 + random.nextInt(12);
            }
            if (range > 52) return;
        } else if (!getNavigation().isDone()) getNavigation().stop();
        if (tickCount < ready || tickCount < fire || reloading) return;
        var gun = IGun.getIGunOrNull(stack);
        if (gun == null) return;
        if (!gun.hasHeatData(stack) && gun.getCurrentAmmoCount(stack) < 1 && !gun.hasBulletInBarrel(stack)) {
            if (getOffhandItem().isEmpty()) setItemSlot(EquipmentSlot.OFFHAND, Armory.ammo(stack, 60));
            op.reload();
            fire = tickCount + 15;
            return;
        }
        long sight=Meter.sampling?System.nanoTime():0;
        boolean blocked=!hasLineOfSight(enemy) || allyInLane(from,to);
        if(sight!=0)Meter.checks+=System.nanoTime()-sight;
        if (blocked) {
            if(battle.round==null && (!objective || getNavigation().isDone()))getMoveControl().strafe(0, step * 0.8f);
            if (random.nextInt(5) == 0) step = -step;
            fire = tickCount + 4 + random.nextInt(5);
            return;
        }
        float spread = battle.round!=null ? (role==Conquest.Role.MARKSMAN?1.2f:2.2f) : droid() ? 3.6f : 1.1f;
        float x = Mth.clamp(pitch + (float)random.nextGaussian()*spread, -89, 89);
        float y = yaw + (float)random.nextGaussian()*spread;
        var result = op.shoot(() -> x, () -> y, GunTime.nowMillis() - op.getDataHolder().baseTimestamp);
        fire = tickCount + 4;
        if (result == ShootResult.SUCCESS) {
            action(true,false,true);
            battle.fired.add(getId());
            if(covering)coveringShots++;
            if (++burst >= (battle.round!=null?3:droid() ? 2 : 3)) {
                burst = 0;
                fire += (battle.round!=null?15:droid() ? 22 : 10) + random.nextInt(12);
            }
        } else if (result == ShootResult.OVERHEATED) {
            coolingUntil=tickCount+22;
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
        action(false,false,false);
        getNavigation().stop();routeGoal=null;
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
