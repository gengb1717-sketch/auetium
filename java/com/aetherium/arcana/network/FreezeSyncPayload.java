package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientFreezeManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FreezeSyncPayload(
        int entityId,
        int ticks,
        float yRot,
        float xRot,
        float yHeadRot,
        float yBodyRot
) implements CustomPacketPayload {

    public static final Type<FreezeSyncPayload> TYPE = new Type<>(AetheriumMod.id("freeze_sync"));

    public static final StreamCodec<ByteBuf, FreezeSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FreezeSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, FreezeSyncPayload::ticks,
            ByteBufCodecs.FLOAT, FreezeSyncPayload::yRot,
            ByteBufCodecs.FLOAT, FreezeSyncPayload::xRot,
            ByteBufCodecs.FLOAT, FreezeSyncPayload::yHeadRot,
            ByteBufCodecs.FLOAT, FreezeSyncPayload::yBodyRot,
            FreezeSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FreezeSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientFreezeManager.handleSync(payload));
    }
}
