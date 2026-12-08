package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientVoidStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VoidStatusSyncPayload(
        int entityId, int erosionStacks, int erosionTicks, int exileTicks, int mirrorTicks, int realmTicks
) implements CustomPacketPayload {

    public static final Type<VoidStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("void_status_sync"));

    public static final StreamCodec<ByteBuf, VoidStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VoidStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, VoidStatusSyncPayload::erosionStacks,
            ByteBufCodecs.VAR_INT, VoidStatusSyncPayload::erosionTicks,
            ByteBufCodecs.VAR_INT, VoidStatusSyncPayload::exileTicks,
            ByteBufCodecs.VAR_INT, VoidStatusSyncPayload::mirrorTicks,
            ByteBufCodecs.VAR_INT, VoidStatusSyncPayload::realmTicks,
            VoidStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VoidStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientVoidStatusManager.handleSync(payload));
    }
}
