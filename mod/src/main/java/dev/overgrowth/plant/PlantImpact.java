package dev.overgrowth.plant;

import dev.overgrowth.Overgrowth;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.UUID;
import java.util.Set;

/** A tracking client already has the plant transform. Never send a packet per fragment. */
public record PlantImpact(int entityId, UUID encounter, int before, int after, int drops,
                          boolean lethal, float pushX, float pushZ, int seed, Set<String> detached)
        implements CustomPacketPayload {
    private static final Type<PlantImpact> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Overgrowth.ID, "plant_impact"));
    private static final StreamCodec<RegistryFriendlyByteBuf, PlantImpact> CODEC = StreamCodec.of(
            (buf, hit) -> {
                buf.writeVarInt(hit.entityId);
                buf.writeUUID(hit.encounter);
                buf.writeByte(hit.before);
                buf.writeByte(hit.after);
                buf.writeByte(hit.drops);
                buf.writeBoolean(hit.lethal);
                buf.writeFloat(hit.pushX);
                buf.writeFloat(hit.pushZ);
                buf.writeInt(hit.seed);
                buf.writeCollection(hit.detached, (out, id) -> out.writeUtf(id, 64));
            },
            buf -> new PlantImpact(buf.readVarInt(), buf.readUUID(), buf.readUnsignedByte(),
                    buf.readUnsignedByte(), buf.readUnsignedByte(), buf.readBoolean(),
                    buf.readFloat(), buf.readFloat(), buf.readInt(),
                    Set.copyOf(buf.readList(in -> in.readUtf(64)))));

    @Override
    public Type<PlantImpact> type() { return TYPE; }

    public static void register(RegisterPayloadHandlersEvent event) {
        // The default handler runs on the client main thread. Keep rendering classes out of common code.
        event.registrar("2").playToClient(TYPE, CODEC,
                (hit, context) -> NeoForge.EVENT_BUS.post(new Received(hit)));
    }

    public static final class Received extends Event {
        public final PlantImpact hit;
        private Received(PlantImpact hit) { this.hit = hit; }
    }

    public static void clear(ServerLevel level, UUID encounter) {
        PacketDistributor.sendToPlayersInDimension(level,
                new PlantImpact(-1, encounter, 0, 0, 0, false, 0, 0, 0, Set.of()));
    }
}
