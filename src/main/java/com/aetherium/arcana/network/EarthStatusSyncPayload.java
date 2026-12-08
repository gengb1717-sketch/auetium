package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientEarthStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record EarthStatusSyncPayload(int entityId, int aegisTicks, int sunderTicks, int burrowTicks) implements CustomPacketPayload {

    public static final Type<EarthStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("earth_status_sync"));

    public static final StreamCodec<ByteBuf, EarthStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EarthStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, EarthStatusSyncPayload::aegisTicks,
            ByteBufCodecs.VAR_INT, EarthStatusSyncPayload::sunderTicks,
            ByteBufCodecs.VAR_INT, EarthStatusSyncPayload::burrowTicks,
            EarthStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EarthStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientEarthStatusManager.handleSync(payload));
    }
}
