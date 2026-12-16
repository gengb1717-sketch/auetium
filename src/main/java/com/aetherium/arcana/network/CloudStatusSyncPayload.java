package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientCloudStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CloudStatusSyncPayload(int entityId, int sleepTicks, int sunTicks, int cloudFormTicks) implements CustomPacketPayload {
    public static final Type<CloudStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("cloud_status_sync"));
    public static final StreamCodec<ByteBuf, CloudStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CloudStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, CloudStatusSyncPayload::sleepTicks,
            ByteBufCodecs.VAR_INT, CloudStatusSyncPayload::sunTicks,
            ByteBufCodecs.VAR_INT, CloudStatusSyncPayload::cloudFormTicks,
            CloudStatusSyncPayload::new
    );
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(CloudStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientCloudStatusManager.handleSync(payload));
    }
}
