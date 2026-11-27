package com.oculifelis.gravisuitcontra.network;

import com.oculifelis.gravisuitcontra.GraviSuitContra;
import com.oculifelis.gravisuitcontra.logic.GearEvents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sent when a gear key is pressed. 0 is the flight/hover key, 1 the mode key. */
public record KeyPayload(byte key) implements CustomPacketPayload {
    public static final byte FLIGHT = 0;
    public static final byte MODE = 1;
    public static final Type<KeyPayload> TYPE = new Type<>(GraviSuitContra.id("key"));
    public static final StreamCodec<ByteBuf, KeyPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.BYTE, KeyPayload::key, KeyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, KeyPayload::handle);
    }

    private static void handle(KeyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) GearEvents.handleKey(sp, payload.key());
        });
    }
}
