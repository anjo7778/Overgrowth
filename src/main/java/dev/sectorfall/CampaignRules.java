package dev.sectorfall;

import java.util.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server-owned match state. No changes to world rules or saved player attributes. */
final class CampaignRules {
    static final int FULL=160, UNLOCK=40;
    static final String HUD="sectorfall:stamina", PREVIOUS="sectorfall:previous_food";
    static final class Reserve {
        int value=FULL, quiet;
        boolean tired;
        void update(boolean sprint,boolean moving){
            if(sprint && moving && !tired){
                if(--value==0)tired=true;
            }else{
                value=Math.min(FULL,value+(moving?1:2));
                if(value>=UNLOCK)tired=false;
            }
        }
        int packet(){return value+(tired?256:0);}
    }
    private record Display(int amount) implements CustomPacketPayload {
        static final Type<Display> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Sectorfall.ID,"stamina"));
        static final StreamCodec<ByteBuf,Display> CODEC=StreamCodec.composite(ByteBufCodecs.VAR_INT,Display::amount,Display::new);
        @Override public Type<Display> type(){return TYPE;}
    }
    private static final class Entry {
        final Battle match;
        final CompoundTag food=new CompoundTag();
        final Reserve reserve;
        int sent=-1;
        double x,z;
        Entry(ServerPlayer p,Battle b){
            match=b;
            x=p.getX();z=p.getZ();
            p.getFoodData().addAdditionalSaveData(food);
            reserve=b.reserves.computeIfAbsent(p.getUUID(),k->new Reserve());
            reserve.quiet=0;
        }
    }
    private static final Map<ServerPlayer,Entry> playing=new IdentityHashMap<>();
    private static final CompoundTag neutral=new CompoundTag();
    static {
        neutral.putInt("foodLevel",17);
        neutral.putFloat("foodSaturationLevel",0);
        neutral.putFloat("foodExhaustionLevel",0);
        neutral.putInt("foodTickTimer",0);
    }
    static Battle arena(Level level,double x,double y,double z){
        if(!(level instanceof ServerLevel sl))return null;
        var b=Battle.current(sl);
        if(b==null || b.lastOutcome!=0 || b.reload || b.round==null && !b.campaign.active())return null;
        var c=b.round==null?b.campaign.center(1):b.round.points[3];
        return Math.abs(c.y-y)<=32 && (x-c.x)*(x-c.x)+(z-c.z)*(z-c.z)<=72*72?b:null;
    }
    static Battle participant(ServerPlayer p){
        if(!p.isAlive() || p.isSpectator() || p.isCreative())return null;
        var b=arena(p.level(),p.getX(),p.getY(),p.getZ());
        return b!=null && b.enlisted.contains(p.getUUID()) && (b.round==null || b.round.active(p))?b:null;
    }
    static boolean hostile(EntityType<?> type){
        return type.getCategory()==MobCategory.MONSTER
                && BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft");
    }
    private static boolean protectedUnit(Entity e){
        return e instanceof ServerPlayer p?participant(p)!=null:
                e instanceof Fighter && arena(e.level(),e.getX(),e.getY(),e.getZ())!=null;
    }
    static void leave(ServerPlayer p,boolean notify){
        var old=playing.remove(p);
        if(old==null)return;
        p.getFoodData().readAdditionalSaveData(old.food);
        if(notify)PacketDistributor.sendToPlayer(p,new Display(-1));
    }
    static void end(Battle b){
        for(var p:new ArrayList<>(playing.keySet()))if(playing.get(p).match==b)leave(p,true);
        b.reserves.clear();
    }
    private static void before(PlayerTickEvent.Pre event){
        Player player=event.getEntity();
        if(player.level().isClientSide){
            var data=player.getPersistentData();
            if(data.contains(HUD)){
                int value=data.getInt(HUD);
                data.putInt(PREVIOUS,player.getFoodData().getFoodLevel());
                player.getFoodData().setFoodLevel(value>=256?6:17);
                if(value>=256)player.setSprinting(false);
            }
            return;
        }
        if(!(player instanceof ServerPlayer p))return;
        var b=participant(p);
        var entry=playing.get(p);
        if(entry!=null && entry.match!=b)leave(p,true);
        if(b==null)return;
        Entry current=playing.computeIfAbsent(p,k->new Entry(k,b));
        // Keep vanilla starvation and food regeneration out of the campaign tick.
        p.getFoodData().readAdditionalSaveData(neutral);
        if(current.reserve.tired)p.setSprinting(false);
    }
    private static void after(PlayerTickEvent.Post event){
        Player player=event.getEntity();
        if(player.level().isClientSide){
            var data=player.getPersistentData();
            if(data.contains(PREVIOUS)){
                player.getFoodData().setFoodLevel(data.getInt(PREVIOUS));
                data.remove(PREVIOUS);
            }
            return;
        }
        if(!(player instanceof ServerPlayer p))return;
        var entry=playing.get(p);
        if(entry==null)return;
        p.getFoodData().readAdditionalSaveData(entry.food);
        if(participant(p)!=entry.match){leave(p,true);return;}
        Reserve r=entry.reserve;
        double dx=p.getX()-entry.x,dz=p.getZ()-entry.z;
        entry.x=p.getX();entry.z=p.getZ();
        boolean moving=dx*dx+dz*dz>.0001;
        r.update(p.isSprinting(),moving);
        if(r.tired)p.setSprinting(false);
        if(entry.match.paused || p.hurtTime>0 || (p.isSprinting() && moving) || p.getHealth()>=p.getMaxHealth())r.quiet=0;
        else if(++r.quiet>=120 && (r.quiet-120)%80==0 &&
                p.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)
                && p.level().getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL)p.heal(1);
        if(entry.sent!=r.packet() || p.tickCount%100==0){
            entry.sent=r.packet();
            PacketDistributor.sendToPlayer(p,new Display(entry.sent));
        }
    }
    static void install(IEventBus bus){
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(
                Display.TYPE,Display.CODEC,(msg,ctx)->{
                    var data=ctx.player().getPersistentData();
                    if(msg.amount<0)data.remove(HUD);
                    else data.putInt(HUD,msg.amount);
                }));
        var events=NeoForge.EVENT_BUS;
        events.addListener(CampaignRules::before);
        events.addListener(CampaignRules::after);
        events.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p)leave(p,false);
        });
        events.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p)leave(p,true);
        });
        events.addListener((LivingDeathEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p)leave(p,true);
        });
        events.addListener((MobSpawnEvent.PositionCheck e)->{
            if(hostile(e.getEntity().getType()) && e.getSpawnType()!=MobSpawnType.CONVERSION
                    && e.getLevel() instanceof ServerLevel sl && arena(sl,e.getX(),e.getY(),e.getZ())!=null)
                e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        });
        events.addListener((FinalizeSpawnEvent e)->{
            if(hostile(e.getEntity().getType()) && e.getSpawnType()!=MobSpawnType.CONVERSION
                    && e.getLevel() instanceof ServerLevel sl && arena(sl,e.getX(),e.getY(),e.getZ())!=null)
                e.setSpawnCancelled(true);
        });
        events.addListener((LivingChangeTargetEvent e)->{
            var target=e.getNewAboutToBeSetTarget();
            if(target!=null && hostile(e.getEntity().getType()) && protectedUnit(target))e.setCanceled(true);
        });
        events.addListener((EntityTickEvent.Pre e)->{
            if(e.getEntity() instanceof Mob m && !(m instanceof Fighter) && m.level() instanceof ServerLevel && m.getTarget()!=null
                    && hostile(m.getType()) && protectedUnit(m.getTarget())){
                m.setTarget(null);m.getNavigation().stop();
            }
        });
        events.addListener((LivingIncomingDamageEvent e)->{
            var attacker=e.getSource().getEntity();
            if((e.getSource().is(DamageTypes.STARVE) || attacker!=null && hostile(attacker.getType()))
                    && protectedUnit(e.getEntity()))e.setCanceled(true);
        });
        events.addListener((ExplosionEvent.Start e)->{
            var cause=e.getExplosion().getIndirectSourceEntity();
            if(cause!=null && hostile(cause.getType()) && arena(e.getLevel(),cause.getX(),cause.getY(),cause.getZ())!=null)
                e.setCanceled(true);
        });
    }
}
