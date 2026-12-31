package dev.overgrowth.casualties;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.infantry.Rifleman;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import java.util.*;
import static dev.overgrowth.casualties.Trauma.*;
import static dev.overgrowth.casualties.Trauma.Condition.*;

@EventBusSubscriber(modid=Overgrowth.ID)
public final class Medicine {
    // Server thread only. Never persist a recursion guard or a player relationship.
    private static final Set<Mob> bleeding=Collections.newSetFromMap(new IdentityHashMap<>());
    static boolean bleedTick(Mob m) { return bleeding.contains(m); }

    static void wound(Rifleman r,CompoundTag t,boolean severe,float amount) {
        if (amount<1 && !severe && r.getHealth()>5 && !disabled(condition(t))) return;
        boolean down=disabled(condition(t)) || r.getHealth()<=5 ||
                (lost(r,"left_leg") && lost(r,"right_leg"));
        t.putString("state",(down?DOWN:BLEEDING).name());
        t.putInt("timer",down?200:severe?60:100);
        t.putInt("rate",lost(r,"liver")?30:severe?40:80);
        release(r);
    }
    private static void change(Rifleman r,Condition state,int ticks) {
        var t=create(r);
        t.putString("state",state.name());
        t.putInt("timer",ticks);
        apply(r);
        TraumaSync.send(r,net.minecraft.world.phys.Vec3.ZERO,0);
    }
    private static boolean ready(Rifleman r) {
        return r.level() instanceof ServerLevel && r.isAlive() && !r.isRemoved();
    }
    public static boolean stabilize(Rifleman r) {
        if (!ready(r) || dev.overgrowth.battle.FirstContact.paused(r)
                || (condition(r)!=DOWN && condition(r)!=BLEEDING)) return false;
        change(r,STABLE,0);
        return true;
    }
    public static boolean treat(Rifleman r) {
        if (!ready(r) || dev.overgrowth.battle.FirstContact.paused(r)
                || condition(r)!=STABLE || r.isPassenger() || carriers.containsKey(r)) return false;
        change(r,RECOVERING,200);
        return true;
    }
    private static boolean near(ServerPlayer p,Rifleman r) {
        return ready(r) && !dev.overgrowth.battle.FirstContact.paused(r)
                && p.isAlive() && !p.isSpectator() && p.level()==r.level()
                && p.distanceToSqr(r)<=9 && p.hasLineOfSight(r);
    }
    private static final Map<ServerPlayer,Rifleman> patients=new IdentityHashMap<>();
    private static final Map<Rifleman,ServerPlayer> carriers=new IdentityHashMap<>();
    // Keep input edges out of entity NBT. Only a fresh crouch after pickup can drop the patient.
    private static final Set<ServerPlayer> lifting=Collections.newSetFromMap(new IdentityHashMap<>());

