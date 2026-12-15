package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientLightningStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LightningStatusSyncPayload(
        int entityId, int chargeStacks, int chargeTicks, int stunTicks
) implements CustomPacketPayload {

    public static final Type<LightningStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("lightning_status_sync"));

    public static final StreamCodec<ByteBuf, LightningStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LightningStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, LightningStatusSyncPayload::chargeStacks,
            ByteBufCodecs.VAR_INT, LightningStatusSyncPayload::chargeTicks,
            ByteBufCodecs.VAR_INT, LightningStatusSyncPayload::stunTicks,
            LightningStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LightningStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientLightningStatusManager.handleSync(payload));
    }
}
