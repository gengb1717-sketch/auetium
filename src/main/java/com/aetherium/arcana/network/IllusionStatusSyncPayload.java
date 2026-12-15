package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientIllusionStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record IllusionStatusSyncPayload(
        int entityId, int hazeTicks, int dreamTicks, int cageTicks, int stealthTicks, int paradoxTicks
) implements CustomPacketPayload {

    public static final Type<IllusionStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("illusion_status_sync"));

    public static final StreamCodec<ByteBuf, IllusionStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, IllusionStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, IllusionStatusSyncPayload::hazeTicks,
            ByteBufCodecs.VAR_INT, IllusionStatusSyncPayload::dreamTicks,
            ByteBufCodecs.VAR_INT, IllusionStatusSyncPayload::cageTicks,
            ByteBufCodecs.VAR_INT, IllusionStatusSyncPayload::stealthTicks,
            ByteBufCodecs.VAR_INT, IllusionStatusSyncPayload::paradoxTicks,
            IllusionStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(IllusionStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientIllusionStatusManager.handleSync(payload));
    }
}
