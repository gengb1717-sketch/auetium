package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientCosmosStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CosmosStatusSyncPayload(
        int entityId,
        int riftStacks,
        int riftTicks
) implements CustomPacketPayload {

    public static final Type<CosmosStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("cosmos_status_sync"));

    public static final StreamCodec<ByteBuf, CosmosStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CosmosStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, CosmosStatusSyncPayload::riftStacks,
            ByteBufCodecs.VAR_INT, CosmosStatusSyncPayload::riftTicks,
            CosmosStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CosmosStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientCosmosStatusManager.handleSync(payload));
    }
}
