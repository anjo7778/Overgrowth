package dev.overgrowth.casualties;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.battle.FirstContact;
import dev.overgrowth.infantry.Rifleman;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

@EventBusSubscriber(modid=Overgrowth.ID)
public record TraumaSync(int entity, UUID uuid, UUID battle, Trauma.Condition state, String wound,
                         Set<String> lost, Vec3 push, int effect) implements CustomPacketPayload {
    static final Type<TraumaSync> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Overgrowth.ID,"trauma_v1"));
    static final StreamCodec<RegistryFriendlyByteBuf,TraumaSync> CODEC=StreamCodec.of((b,v)->{
        b.writeVarInt(v.entity);
        b.writeUUID(v.uuid);
        b.writeUUID(v.battle);
        b.writeEnum(v.state);
        b.writeUtf(v.wound,64);
        b.writeCollection(v.lost,(out,id)->out.writeUtf(id,64));
        b.writeFloat((float)v.push.x);
        b.writeFloat((float)v.push.y);
        b.writeFloat((float)v.push.z);
        b.writeByte(v.effect);
    },b->new TraumaSync(b.readVarInt(),b.readUUID(),b.readUUID(),b.readEnum(Trauma.Condition.class),
            b.readUtf(64), Set.copyOf(b.readList(in->in.readUtf(64))),
            new Vec3(b.readFloat(),b.readFloat(),b.readFloat()),b.readUnsignedByte()));
    @Override public Type<TraumaSync> type() { return TYPE; }

    @EventBusSubscriber(modid=Overgrowth.ID,bus=EventBusSubscriber.Bus.MOD)
    public static final class Network {
        @SubscribeEvent public static void register(RegisterPayloadHandlersEvent e) {
            e.registrar("1").playToClient(TYPE,CODEC,(v,c)->NeoForge.EVENT_BUS.post(new Received(v)));
        }
    }
    public static final class Received extends Event {
        public final TraumaSync value;
        Received(TraumaSync v) { value=v; }
    }
    private static TraumaSync snapshot(Mob m,Vec3 push,int effect) {
        var t=Trauma.read(m);
        Set<String> parts=new HashSet<>();
        for (var part:Anatomy.profiles.get(Trauma.profile(m)))
            if (t.getBoolean("lost."+part.id())) parts.add(part.id());
        return new TraumaSync(m.getId(),m.getUUID(),FirstContact.encounterId(m),Trauma.condition(t),
                t.getString("wound"),Set.copyOf(parts),push,effect);
    }
    static void send(Mob m,Vec3 push,int effect) {
        PacketDistributor.sendToPlayersTrackingEntity(m,snapshot(m,push,effect));
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getTarget() instanceof Mob m
                && m.getPersistentData().contains(Trauma.KEY) && Anatomy.profiles.containsKey(Trauma.profile(m)))
            PacketDistributor.sendToPlayer(p,snapshot(m,Vec3.ZERO,0));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void died(LivingDeathEvent e) {
        if (e.getEntity() instanceof Rifleman r && !r.level().isClientSide)
            send(r,Trauma.impulse(r,e.getSource()),2);
    }
}
