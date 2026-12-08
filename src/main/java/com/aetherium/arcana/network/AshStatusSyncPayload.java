package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientAshStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AshStatusSyncPayload(int entityId, int markTicks, int rebirthTicks) implements CustomPacketPayload {

    public static final Type<AshStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("ash_status_sync"));

    public static final StreamCodec<ByteBuf, AshStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AshStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, AshStatusSyncPayload::markTicks,
            ByteBufCodecs.VAR_INT, AshStatusSyncPayload::rebirthTicks,
            AshStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AshStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientAshStatusManager.handleSync(payload));
    }
}