    private static boolean safePath(ServerLevel level,Rifleman r,AABB swept,AABB destination) {
        if (!level.getWorldBorder().isWithinBounds(swept)) return false;
        // The patient must always have a safe landing if the link ends this tick.
        // Check all touched chunks first, including those across a diagonal boundary.
        AABB feet=new AABB(destination.minX+.08,destination.minY-.95,destination.minZ+.08,
                destination.maxX-.08,destination.minY,destination.maxZ-.08);
        AABB path=swept.minmax(feet);
        for (BlockPos pos:BlockPos.betweenClosed(BlockPos.containing(path.minX,path.minY,path.minZ),
                BlockPos.containing(path.maxX,path.maxY,path.maxZ))) {
            if (!level.hasChunkAt(pos)) return false;
            var state=level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(Blocks.CACTUS)
                    || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CAMPFIRE)
                    || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.POWDER_SNOW)
                    || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POINTED_DRIPSTONE)) return false;
        }
        return level.noCollision(r,swept) && level.getBlockCollisions(r,feet).iterator().hasNext();
    }
    private static boolean follow(ServerPlayer p,Rifleman r) {
        if (!ready(r) || !p.isAlive() || p.isRemoved() || p.isSpectator() || p.isSleeping()
                || p.isFallFlying() || p.isPassenger() || p.isVehicle() || r.isPassenger()
                || r.isVehicle() || r.isLeashed() || r.level()!=p.level() || p.distanceToSqr(r)>9
                || p.isInLava() || p.isUnderWater()) return false;
        var target=p.position().add(new net.minecraft.world.phys.Vec3(0,.38,-.78)
                .yRot((float)Math.toRadians(-p.getYRot())));
        var delta=target.subtract(r.position());
        var swept=r.getBoundingBox().expandTowards(delta).deflate(.001);
        if (!safePath(p.serverLevel(),r,swept,r.getBoundingBox().move(delta))) return false;
        r.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        r.fallDistance=0;
        r.setPos(target.x,target.y,target.z);
        r.setYRot(p.getYRot());
        r.yBodyRot=p.getYRot();
        return true;
    }
    public static boolean pickup(ServerPlayer p,Rifleman r) {
        if (!near(p,r) || p.isPassenger() || p.isVehicle() || r.isPassenger() || r.isVehicle()
                || r.isLeashed() || (condition(r)!=DOWN && condition(r)!=STABLE)
                || !p.onGround() || patients.containsKey(p) || carriers.containsKey(r) || !follow(p,r)) return false;
        patients.put(p,r);
        carriers.put(r,p);
        lifting.add(p);
        p.displayClientMessage(Component.literal("Carrying casualty. Crouch again empty-handed to drop."),true);
        return true;
    }
    private static void release(Rifleman r) {
        ServerPlayer p=carriers.remove(r);
        if (p!=null) {
            patients.remove(p);
            lifting.remove(p);
        }
    }
    private static Rifleman passenger(ServerPlayer p) {
        return patients.get(p);
    }
    /** Set allowed to the battle's extraction-zone decision, replacing the standalone marker. */
    public static final class ExtractionCheck extends Event {
        public final ServerPlayer carrier;
        public final Rifleman patient;
        public boolean allowed;
        private ExtractionCheck(ServerPlayer carrier,Rifleman patient) {
            this.carrier=carrier;
            this.patient=patient;
            allowed=carrier.level().getBlockState(carrier.getOnPos()).is(Blocks.GOLD_BLOCK);
        }
    }
    /** Delivered exactly once before discard so the battle can credit this encounter. */
    public static final class Evacuated extends Event {
        public final ServerPlayer carrier;
        public final Rifleman patient;
        private Evacuated(ServerPlayer carrier,Rifleman patient) {
            this.carrier=carrier;
            this.patient=patient;
        }
    }
    public static boolean evacuate(ServerPlayer p,Rifleman r) {
        if (!near(p,r) || passenger(p)!=r || condition(r)!=STABLE || !p.onGround()) return false;
        ExtractionCheck check=new ExtractionCheck(p,r);
        NeoForge.EVENT_BUS.post(check);
        if (!check.allowed || !near(p,r) || passenger(p)!=r || condition(r)!=STABLE) return false;
        release(r);
        change(r,EVACUATED,0);
        NeoForge.EVENT_BUS.post(new Evacuated(p,r));
        r.discard();
        p.displayClientMessage(Component.literal("Casualty evacuated."),true);
        return true;
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof Rifleman r)
                || e.getHand()!=InteractionHand.MAIN_HAND || !near(p,r)) return;
        var stack=e.getItemStack();
        boolean done=false;
        if (stack.is(Items.PAPER)) done=stabilize(r);
        else if (stack.is(Items.HONEY_BOTTLE) && treat(r)) {
            done=true;
            if (!p.getAbilities().instabuild) p.getInventory().placeItemBackInInventory(Items.GLASS_BOTTLE.getDefaultInstance());
        } else if (stack.isEmpty() && p.isShiftKeyDown()) done=pickup(p,r);
        if (!done) return;
        if (!p.getAbilities().instabuild && !stack.isEmpty()) stack.shrink(1);
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
    }
    @SubscribeEvent
    public static void tick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof Rifleman r) || !ready(r) || !r.getPersistentData().contains(KEY)) return;
        // FirstContact freezes units by canceling their Pre tick. Keep the carry motion
        // and drop gesture on the same clock as the casualty's bleeding and recovery.
        ServerPlayer p=carriers.get(r);
        if (p!=null) {
            if (!follow(p,r) || r.isInWall()) release(r);
            else if (!p.isShiftKeyDown()) lifting.remove(p);
            else if (lifting.add(p) && p.onGround() && p.getMainHandItem().isEmpty()) {
                if (evacuate(p,r)) return;
                release(r);
            }
        }
        var t=read(r);
        Condition c=condition(t);
        if (c!=DOWN && c!=BLEEDING && c!=RECOVERING) return;
        int left=t.getInt("timer")-1;
        t.putInt("timer",left);
        if (left>0) return;
        if (c==RECOVERING) {
            r.heal(r.getMaxHealth()*.5f);
            if (r.getHealth()<=5) { change(r,STABLE,0); return; }
            t.remove("wound");
            for (var part:Anatomy.profiles.get("rifleman")) {
                t.remove("damage."+part.id());
                t.remove("tear."+part.id());
                if (part.organ()) t.remove("lost."+part.id());
            }
            change(r,FIT,0);
            return;
        }
        t.putInt("timer",Math.max(30,t.getInt("rate")));
        bleeding.add(r);
        try { r.hurt(r.damageSources().generic(),1); }
        finally { bleeding.remove(r); }
        if (r.isAlive() && c==BLEEDING && r.getHealth()<=5) change(r,DOWN,200);
    }
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel && e.getEntity() instanceof Mob m
                && m.getPersistentData().contains(KEY) && Anatomy.profiles.containsKey(profile(m))) apply(m);
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && passenger(p)!=null) release(passenger(p));
    }
    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel)) return;
        if (e.getEntity() instanceof ServerPlayer p && passenger(p)!=null) release(passenger(p));
        if (e.getEntity() instanceof Rifleman r) release(r);
    }
}
