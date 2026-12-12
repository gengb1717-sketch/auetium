package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientGolemStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GolemStatusSyncPayload(int entityId, int exoArmorTicks) implements CustomPacketPayload {

    public static final Type<GolemStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("golem_status_sync"));

    public static final StreamCodec<ByteBuf, GolemStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GolemStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, GolemStatusSyncPayload::exoArmorTicks,
            GolemStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(GolemStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientGolemStatusManager.handleSync(payload));
    }
}
