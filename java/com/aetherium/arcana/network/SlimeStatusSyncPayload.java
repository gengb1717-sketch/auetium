package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientSlimeStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SlimeStatusSyncPayload(
        int entityId,
        int gluedTicks,
        int parasiteTicks,
        int parasiteCount
) implements CustomPacketPayload {

    public static final Type<SlimeStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("slime_status_sync"));

    public static final StreamCodec<ByteBuf, SlimeStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlimeStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, SlimeStatusSyncPayload::gluedTicks,
            ByteBufCodecs.VAR_INT, SlimeStatusSyncPayload::parasiteTicks,
            ByteBufCodecs.VAR_INT, SlimeStatusSyncPayload::parasiteCount,
            SlimeStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SlimeStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientSlimeStatusManager.handleSync(payload));
    }
}
