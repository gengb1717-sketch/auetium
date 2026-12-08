package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientGravityManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GravityStatusSyncPayload(int entityId, int zeroGTicks) implements CustomPacketPayload {

    public static final Type<GravityStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("gravity_status_sync"));

    public static final StreamCodec<ByteBuf, GravityStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GravityStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, GravityStatusSyncPayload::zeroGTicks,
            GravityStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GravityStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientGravityManager.handleSync(payload));
    }
}
