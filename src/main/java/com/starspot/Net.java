package com.starspot;

import com.starspot.client.ObserveScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {
    /** Server to client: the clues for one object. */
    public record Observe(boolean radio, int tier, boolean star, int temp, int size, int anomaly, String clue,
                          int margin) implements CustomPacketPayload {
        public static final Type<Observe> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(StarSpot.MODID, "observe"));
        public static final StreamCodec<FriendlyByteBuf, Observe> CODEC = StreamCodec.of(
                (b, o) -> {
                    b.writeBoolean(o.radio); b.writeVarInt(o.tier); b.writeBoolean(o.star); b.writeVarInt(o.temp);
                    b.writeVarInt(o.size); b.writeVarInt(o.anomaly); b.writeUtf(o.clue); b.writeVarInt(o.margin);
                },
                b -> new Observe(b.readBoolean(), b.readVarInt(), b.readBoolean(), b.readVarInt(),
                        b.readVarInt(), b.readVarInt(), b.readUtf(), b.readVarInt()));

        @Override
        public Type<Observe> type() { return TYPE; }
    }

    /** Client to server: what the player thinks it is. */
    public record Answer(int kind, int size, int anomaly) implements CustomPacketPayload {
        public static final Type<Answer> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(StarSpot.MODID, "answer"));
        public static final StreamCodec<FriendlyByteBuf, Answer> CODEC = StreamCodec.of(
                (b, a) -> { b.writeVarInt(a.kind); b.writeVarInt(a.size); b.writeVarInt(a.anomaly); },
                b -> new Answer(b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Type<Answer> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Observe.TYPE, Observe.CODEC, (payload, context) -> ObserveScreen.open(payload));
        registrar.playToServer(Answer.TYPE, Answer.CODEC,
                (payload, context) -> Observatory.answer((ServerPlayer) context.player(), payload));
    }
}
