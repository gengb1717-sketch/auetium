package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientStarStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StarStatusSyncPayload(
        int entityId, int markTicks, int bindTicks, int aegisTicks
) implements CustomPacketPayload {

    public static final Type<StarStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("star_status_sync"));

    public static final StreamCodec<ByteBuf, StarStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StarStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, StarStatusSyncPayload::markTicks,
            ByteBufCodecs.VAR_INT, StarStatusSyncPayload::bindTicks,
            ByteBufCodecs.VAR_INT, StarStatusSyncPayload::aegisTicks,
            StarStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StarStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientStarStatusManager.handleSync(payload));
    }
}
